package com.ling.solow.baselib.utils

import android.content.Context
import com.ling.solow.baselib.runtime.CommandExecutor
import timber.log.Timber
import java.io.File

object ApkUtil {
    suspend fun installApk(context: Context, path: String?): Boolean {
        return silenceInstall(path)
    }

    private fun silenceInstall(path: String?): Boolean {
        if (path.isNullOrBlank()) {
            return false
        }

        if (!File(path).exists()) {
            return false
        }

        val command = "pm install -r $path\n"

        val result = CommandExecutor.executeCommand(command)
        if (result.isSuccess) {
            if (result.output.contains("Success")
                || !(result.output.contains("Failed") || result.output.contains("Failure"))) {
                Timber.d("Install apk[$path] success: ${result.output}")
                return true
            } else {
                Timber.d("Install apk[$path] failed: ${result.output}")
            }
        } else {
            Timber.d("Install apk[$path] failed: ${result.error}")
        }

        return false
    }

    private fun silenceUninstall(pkgName: String) {
        val command = "pm uninstall $pkgName\n"
        CommandExecutor.executeCommand(command)
    }
}