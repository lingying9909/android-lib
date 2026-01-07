package com.ling.solow.common.android

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import androidx.core.content.ContextCompat
import java.io.File
import java.lang.reflect.Method
import java.util.Locale


data class StorageVolumeInfo(
    val description: String,
    val isRemovable: Boolean,
    var state: String,
    var totalSize: Long,
    var availableSize: Long,
    var totalSpace: Long?,
    var availableSpace: Long?,
)

data class StoragePathInfo(
    val path: String,
    val type: String,
    val isPrimary: Boolean,
    val isRemovable: Boolean,
    var totalSize: Long,
    var availableSize: Long,
)

object StorageService {
    fun getAllStoragePaths(context: Context): MutableList<StoragePathInfo> {
        val pathList: MutableList<StoragePathInfo> = ArrayList<StoragePathInfo>()
        var statFs: StatFs

        // 1. 内部存储
        val internalPath = Environment.getDataDirectory().absolutePath
        statFs = StatFs(internalPath)
        val internalInfo = StoragePathInfo(
            path = internalPath,
            type = "Internal",
            isPrimary = true,
            isRemovable = false,
            totalSize = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2) {
                statFs.blockCount.toLong() * statFs.blockSize.toLong()
            } else {
                statFs.blockCountLong * statFs.blockSizeLong
            },
            availableSize = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2) {
                statFs.availableBlocks.toLong() * statFs.blockSize.toLong()
            } else {
                statFs.availableBlocksLong * statFs.blockSizeLong
            }
        )
        pathList.add(internalInfo)

        // 2. 主外部存储
        if (Environment.MEDIA_MOUNTED == Environment.getExternalStorageState()) {
            val externalPath = Environment.getExternalStorageDirectory().absolutePath
            statFs = StatFs(externalPath)
            val externalInfo = StoragePathInfo(
                path = externalPath,
                type = "External",
                isPrimary = true,
                isRemovable = Environment.isExternalStorageRemovable(),
                totalSize = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2) {
                    statFs.blockCount.toLong() * statFs.blockSize.toLong()
                } else {
                    statFs.blockCountLong * statFs.blockSizeLong
                },
                availableSize = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2) {
                    statFs.availableBlocks.toLong() * statFs.blockSize.toLong()
                } else {
                    statFs.availableBlocksLong * statFs.blockSizeLong
                }
            )
            pathList.add(externalInfo)
        }

        // 3. 其他外部存储 (API 19+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            val externalFilesDirs = ContextCompat.getExternalFilesDirs(context, null)
            for (file in externalFilesDirs) {
                file?.absolutePath?.let { path ->
                    // 判断是否已有记录
                    if (pathList.any { it.path == path }) {
                        continue
                    }

                    if (path.contains("/Android/")) {
                        val rootPath = path.substring(0, path.indexOf("/Android/"))
                        statFs = StatFs(rootPath)

                        val info = StoragePathInfo(
                            path = rootPath,
                            type = "External",
                            isPrimary = path == Environment.getExternalStorageDirectory().absolutePath,
                            isRemovable = isPathRemovable(path),
                            totalSize = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2) {
                                statFs.blockCount.toLong() * statFs.blockSize.toLong()
                            } else {
                                statFs.blockCountLong * statFs.blockSizeLong
                            },
                            availableSize = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2) {
                                statFs.availableBlocks.toLong() * statFs.blockSize.toLong()
                            } else {
                                statFs.availableBlocksLong * statFs.blockSizeLong
                            }
                        )
                        pathList.add(info)
                    }
                }
            }
        }
        return pathList
    }

    fun getAllStorageVolumes(context: Context): MutableList<StorageVolumeInfo> {
        val volumeList: MutableList<StorageVolumeInfo> = ArrayList<StorageVolumeInfo>()

        context.getSystemService(Context.STORAGE_SERVICE)

        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager?
            ?: return volumeList
//        val storageStatsManager = context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager?
//            ?: return volumeList

        val storageVolumes: MutableList<StorageVolume> = storageManager.getStorageVolumes()
        for (volume in storageVolumes) {
            val storagePath = getStorageVolumePath(volume)
            storagePath?.let { path ->
                val statFs = StatFs(path)
                val dir: File? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    volume.directory
                } else {
                    null
                }

                val info = StorageVolumeInfo(
                    description = volume.getDescription(context),
                    isRemovable = volume.isRemovable,
                    state = volume.state,
                    totalSize = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2) {
                        statFs.blockCount.toLong() * statFs.blockSize.toLong()
                    } else {
                        statFs.blockCountLong * statFs.blockSizeLong
                    },
                    availableSize = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2) {
                        statFs.availableBlocks.toLong() * statFs.blockSize.toLong()
                    } else {
                        statFs.availableBlocksLong * statFs.blockSizeLong
                    },
                    totalSpace = dir?.totalSpace,
                    availableSpace = dir?.freeSpace
                )

                volumeList.add(info)
            }
        }

        return volumeList
    }

    private fun getStorageVolumePath(storageVolume: StorageVolume): String? {
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val getPathMethod: Method = storageVolume.javaClass.getMethod("getPath")
            getPathMethod.invoke(storageVolume) as kotlin.String
        } else {
            storageVolume.directory?.path
        }
    }

    /**
     * 判断路径是否可移动 (简单实现)
     */
    private fun isPathRemovable(path: String): Boolean {
        // 简单的启发式判断
        return path.lowercase(Locale.getDefault()).contains("sd") ||
                path.contains("ext") || (path != Environment.getDataDirectory().absolutePath)
    }
}