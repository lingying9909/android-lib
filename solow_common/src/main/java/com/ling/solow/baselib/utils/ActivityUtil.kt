package com.ling.solow.baselib.utils

import android.app.ActivityManager
import android.content.Context
import android.os.Build

object ActivityUtil {
    fun getTopActivity(context: Context): String? {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager?
        if (activityManager == null) return null

        // 获取当前正在运行的任务栈（仅限自己的应用）
        val appTasks = activityManager.appTasks
        if (appTasks != null && !appTasks.isEmpty()) {
            val taskInfo = appTasks[0]!!.taskInfo
            if (taskInfo != null && taskInfo.topActivity != null) {
                return taskInfo.topActivity!!.className
            }
        }

        // 旧方法（Android 10 及以下可用）
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val runningTasks = activityManager.getRunningTasks(1)
            if (runningTasks != null && !runningTasks.isEmpty()) {
                val topActivity = runningTasks[0]!!.topActivity
                return topActivity?.className
            }
        }

        return null
    }
}
