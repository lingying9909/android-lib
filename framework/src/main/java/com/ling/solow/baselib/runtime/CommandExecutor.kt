package com.ling.solow.baselib.runtime

import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader

open class CommandExecutor {
    companion object Default : CommandExecutor() {
        // 提供默认的单例实例
        private const val TAG = "CommandExecutor"
    }

    open fun executeCommand(command: String): CommandResult {
        return try {
            // 执行命令
            val process = Runtime.getRuntime().exec(command)

            // 读取标准输出
            val stdout = BufferedReader(InputStreamReader(process.inputStream))
            val output = StringBuilder()
            var line: String?
            while (stdout.readLine().also { line = it } != null) {
                output.append(line).append("\n")
            }

            // 读取错误输出
            val stderr = BufferedReader(InputStreamReader(process.errorStream))
            val error = StringBuilder()
            while (stderr.readLine().also { line = it } != null) {
                error.append(line).append("\n")
            }

            // 等待命令执行完成
            val exitCode = process.waitFor()

            // 关闭流
            stdout.close()
            stderr.close()
            process.destroy()

            CommandResult(exitCode, output.toString(), error.toString())
        } catch (e: Exception) {
            Log.e(TAG, "执行命令出错: ${e.message}")
            CommandResult(-1, "", e.message ?: "未知错误")
        }
    }

    open fun executeCommands(commands: List<String>): CommandResult {
        val command = commands.joinToString("; ")
        return executeCommand(command)
    }

    // 可以添加配置方法
    var timeout: Long = 30000
    var bufferSize: Int = 1024 * 1024
}

data class CommandResult(
    val exitCode: Int,
    val output: String,
    val error: String
) {
    val isSuccess: Boolean
        get() = exitCode == 0
}