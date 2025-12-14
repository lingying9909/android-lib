package com.ling.solow.baselib.utils

import android.annotation.SuppressLint

object ReflectUtil {
    @SuppressLint("PrivateApi")
    @Throws(IllegalAccessException::class, IllegalArgumentException::class)
    fun setEnumField(obj: Any, value: String, name: String) {
        val field = obj.javaClass.getField(name)
        val enumClass = field.type as Class<out Enum<*>> // 关键修改：使用 out 投影
        @Suppress("UNCHECKED_CAST") // 添加抑制警告注解
        val enumValue = java.lang.Enum.valueOf(enumClass as Class<Enum<*>> as Class<out Enum<*>?>, value)
        field.set(obj, enumValue)
    }

    @SuppressLint("PrivateApi")
    fun getField(obj: Any, name: String): Any? {
        val field = obj.javaClass.getDeclaredField(name)
        field.isAccessible = true
        return field.get(obj)
    }
}