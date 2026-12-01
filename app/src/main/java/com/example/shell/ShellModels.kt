package com.example.shell

data class ShellResult(
    val success: Boolean,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
) {
    val combinedOutput: String
        get() = buildString {
            if (stdout.isNotBlank()) append(stdout.trimEnd())
            if (stderr.isNotBlank()) {
                if (isNotEmpty()) append("\n")
                append("[STDERR] ").append(stderr.trimEnd())
            }
            if (!errorMessage.isNullOrBlank()) {
                if (isNotEmpty()) append("\n")
                append("[HATA] ").append(errorMessage)
            }
        }.ifBlank { if (success) "(çıktı yok)" else "Çıkış kodu: $exitCode" }
}

enum class ConnectionMode(val displayName: String) {
    NONE("Bağlantı Yok"),
    LOOPBACK_ADB("Loopback ADB (127.0.0.1)"),
    SHIZUKU("Shizuku"),
    ROOT_SU("Root (su)")
}

data class ConnectionStatus(
    val isConnected: Boolean = false,
    val isRoot: Boolean = false,
    val mode: ConnectionMode = ConnectionMode.NONE,
    val uidText: String = "",
    val detail: String = "Henüz bağlantı kurulmadı",
    val lastError: String? = null,
    val needsAdbAuthorizationHint: Boolean = false,
    val isConnecting: Boolean = false
) {
    val topBarLabel: String
        get() = when {
            isConnecting -> "Bağlanıyor..."
            !isConnected -> "Bağlantı yok"
            isRoot -> "Bağlı (root)"
            else -> "Bağlı"
        }
}

data class LogEntry(
    val id: Long,
    val timestamp: String,
    val command: String,
    val output: String,
    val isSuccess: Boolean,
    val exitCode: Int,
    val durationMs: Long
)
