package com.ling.solow.common.android

import android.annotation.SuppressLint
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import java.util.Locale

@SuppressLint("ConstantLocale")
object StringResourceFollowSystem {
    var currentLanguage: String by mutableStateOf(Locale.getDefault().language)

    @Composable
    fun getString(@StringRes resId: Int): String {
        // 通过监听currentLanguage变化触发重组
        currentLanguage
        return stringResource(resId)
    }

    @Composable
    fun getString(@StringRes resId: Int, vararg formatArgs: Any): String {
        currentLanguage
        return stringResource(resId, *formatArgs)
    }
}