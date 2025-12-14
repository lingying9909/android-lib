package com.ling.solow.baselib.inherent.softwareinfo

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings

object AndroidSysInfo {
    @SuppressLint("HardwareIds")
    fun getAndroidId(context: Context?): String? {
        if (null == context) {
            return null
        }
        return Settings.Secure.getString(
            context.applicationContext.contentResolver,
            Settings.Secure.ANDROID_ID
        )
    }

    fun getSerialNo(): String {
        return if (checkPermission("getSerial")) {
            try {
                Build.getSerial()
            } catch (e: SecurityException) {
                "unknown"
            }
        } else {
            "unknown"
        }
    }

    private fun checkPermission(name: String): Boolean {
        return try {
            // 尝试反射检查权限
            val method = Build::class.java.getDeclaredMethod(name)
            method.isAccessible = true
            true
        } catch (e: Exception) {
            false
        }
    }
}
