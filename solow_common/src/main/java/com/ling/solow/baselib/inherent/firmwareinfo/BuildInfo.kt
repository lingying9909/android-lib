package com.ling.solow.baselib.inherent.firmwareinfo

import android.os.Build

object BuildInfo {
    // 引导加载程序版本号 ro.bootloader
    fun getBootloader(): String {
        return Build.BOOTLOADER
    }

    // 开发板硬件平台 ro.board.board
    fun getBoard(): String {
        return Build.BOARD
    }

    // 品牌标识 ro.product.brand
    fun getBrand(): String {
        return Build.BRAND
    }

    // 设备产品编码 ro.product.device
    fun getDevice(): String {
        return Build.DEVICE
    }

    // 面向用户可见的完整系统版本名称 ro.build.display.id 易变
    fun getDisplay(): String {
        return Build.DISPLAY
    }

    // 设备唯一标识字符串 ro.product.device 不建议使用
    fun getFingerprint(): String {
        return Build.FINGERPRINT
    }

    // 芯片组 ro.hardware
    fun getHardware(): String {
        return Build.HARDWARE
    }

    // 编译Android系统镜像时所使用的构建服务器的主机名 ro.build.host 禁用
    fun getHost(): String {
        return Build.HOST
    }

    // 系统构建的唯一标识符 ro.build.id 易变
    fun getId(): String {
        return Build.ID
    }

    // 制造商名称 ro.product.manufacturer
    fun getManufacturer(): String {
        return Build.MANUFACTURER
    }

    // 产品型号 ro.product.model
    fun getModel(): String {
        return Build.MODEL
    }

    // 产品名称 ro.product.name
    fun getProduct(): String {
        return Build.PRODUCT
    }

    // 硬件序列号 ro.serialno/device_serial
    fun getSerial(): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Build.getSerial()
            } else {
                Build.SERIAL
            }
        } catch (e:SecurityException) {
            ""
        }
    }

    // 设备的特定市场版本或变体 ro.product.sku
    fun getSKU(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SKU
        } else {
            ""
        }
    }

    // 基础操作系统版本 ro.build.version.base_os
    fun getBaseOS(): String {
        return Build.VERSION.BASE_OS
    }

    // 当前系统构建的标签信息 ro.build.tags
    fun getTags(): String {
        return Build.TAGS
    }

    // 当前系统构建的类型 ro.build.type
    fun getType(): String {
        return Build.TYPE
    }

    // 编译Android系统镜像的开发者用户名 ro.build.user
    fun getUser(): String {
        return Build.USER
    }

    // 系统API级别 ro.build.version.sdk
    fun getVersionSDK(): Int {
        return Build.VERSION.SDK_INT
    }

    // 系统API级别 ro.build.version.incremental
    fun getVersionIncremental(): String {
        return Build.VERSION.INCREMENTAL
    }

}