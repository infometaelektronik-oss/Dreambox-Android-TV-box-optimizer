package com.example.shell

import android.content.Context
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

class UnifiedShellManager(context: Context) : ShellExecutor {

    private val appContext = context.applicationContext
    val adbManager = LocalAdbManager.getInstance(appContext)
    val shizukuExecutor = ShizukuShellExecutor(appContext)
    private val rootSuExecutor = RootSuExecutor()

    private val connectMutex = Mutex()
    private val logIdGen = AtomicLong(0L)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val _status = MutableStateFlow(ConnectionStatus())
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    suspend fun connectAuto(): ConnectionStatus = connectMutex.withLock {
        _status.value = _status.value.copy(isConnecting = true, lastError = null)
        val errors = mutableListOf<String>()

        // 1. Loopback ADB (127.0.0.1:5555)
        val adbConnect = adbManager.connectTo("127.0.0.1", 5555, timeoutMs = 8_000L)
        if (adbConnect.isSuccess) {
            var idResult = adbManager.execShell("id", 5)
            if (idResult.success && !idResult.stdout.contains("uid=0")) {
                // Try switching adbd to root on userdebug builds
                val rootAttempt = adbManager.tryAdbdRoot()
                if (rootAttempt.getOrDefault(false)) {
                    delay(1200L)
                    adbManager.connectTo("127.0.0.1", 5555, timeoutMs = 6_000L)
                    idResult = adbManager.execShell("id", 5)
                }
            }
            if (idResult.success) {
                val isRoot = idResult.stdout.contains("uid=0")
                val status = ConnectionStatus(
                    isConnected = true,
                    isRoot = isRoot,
                    mode = ConnectionMode.LOOPBACK_ADB,
                    uidText = idResult.stdout.trim(),
                    detail = "127.0.0.1:5555 üzerinden bağlı" + if (isRoot) " (adbd root)" else " (shell)",
                    lastError = null,
                    needsAdbAuthorizationHint = false,
                    isConnecting = false
                )
                _status.value = status
                appendLog("connect 127.0.0.1:5555 && id", idResult)
                return@withLock status
            } else {
                errors += "ADB bağlı ama kabuk yanıt vermedi: ${idResult.errorMessage ?: idResult.combinedOutput}"
            }
        } else {
            val msg = adbConnect.exceptionOrNull()?.message ?: "127.0.0.1:5555 bağlantı hatası"
            errors += "Loopback ADB: $msg"
        }

        // 2. Shizuku
        if (shizukuExecutor.isBinderReady()) {
            if (shizukuExecutor.hasPermission()) {
                val bindRes = shizukuExecutor.ensureBound()
                if (bindRes.isSuccess) {
                    val idResult = shizukuExecutor.exec("id", 5)
                    if (idResult.success) {
                        val isRoot = idResult.stdout.contains("uid=0")
                        val status = ConnectionStatus(
                            isConnected = true,
                            isRoot = isRoot,
                            mode = ConnectionMode.SHIZUKU,
                            uidText = idResult.stdout.trim(),
                            detail = "Shizuku ile bağlı" + if (isRoot) " (root)" else " (shell)",
                            lastError = null,
                            needsAdbAuthorizationHint = false,
                            isConnecting = false
                        )
                        _status.value = status
                        appendLog("shizuku: id", idResult)
                        return@withLock status
                    } else {
                        errors += "Shizuku: ${idResult.errorMessage ?: idResult.combinedOutput}"
                    }
                } else {
                    errors += "Shizuku: ${bindRes.exceptionOrNull()?.message ?: "Servis bağlanamadı"}"
                }
            } else {
                errors += "Shizuku çalışıyor ancak uygulama izni verilmedi."
            }
        } else {
            errors += "Shizuku servisi aktif değil."
        }

        // 3. Root (su)
        val rootCheck = rootSuExecutor.testRootAvailable()
        if (rootCheck.isSuccess) {
            val idResult = rootSuExecutor.exec("id", 5)
            val status = ConnectionStatus(
                isConnected = true,
                isRoot = true,
                mode = ConnectionMode.ROOT_SU,
                uidText = idResult.stdout.trim(),
                detail = "Doğrudan su (root) ile bağlı",
                lastError = null,
                needsAdbAuthorizationHint = false,
                isConnecting = false
            )
            _status.value = status
            appendLog("su -c id", idResult)
            return@withLock status
        } else {
            errors += "Root (su): ${rootCheck.exceptionOrNull()?.message ?: "Root yok"}"
        }

        val combinedError = errors.joinToString("\n")
        val needsAuthHint = combinedError.contains("izin", ignoreCase = true) ||
            combinedError.contains("zaman aşımı", ignoreCase = true) ||
            combinedError.contains("reddedildi", ignoreCase = true) ||
            combinedError.contains("ECONNREFUSED", ignoreCase = true)

        val failedStatus = ConnectionStatus(
            isConnected = false,
            isRoot = false,
            mode = ConnectionMode.NONE,
            uidText = "",
            detail = "Hiçbir yöntemle bağlantı kurulamadı",
            lastError = combinedError,
            needsAdbAuthorizationHint = needsAuthHint,
            isConnecting = false
        )
        _status.value = failedStatus
        appendLog(
            "auto-connect",
            ShellResult(
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = "",
                errorMessage = combinedError
            )
        )
        failedStatus
    }

