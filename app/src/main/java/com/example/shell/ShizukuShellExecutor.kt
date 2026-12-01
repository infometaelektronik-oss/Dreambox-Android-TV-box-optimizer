package com.example.shell

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.example.BuildConfig
import com.example.IShellUserService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import rikka.shizuku.Shizuku

class ShizukuShellExecutor(private val context: Context) {

    @Volatile
    private var userService: IShellUserService? = null

    @Volatile
    private var pendingConnection: CompletableDeferred<IShellUserService?>? = null

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(BuildConfig.APPLICATION_ID, ShellUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shizuku_shell")
            .tag("tvbox_optimizer_shell")
            .version(BuildConfig.VERSION_CODE)
            .debuggable(BuildConfig.DEBUG)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val iface = if (service != null && service.pingBinder()) {
                IShellUserService.Stub.asInterface(service)
            } else {
                null
            }
            userService = iface
            pendingConnection?.complete(iface)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            userService = null
        }
    }

    fun isBinderReady(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun hasPermission(): Boolean = try {
        isBinderReady() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun requestPermission(requestCode: Int = 1001): Boolean {
        return try {
            if (!isBinderReady()) return false
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return true
            Shizuku.requestPermission(requestCode)
            true
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun ensureBound(timeoutMs: Long = 5000L): Result<IShellUserService> = withContext(Dispatchers.Main) {
        try {
            if (!isBinderReady()) {
                return@withContext Result.failure(IllegalStateException("Shizuku servisi çalışmıyor veya kurulu değil."))
            }
            if (!hasPermission()) {
                return@withContext Result.failure(IllegalStateException("Shizuku izni verilmedi."))
            }
            val current = userService
            if (current != null && current.asBinder().pingBinder()) {
                return@withContext Result.success(current)
            }
            val deferred = CompletableDeferred<IShellUserService?>()
            pendingConnection = deferred
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
            val bound = withTimeoutOrNull(timeoutMs) { deferred.await() }
            if (bound != null) {
                Result.success(bound)
            } else {
                Result.failure(IllegalStateException("Shizuku UserService bağlanamadı (zaman aşımı)."))
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun exec(cmd: String, timeoutSec: Int): ShellResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val serviceResult = ensureBound()
        val service = serviceResult.getOrElse { err ->
            return@withContext ShellResult(
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = "",
                durationMs = System.currentTimeMillis() - start,
                errorMessage = err.message ?: "Shizuku bağlı değil"
            )
        }
        try {
            val raw = withTimeoutOrNull((timeoutSec.toLong().coerceAtLeast(1L) + 2L) * 1000L) {
                service.execCommand(cmd, timeoutSec)
            }
            if (raw == null) {
                return@withContext ShellResult(
                    success = false,
                    exitCode = -1,
                    stdout = "",
                    stderr = "",
                    durationMs = System.currentTimeMillis() - start,
                    errorMessage = "Shizuku IPC zaman aşımı (${timeoutSec}s)"
                )
            }
            val json = JSONObject(raw)
            ShellResult(
                success = json.optBoolean("success", false),
                exitCode = json.optInt("exitCode", -1),
                stdout = json.optString("stdout", ""),
                stderr = json.optString("stderr", ""),
                durationMs = json.optLong("durationMs", System.currentTimeMillis() - start),
                errorMessage = json.optString("errorMessage").takeIf { it.isNotBlank() }
            )
        } catch (t: Throwable) {
            ShellResult(
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = "",
                durationMs = System.currentTimeMillis() - start,
                errorMessage = t.message ?: t.javaClass.simpleName
            )
        }
    }

    fun unbind() {
        try {
            if (isBinderReady()) {
                Shizuku.unbindUserService(userServiceArgs, serviceConnection, true)
            }
        } catch (_: Throwable) {
        } finally {
            userService = null
        }
    }
}
