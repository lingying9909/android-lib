package com.ling.solow.baselib.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import java.io.File
import androidx.core.net.toUri
import timber.log.Timber


object PackageUtil {
    fun launchAppByPackageName(context: Context, packageName: String?): Boolean {
        packageName?.let {
            try {
                // 获取应用的启动Intent
                val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                intent?.let {
                    context.startActivity(intent)
                    return true
                }
            } catch (e: Exception) {
                Timber.w(e)
            }

            return startAppMainLauncher(context, packageName)
        }

        return false
    }

    fun startAppMainLauncher(context: Context, packageName: String?): Boolean {
        return packageName?.let {
            val intent = Intent(Intent.ACTION_MAIN)
            intent.addCategory(Intent.CATEGORY_LAUNCHER)
            intent.setPackage(packageName)
            if (null == intent.resolveActivity(context.packageManager)) {
                false
            } else {
                context.startActivity(intent)
                true
            }
        } ?: false
    }

    fun getPkgInfo(context: Context, packageName: String): PackageInfo? {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
        } catch (e: Exception) {
            Timber.w(e)
            null
        }
    }

    fun parseApkInfo(context: Context, apkPath: String?): PackageInfo? {
        return try {
            if (apkPath.isNullOrBlank()) {
                null
            } else if (!File(apkPath).exists()) {
                null
            } else {
                context.packageManager.getPackageArchiveInfo(apkPath, PackageManager.GET_META_DATA);
            }
        } catch (e: Exception) {
            Timber.w(e)
            null
        }
    }

    fun uninstallPkg(context: Context, pkgName: String) {
        val packageUri = "package:$pkgName".toUri()

        try {
            val uninstallIntent = Intent(Intent.ACTION_DELETE, packageUri)
            uninstallIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            context.startActivity(uninstallIntent)
        } catch (e: ActivityNotFoundException) {
            // 回退方案
            try {
                val uninstallIntent = Intent(Intent.ACTION_UNINSTALL_PACKAGE, packageUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(Intent.EXTRA_RETURN_RESULT, true)
                }
                context.startActivity(uninstallIntent)
            } catch (e2: Exception) {
                Timber.e(e2)
                throw e
            }
        } catch (e: Exception) {
            Timber.e(e)
            throw e
        }
    }
}