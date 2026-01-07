package com.ling.solow.common.di.module

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import com.ling.solow.common.di.qualifier.AndroidId
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AndroidPropModule {

    @SuppressLint("HardwareIds")
    @Provides
    @Singleton
    @AndroidId
    fun provideAndroidId(@ApplicationContext context: Context): String {
        return Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        )
    }
}