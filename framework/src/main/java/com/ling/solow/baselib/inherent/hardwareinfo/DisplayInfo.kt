package com.ling.solow.baselib.inherent.hardwareinfo

import android.content.Context
import android.graphics.Point
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager

object DisplayInfo {
    data class Screen(var width: Int, var height: Int)

    var displayMetrics: DisplayMetrics? = null
        private set

    var screenSize: Screen = Screen(0, 0)

    @JvmStatic
    fun init(ctx: Context) {
        displayMetrics = ctx.applicationContext
            .resources
            .displayMetrics

        val windowManager: WindowManager? = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager?
        windowManager?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val windowMetrics = it.currentWindowMetrics
                val bounds = windowMetrics.bounds
                screenSize.width = bounds.width()
                screenSize.height = bounds.height()
            } else {
                val display = it.defaultDisplay
                val size = Point()
                display.getSize(size)
                screenSize.width = size.x
                screenSize.height = size.y
            }
        }
    }

    @JvmStatic
    fun getScreen(): Screen? {
        return displayMetrics?.let {
            Screen(it.widthPixels, it.heightPixels)
        }
    }
}
