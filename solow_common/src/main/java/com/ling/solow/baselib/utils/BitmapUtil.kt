package com.ling.solow.baselib.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.util.Arrays
import kotlin.math.min

object BitmapUtil {
    @JvmOverloads
    fun base64Bitmap(bitmap: Bitmap, quality: Int = 100, flag: Int = Base64.DEFAULT): String {
        val byteArrayOutputStream = ByteArrayOutputStream()

        // 选择图片压缩格式和质量
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, byteArrayOutputStream)

        val byteArray = byteArrayOutputStream.toByteArray()

        // 分块使用 Base64 编码
        val chunkSize = 1024 * 1024 // 1MB chunks
        val result = StringBuilder()
        var i = 0
        while (i < byteArray.size) {
            val end = min(byteArray.size, i + chunkSize)
            val chunk = Arrays.copyOfRange(byteArray, i, end)
            result.append(Base64.encodeToString(chunk, flag))
            i += chunkSize
        }
        return result.toString()
    }

    fun decodeInputStream(`is`: InputStream, reqWidth: Int, reqHeight: Int): Bitmap? {
        // 使用可重置的流
        var `is` = `is`
        if (!`is`.markSupported()) {
            `is` = BufferedInputStream(`is`)
        }

        // 标记流以便重置
        `is`.mark(Int.Companion.MAX_VALUE)

        try {
            // 第一次解码获取尺寸
            val options = BitmapFactory.Options()
            options.inJustDecodeBounds = true
            BitmapFactory.decodeStream(`is`, null, options)

            // 重置流
            `is`.reset()

            // 计算采样率
            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false

            // 实际解码
            return BitmapFactory.decodeStream(`is`, null, options)
        } catch (e: IOException) {
            // 确保流被重置或关闭
            try {
                `is`.reset()
            } catch (resetEx: IOException) {
            }
        } finally {
            try {
                `is`.close()
            } catch (ioEx: IOException) {
            }
        }

        return null
    }

    fun decodeBitmap(buffer: ByteBuffer, reqWidth: Int, reqHeight: Int): Bitmap? {
        return decodeBitmap(buffer.array(), reqWidth, reqHeight)
    }

    fun decodeBitmap(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
        // 加载图片尺寸
        val options = BitmapFactory.Options()
        options.inJustDecodeBounds = true
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

        // 计算采样率
        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)

        // 实际解码图片
        options.inJustDecodeBounds = false
        return BitmapFactory.decodeByteArray(bytes, reqWidth, reqHeight, options)
    }

    fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2

            while ((halfHeight / inSampleSize) >= reqHeight
                && (halfWidth / inSampleSize) >= reqWidth
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
