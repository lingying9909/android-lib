package com.ling.solow.baselib.utils

import android.graphics.Bitmap
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

object FileUtil {
    @JvmStatic
    @Throws(IOException::class, SecurityException::class)
    fun createFileDir(dir: String): File {
        val target = File(dir)
        if (target.exists() && target.isDirectory) {
            return target
        }

        if (target.mkdirs() && target.exists()) {
            return target
        }

        throw IOException("Make dir \"$dir\" failed")
    }

    @JvmStatic
    @Throws(IOException::class, SecurityException::class)
    fun createFileDir(target: File): File {
        if (target.exists() && target.isDirectory) {
            return target
        }
        if (target.mkdirs() && target.exists()) {
            return target
        }

        throw IOException("Make dir \"${target.path}\" failed")
    }

    @JvmStatic
    fun getDirSizeMB(rootDir: File?): Double {
        if (null == rootDir || !rootDir.exists() || !rootDir.isDirectory()) {
            return 0.0
        }
        val files = rootDir.listFiles()
        if (null == files) return 0.0

        var totalBytes: Long = 0
        for (file in files) {
            totalBytes += file.length()
        }
        return totalBytes / (1024.0 * 1024.0)
    }

    @Throws(IOException::class)
    fun readAllBytesLegacy(filePath: String): ByteArray {
        return readAllBytesLegacy(File(filePath))
    }

    @JvmStatic
    @Throws(IOException::class)
    fun readAllBytesLegacy(file: File?): ByteArray {
        var fis: FileInputStream? = null
        try {
            fis = FileInputStream(file)
            val bos = ByteArrayOutputStream()
            val buffer = ByteArray(1024)
            var length: Int
            while ((fis.read(buffer).also { length = it }) != -1) {
                bos.write(buffer, 0, length)
            }
            return bos.toByteArray()
        } finally {
            fis?.close()
        }
    }

    @Throws(IOException::class)
    fun writeFileLegacy(filePath: String, content: String?) {
        if (null == content) {
            return
        }
        writeFileLegacy(filePath, content.toByteArray())
    }

    @JvmStatic
    @Throws(IOException::class)
    fun writeFileLegacy(file: File?, content: String?) {
        if (null == content) {
            return
        }
        writeFileLegacy(file, content.toByteArray())
    }

    @Throws(IOException::class)
    fun writeFileLegacy(filePath: String, content: ByteArray?) {
        writeFileLegacy(File(filePath), content)
    }

    @Throws(IOException::class)
    fun writeFileLegacy(file: File?, content: ByteArray?) {
        var fos: FileOutputStream? = null
        try {
            fos = FileOutputStream(file) // 默认行为：CREATE + TRUNCATE_EXISTING
            fos.write(content)
        } finally {
            fos?.close()
        }
    }

    fun saveBitmap(bitmap: Bitmap, dir: File): File? {
        val imageFile: File = File(dir,  "${System.currentTimeMillis()}_${UUID.randomUUID().toString().substring(0, 8)}.jpg")
        return try {
            FileOutputStream(imageFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos)
                imageFile
            }
        } catch (e: IOException) {
            Timber.e(e)
            null
        }
    }
}
