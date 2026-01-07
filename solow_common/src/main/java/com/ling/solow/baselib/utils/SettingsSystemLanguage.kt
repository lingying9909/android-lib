package com.ling.solow.baselib.utils

import android.annotation.SuppressLint
import android.content.res.Configuration
import timber.log.Timber
import java.util.Locale

object SettingsSystemLanguage {
    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    fun setLanguageReflectConfig(newLocale : Locale) {
        try {
            // 方法1: 使用Configuration并设置locale
            val config = Configuration()
            config.setLocale(newLocale)

            config.setLayoutDirection(newLocale)

            // 通过反射获取IActivityManager并调用updatePersistentConfiguration
            val activityManagerClass = Class.forName("android.app.ActivityManager")
            val getServiceMethod = activityManagerClass.getDeclaredMethod("getService")
            val iActivityManager = getServiceMethod.invoke(null)

            val iActivityManagerClass = Class.forName("android.app.IActivityManager")
            val updateConfigMethod = iActivityManagerClass.getDeclaredMethod(
                "updatePersistentConfiguration",
                Configuration::class.java
            )

            updateConfigMethod.invoke(iActivityManager, config)
        } catch (e: Exception) {
            Timber.e(e)
        }
    }
}