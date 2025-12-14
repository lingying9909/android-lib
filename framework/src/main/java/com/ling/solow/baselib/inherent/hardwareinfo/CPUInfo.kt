package com.ling.solow.baselib.inherent.hardwareinfo


object CPUInfo {
    fun getCPUSerial(): String? {
        return try {
            Runtime.getRuntime().exec("cat /proc/cpuinfo").inputStream.use { inputStream ->
                inputStream.bufferedReader().useLines { lines ->
                    lines.firstOrNull { it.contains("Serial") }
                        ?.split(":")
                        ?.getOrNull(1)
                        ?.trim()
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}