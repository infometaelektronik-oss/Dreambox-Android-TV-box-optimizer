package com.example.shell

import android.content.Context
import androidx.annotation.Keep
import com.example.IShellUserService
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

@Keep
class ShellUserService : IShellUserService.Stub {

    @Keep
    constructor()

    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context)

    override fun destroy() {
        exitProcess(0)
    }

    override fun execCommand(cmd: String, timeoutSec: Int): String {
        val start = System.currentTimeMillis()
        val json = JSONObject()
        var process: Process? = null
        return try {
            val pb = ProcessBuilder("sh", "-c", cmd)
            process = pb.start()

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
            if (!finished) {
                process.destroyForcibly()
                outThread.join(500)
                errThread.join(500)
                json.put("success", false)
                json.put("exitCode", -1)
                json.put("stdout", stdoutBuilder.toString())
                json.put("stderr", stderrBuilder.toString())
                json.put("durationMs", System.currentTimeMillis() - start)
                json.put("errorMessage", "Komut zaman aşımına uğradı (${timeoutSec}s)")
            } else {
                outThread.join(1000)
                errThread.join(1000)
                val code = process.exitValue()
                json.put("success", code == 0)
                json.put("exitCode", code)
                json.put("stdout", stdoutBuilder.toString())
                json.put("stderr", stderrBuilder.toString())
                json.put("durationMs", System.currentTimeMillis() - start)
            }
            json.toString()
        } catch (t: Throwable) {
            try {
                process?.destroyForcibly()
            } catch (_: Throwable) {
            }
            json.put("success", false)
            json.put("exitCode", -1)
            json.put("stdout", "")
            json.put("stderr", "")
            json.put("durationMs", System.currentTimeMillis() - start)
            json.put("errorMessage", t.message ?: t.javaClass.simpleName)
            json.toString()
        }
    }
}
