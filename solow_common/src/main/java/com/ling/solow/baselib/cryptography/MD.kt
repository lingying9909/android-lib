package com.ling.solow.baselib.cryptography

import timber.log.Timber
import java.io.File
import java.io.UnsupportedEncodingException
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException


object MD {
    fun digest(input:String, algorithm: String):String? {
        try {
            val digest = MessageDigest.getInstance(algorithm)
            val hash = digest.digest(input.toByteArray(Charsets.UTF_8))

            // 将字节数组转换为十六进制字符串
            val hexString = StringBuilder()
            for (b in hash) {
                val hex = Integer.toHexString(0xff and b.toInt())
                if (hex.length == 1) hexString.append('0')
                hexString.append(hex)
            }
            return hexString.toString()
        } catch (e: NoSuchAlgorithmException) {
            Timber.e(e)
        } catch (e: UnsupportedEncodingException) {
            Timber.e(e)
        }

        return null
    }

    fun calculateFileMD5WithBuffer(file: File): String? {
        return try {
            val digest = MessageDigest.getInstance("MD5")
            val buffer = ByteArray(8192)

            file.inputStream().use { input ->
                var bytesRead: Int
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    digest.update(buffer, 0, bytesRead)
                }
            }

            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            Timber.e(e)
            null
        }
    }
}