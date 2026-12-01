package com.example.shell

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

class RootSuExecutor {

    suspend fun testRootAvailable(): Result<Boolean> = withContext(Dispatchers.IO) {
        val res = exec("id", 5)
        if (res.success && res.stdout.contains("uid=0")) {
            Result.success(true)
        } else {
            Result.failure(
                IllegalStateException(
                    res.errorMessage ?: res.combinedOutput.ifBlank { "Root (su) yetkisi alınamadı." }
                )
            )
        }
    }

    suspend fun exec(cmd: String, timeoutSec: Int): ShellResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        var process: Process? = null
        try {
            process = ProcessBuilder("su", "-c", cmd).start()
            val stdoutBuilder = StringBuilder()
            val stderrBuilder = StringBuilder()

            val outThread = Thread {
                BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                    val buf = CharArray(4096)
                    var read: Int
                    while (reader.read(buf).also { read = it } != -1) {
                        stdoutBuilder.append(buf, 0, read)
                    }
                }
            }
            val errThread = Thread {
                BufferedReader(InputStreamReader(process.errorStream)).use { reader ->
                    val buf = CharArray(4096)
                    var read: Int
                    while (reader.read(buf).also { read = it } != -1) {
                        stderrBuilder.append(buf, 0, read)
                    }
                }
            }
            outThread.start()
            errThread.start()

            val finished = process.waitFor(timeoutSec.toLong().coerceAtLeast(1L), TimeUnit.SECONDS)
            val elapsed = System.currentTimeMillis() - start
            if (!finished) {
                process.destroyForcibly()
                outThread.join(500)
                errThread.join(500)
                ShellResult(
                    success = false,
                    exitCode = -1,
                    stdout = stdoutBuilder.toString(),
                    stderr = stderrBuilder.toString(),
                    durationMs = elapsed,
                    errorMessage = "Root komutu zaman aşımına uğradı (${timeoutSec}s)"
                )
            } else {
                outThread.join(1000)
                errThread.join(1000)
                val code = process.exitValue()
                ShellResult(
                    success = code == 0,
                    exitCode = code,
                    stdout = stdoutBuilder.toString().trimEnd('\r', '\n'),
                    stderr = stderrBuilder.toString().trimEnd('\r', '\n'),
                    durationMs = elapsed
                )
            }
        } catch (t: Throwable) {
            try {
                process?.destroyForcibly()
            } catch (_: Throwable) {
            }
            ShellResult(
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = "",
                durationMs = System.currentTimeMillis() - start,
                errorMessage = t.message ?: "su çalıştırılamadı"
            )
        }
    }
}