    suspend fun connectCustomAdb(host: String, port: Int): Result<ConnectionStatus> = connectMutex.withLock {
        _status.value = _status.value.copy(isConnecting = true, lastError = null)
        val res = adbManager.connectTo(host.trim(), port, timeoutMs = 10_000L)
        if (res.isFailure) {
            val err = res.exceptionOrNull()?.message ?: "ADB bağlantısı başarısız"
            _status.value = _status.value.copy(
                isConnected = false,
                isRoot = false,
                mode = ConnectionMode.NONE,
                detail = "ADB bağlantısı başarısız ($host:$port)",
                lastError = err,
                needsAdbAuthorizationHint = true,
                isConnecting = false
            )
            appendLog("connect $host:$port", ShellResult(false, -1, "", "", errorMessage = err))
            return@withLock Result.failure(IllegalStateException(err))
        }
        var idRes = adbManager.execShell("id", 5)
        if (idRes.success && !idRes.stdout.contains("uid=0")) {
            val rootAttempt = adbManager.tryAdbdRoot()
            if (rootAttempt.getOrDefault(false)) {
                delay(1200L)
                adbManager.connectTo(host.trim(), port, timeoutMs = 6_000L)
                idRes = adbManager.execShell("id", 5)
            }
        }
        if (idRes.success) {
            val isRoot = idRes.stdout.contains("uid=0")
            val st = ConnectionStatus(
                isConnected = true,
                isRoot = isRoot,
                mode = ConnectionMode.LOOPBACK_ADB,
                uidText = idRes.stdout.trim(),
                detail = "$host:$port üzerinden bağlı" + if (isRoot) " (adbd root)" else " (shell)",
                lastError = null,
                needsAdbAuthorizationHint = false,
                isConnecting = false
            )
            _status.value = st
            appendLog("connect $host:$port && id", idRes)
            Result.success(st)
        } else {
            val err = idRes.errorMessage ?: idRes.combinedOutput
            _status.value = _status.value.copy(
                isConnected = false,
                mode = ConnectionMode.NONE,
                lastError = err,
                isConnecting = false
            )
            appendLog("connect $host:$port && id", idRes)
            Result.failure(IllegalStateException(err))
        }
    }

