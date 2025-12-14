package com.ling.solow.baselib.inherent.hardwareinfo

import android.content.Context
import android.os.Build
import android.telephony.TelephonyManager
import androidx.annotation.RequiresPermission

object TelephonyInfo {
    @RequiresPermission("android.permission.READ_PRIVILEGED_PHONE_STATE")
    fun getDeviceId(context: Context): String {
        val telephonyManager: TelephonyManager = context.applicationContext.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        return telephonyManager.deviceId ?: ""
    }

    @RequiresPermission("android.permission.READ_PRIVILEGED_PHONE_STATE")
    fun getIMEI(context: Context): String {
        val telephonyManager: TelephonyManager = context.applicationContext.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            telephonyManager?.imei ?: ""
        } else {
            ""
        }
    }

    @RequiresPermission("android.permission.READ_PRIVILEGED_PHONE_STATE")
    fun getMEID(context: Context): String {
        val telephonyManager: TelephonyManager = context.applicationContext.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            telephonyManager?.meid ?: ""
        } else {
            ""
        }
    }
}