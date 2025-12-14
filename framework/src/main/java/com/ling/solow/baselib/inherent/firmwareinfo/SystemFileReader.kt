package com.ling.solow.baselib.inherent.firmwareinfo

import java.io.BufferedReader
import java.io.FileReader


object SystemFileReader {
    fun read(path:String, defaultValue: String):String {
        return try {
            val reader = BufferedReader(FileReader(path))
            val line = reader.readLine()
            reader.close()
            line
        } catch(e: Exception) {
            defaultValue
        }
    }
}