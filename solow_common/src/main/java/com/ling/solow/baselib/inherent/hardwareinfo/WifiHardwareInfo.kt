package com.ling.solow.baselib.inherent.hardwareinfo

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.WifiManager
import com.ling.solow.baselib.inherent.firmwareinfo.SystemFileReader

object WifiHardwareInfo {
    @SuppressLint("HardwareIds")
    fun getMacAddress(context: Context): String {
        val wifiManager: WifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        return wifiManager.connectionInfo.macAddress
    }

    fun getWlan0Mac():String {
        val wlan0Mac = SystemFileReader.read("/sys/class/net/wlan0/address", "").trim()
        return wlan0Mac.ifEmpty {
            "02:00:00:00:00:00"
        }
    }
}