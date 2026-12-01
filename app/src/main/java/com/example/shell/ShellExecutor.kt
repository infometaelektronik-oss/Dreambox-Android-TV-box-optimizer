package com.example.shell

interface ShellExecutor {
    suspend fun exec(cmd: String, timeoutSec: Int = 15): ShellResult
}
