package com.ling.solow.baselib.inherent.hardwareinfo

import com.ling.solow.baselib.inherent.firmwareinfo.SystemFileReader
import timber.log.Timber
import java.net.NetworkInterface


object EthernetInfo {
    fun getEthernetMacViaNetworkInterface(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (networkInterface.name.startsWith("eth")) {
                    val macBytes = networkInterface.getHardwareAddress()
                    if (macBytes != null) {
                        val sb = StringBuilder()
                        for (b in macBytes) {
                            sb.append(String.format("%02X:", b))
                        }
                        if (sb.isNotEmpty()) {
                            sb.deleteCharAt(sb.length - 1)
                        }
                        return sb.toString()
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e)
        }
        return null
    }

    fun getEthernetMac():String {
        val possiblePaths = arrayOf(
            "/sys/class/net/eth0/address",
            "/sys/class/net/eth1/address",
            "/sys/class/net/ethernet0/address",
            "/sys/class/net/eth0_0/address"
        )

        var mac = ""
        possiblePaths.forEach { path->
            mac = SystemFileReader.read(path, "").trim()
            if (mac.isNotEmpty()) {
                return mac
            }
        }

        return mac.ifEmpty { "02:00:00:00:00:00" }
    }
}