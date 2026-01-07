package com.ling.solow.domain.android.connectivity

import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {
    val networkStatus: Flow<NetworkStatus>
}

enum class ConnectionType {
    UNKNOWN, ETHERNET, WIFI, CELLULAR, VPN, BLUETOOTH
}

sealed class NetworkStatus {
    object Unavailable : NetworkStatus()
    data class WifiConnected(
        val ssid: String,
        val hasInternet: Boolean,
        val signalStrength: Int? = null
    ) : NetworkStatus()

    data class EthernetConnected(val hasInternet: Boolean) : NetworkStatus()
}