package com.ling.solow.common.di.module

import android.content.Context
import com.ling.solow.manager.download.DownloadManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DownloaderModule {

    @Provides
    @Singleton
    fun provideDownloadManager(@ApplicationContext context: Context): DownloadManager {
        val downloadMgr = DownloadManager()
        downloadMgr.init(context)
        return downloadMgr
    }
}