package com.ling.solow.baselib.utils

import android.content.Context
// import android.util.Log
import com.ling.solow.baselib.cryptography.MD
import com.ling.solow.baselib.inherent.firmwareinfo.BuildInfo
import com.ling.solow.baselib.inherent.hardwareinfo.CPUInfo
import com.ling.solow.baselib.inherent.hardwareinfo.EthernetInfo
// import com.solow.baselib.inherent.hardwareinfo.TelephonyInfo
import com.ling.solow.baselib.inherent.hardwareinfo.WifiHardwareInfo
import com.ling.solow.baselib.inherent.softwareinfo.AndroidSysInfo

object AndroidUtil {
    private const val TAG = "AndroidUtil"
    fun generateUniqueId(context: Context): String {
        // val androidId = AndroidSysInfo.getAndroidId(context)
        // Log.d(TAG, "AndroidId=$androidId")

        val buildInfo =
            BuildInfo.getBoard() + "|" + BuildInfo.getBrand() + "|" + BuildInfo.getDevice() + "|" + BuildInfo.getHardware() +
                    "|" + BuildInfo.getManufacturer() + "|" + BuildInfo.getModel() + "|" + BuildInfo.getProduct() + "|" + BuildInfo.getSerial()
        // Log.d(TAG, "Build info=$buildInfo")

        val ethernetMac =
            EthernetInfo.getEthernetMacViaNetworkInterface() ?: EthernetInfo.getEthernetMac()
        // Log.d(TAG, "Ethernet Mac=$ethernetMac")
        val wifiMac = WifiHardwareInfo.getMacAddress(context).ifEmpty {
            WifiHardwareInfo.getWlan0Mac()
        }
        // Log.d(TAG, "WiFi Mac=$wifiMac")

//        val devId = TelephonyInfo.getDeviceId(context)
//        Log.d(TAG, "Telephony DeviceId=$devId")
//        val imei = TelephonyInfo.getIMEI(context)
//        Log.d(TAG, "Telephony IMEI=$imei")
//        val meid = TelephonyInfo.getMEID(context)
//        Log.d(TAG, "Telephony MEID=$meid")

        val cpuSerial = CPUInfo.getCPUSerial()
        // Log.d(TAG, "CPU serial=$cpuSerial")

        val uniqueId = buildString {
//            append(androidId)
            append(buildInfo)
            if (ethernetMac.isNotEmpty()) append(ethernetMac)
            append(wifiMac)
//            if (devId.isNotEmpty()) append(devId)
//            if (imei.isNotEmpty()) append(imei)
//            if (meid.isNotEmpty()) append(meid)
            if (cpuSerial?.isNotEmpty() == true) append(cpuSerial)
        }

        val uuid = MD.digest(uniqueId, "SHA-256") ?: ""
        // Log.d(TAG, "UUID=$uuid")
        return uuid
    }
}