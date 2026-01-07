package com.ling.solow.common.di.module

import android.content.Context
import com.ling.solow.domain.android.connectivity.FlowNetworkMonitor
import com.ling.solow.domain.android.connectivity.NetworkMonitor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkStatusMonitorModule {
    @Provides
    @Singleton
    fun provideNetworkMonitor(
        @ApplicationContext context: Context
    ): NetworkMonitor = FlowNetworkMonitor(context)
}