    suspend fun pairAndConnectWireless(
        host: String,
        pairingPort: Int,
        pairingCode: String,
        connectPort: Int
    ): Result<ConnectionStatus> {
        val pairRes = adbManager.pairDevice(host.trim(), pairingPort, pairingCode.trim())
        if (pairRes.isFailure) {
            val err = pairRes.exceptionOrNull()?.message ?: "Eşleştirme başarısız"
            appendLog("pair $host:$pairingPort", ShellResult(false, -1, "", "", errorMessage = err))
            _status.value = _status.value.copy(lastError = err)
            return Result.failure(IllegalStateException(err))
        }
        appendLog(
            "pair $host:$pairingPort",
            ShellResult(true, 0, "Eşleştirme başarılı", "")
        )
        return connectCustomAdb(host.trim(), connectPort)
    }

    suspend fun tryEscalateAdbRoot(): Result<Boolean> = connectMutex.withLock {
        if (_status.value.mode != ConnectionMode.LOOPBACK_ADB) {
            return@withLock Result.failure(IllegalStateException("Yalnızca ADB bağlantısında adbd root denenebilir."))
        }
        val attempt = adbManager.tryAdbdRoot()
        if (attempt.isFailure) {
            val err = attempt.exceptionOrNull()?.message ?: "adbd root başarısız"
            appendLog("adb root", ShellResult(false, -1, "", "", errorMessage = err))
            return@withLock Result.failure(IllegalStateException(err))
        }
        val supported = attempt.getOrDefault(false)
        if (!supported) {
            appendLog("adb root", ShellResult(false, 1, "adbd production build üzerinde root olamaz", ""))
            return@withLock Result.success(false)
        }
        delay(1200L)
        adbManager.connectTo(adbManager.lastHost, adbManager.lastPort, 6000L)
        val idRes = adbManager.execShell("id", 5)
        appendLog("adb root && id", idRes)
        val isRoot = idRes.success && idRes.stdout.contains("uid=0")
        _status.value = _status.value.copy(
            isRoot = isRoot,
            uidText = idRes.stdout.trim(),
            detail = "${adbManager.lastHost}:${adbManager.lastPort} üzerinden bağlı" + if (isRoot) " (adbd root)" else " (shell)"
        )
        Result.success(isRoot)
    }

    override suspend fun exec(cmd: String, timeoutSec: Int): ShellResult {
        return exec(cmd, timeoutSec, recordInLog = true)
    }

    suspend fun execSilent(cmd: String, timeoutSec: Int = 10): ShellResult {
        return exec(cmd, timeoutSec, recordInLog = false)
    }

    private suspend fun exec(cmd: String, timeoutSec: Int, recordInLog: Boolean): ShellResult {
        val current = _status.value
        if (!current.isConnected || current.mode == ConnectionMode.NONE) {
            val fail = ShellResult(
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = "",
                errorMessage = "Bağlantı yok. Önce ADB, Shizuku veya Root bağlantısı kurun."
            )
            if (recordInLog) appendLog(cmd, fail)
            return fail
        }

        val result = when (current.mode) {
            ConnectionMode.LOOPBACK_ADB -> adbManager.execShell(cmd, timeoutSec)
            ConnectionMode.SHIZUKU -> shizukuExecutor.exec(cmd, timeoutSec)
            ConnectionMode.ROOT_SU -> rootSuExecutor.exec(cmd, timeoutSec)
            ConnectionMode.NONE -> ShellResult(false, -1, "", "", errorMessage = "Bağlantı yok")
        }

        if (recordInLog) {
            appendLog(cmd, result)
        }
        return result
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun appendCustomLog(command: String, output: String, isSuccess: Boolean = true) {
        appendLog(
            command,
            ShellResult(
                success = isSuccess,
                exitCode = if (isSuccess) 0 else 1,
                stdout = if (isSuccess) output else "",
                stderr = if (!isSuccess) output else ""
            )
        )
    }

    private fun appendLog(command: String, result: ShellResult) {
        val entry = LogEntry(
            id = logIdGen.incrementAndGet(),
            timestamp = timeFormatter.format(Date()),
            command = command,
            output = result.combinedOutput,
            isSuccess = result.success,
            exitCode = result.exitCode,
            durationMs = result.durationMs
        )
        _logs.value = (listOf(entry) + _logs.value).take(200)
    }
}
