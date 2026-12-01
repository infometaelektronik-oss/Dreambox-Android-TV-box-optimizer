package com.example.shell

import android.content.Context
import android.os.Build
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.security.PrivateKey
import java.security.cert.Certificate

class LocalAdbManager private constructor(context: Context) : AbsAdbConnectionManager() {

    private val keyManager = AdbKeyManager(context.applicationContext)
    private val keyPairAndCert by lazy { keyManager.getOrCreateKeyAndCert() }
    private val ioMutex = Mutex()

    @Volatile
    var lastHost: String = "127.0.0.1"
        private set

    @Volatile
    var lastPort: Int = 5555
        private set

    init {
        api = Build.VERSION.SDK_INT
    }

    override fun getPrivateKey(): PrivateKey = keyPairAndCert.first

    override fun getCertificate(): Certificate = keyPairAndCert.second

    override fun getDeviceName(): String = "TVBoxOptimizer"

    suspend fun connectTo(host: String = "127.0.0.1", port: Int = 5555, timeoutMs: Long = 10_000L): Result<Unit> =
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                try {
                    lastHost = host
                    lastPort = port
                    val connected = withTimeoutOrNull(timeoutMs) {
                        connect(host, port)
                    }
                    when {
                        connected == null -> Result.failure(
                            IllegalStateException("ADB bağlantı zaman aşımı ($host:$port). TV ekranında izin penceresi çıktıysa 'Her zaman izin ver' diyerek onaylayın.")
                        )
                        !connected -> Result.failure(
                            IllegalStateException("ADB bağlantısı reddedildi ($host:$port).")
                        )
                        else -> Result.success(Unit)
                    }
                } catch (t: Throwable) {
                    Result.failure(t)
                }
            }
        }

    suspend fun pairDevice(host: String, port: Int, pairingCode: String, timeoutMs: Long = 15_000L): Result<Unit> =
        withContext(Dispatchers.IO) {
            ioMutex.withLock {
                try {
                    val paired = withTimeoutOrNull(timeoutMs) {
                        pair(host, port, pairingCode)
                    }
                    when {
                        paired == null -> Result.failure(
                            IllegalStateException("Kablosuz ADB eşleştirme zaman aşımı ($host:$port).")
                        )
                        !paired -> Result.failure(
                            IllegalStateException("Eşleştirme başarısız. Eşleştirme kodu veya port hatalı olabilir.")
                        )
                        else -> Result.success(Unit)
                    }
                } catch (t: Throwable) {
                    Result.failure(t)
                }
            }
        }

    suspend fun tryAdbdRoot(): Result<Boolean> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            try {
                if (!isConnected) {
                    return@withLock Result.failure(IllegalStateException("ADB bağlı değil"))
                }
                val stream = openStream("root:")
                val output = stream.openInputStream().bufferedReader().use { it.readText() }
                try {
                    stream.close()
                } catch (_: Throwable) {
                }
                val cannotRoot = output.contains("cannot run as root", ignoreCase = true) ||
                    output.contains("production builds", ignoreCase = true)
                Result.success(!cannotRoot)
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }
    }

    suspend fun execShell(cmd: String, timeoutSec: Int): ShellResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        if (!isConnected) {
            return@withContext ShellResult(
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = "",
                durationMs = 0L,
                errorMessage = "ADB bağlantısı aktif değil"
            )
        }
        val marker = "__TVOPT_EXIT__:"
        val wrappedCmd = "( $cmd ) 2>&1; printf '\\n${marker}%d\\n' \$?"
        try {
            val result = withTimeoutOrNull(timeoutSec.toLong().coerceAtLeast(1L) * 1000L) {
                val stream = openStream("shell:$wrappedCmd")
                try {
                    val input = stream.openInputStream()
                    val buffer = ByteArray(8192)
                    val baos = ByteArrayOutputStream()
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        baos.write(buffer, 0, read)
                    }
                    baos.toString(Charsets.UTF_8.name())
                } finally {
                    try {
                        stream.close()
                    } catch (_: Throwable) {
                    }
                }
            }
            val elapsed = System.currentTimeMillis() - start
            if (result == null) {
                return@withContext ShellResult(
                    success = false,
                    exitCode = -1,
                    stdout = "",
                    stderr = "",
                    durationMs = elapsed,
                    errorMessage = "ADB komutu zaman aşımına uğradı (${timeoutSec}s)"
                )
            }
            val idx = result.lastIndexOf(marker)
            if (idx >= 0) {
                val cleanOut = result.substring(0, idx).trimEnd('\r', '\n')
                val codeStr = result.substring(idx + marker.length).trim().lineSequence().firstOrNull().orEmpty()
                val exitCode = codeStr.toIntOrNull() ?: 0
                ShellResult(
                    success = exitCode == 0,
                    exitCode = exitCode,
                    stdout = cleanOut,
                    stderr = "",
                    durationMs = elapsed
                )
            } else {
                ShellResult(
                    success = true,
                    exitCode = 0,
                    stdout = result.trimEnd('\r', '\n'),
                    stderr = "",
                    durationMs = elapsed
                )
            }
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

    fun closeQuietly() {
        try {
            disconnect()
        } catch (_: Throwable) {
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: LocalAdbManager? = null

        fun getInstance(context: Context): LocalAdbManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: LocalAdbManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
