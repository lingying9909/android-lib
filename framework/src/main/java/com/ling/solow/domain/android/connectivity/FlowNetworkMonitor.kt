package com.ling.solow.domain.android.connectivity

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class FlowNetworkMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
) : NetworkMonitor {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    override val networkStatus: Flow<NetworkStatus> = callbackFlow {
        val callback = createNetworkCallback { networkStatus ->
            trySend(networkStatus)
        }
        val rssiReceiver = createRssiReceiver { networkStatus ->
            trySend(networkStatus)
        }

        val networkRequest = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
            .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
//            .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
//            .addTransportType(NetworkCapabilities.TRANSPORT_BLUETOOTH)
            .build()

        connectivityManager.registerNetworkCallback(networkRequest, callback)

        ContextCompat.registerReceiver(
            context,
            rssiReceiver,
            IntentFilter(WifiManager.RSSI_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        // 发送初始状态
        trySend(getCurrentNetworkState())

        awaitCancellation().also {
            connectivityManager.unregisterNetworkCallback(callback)
            context.unregisterReceiver(rssiReceiver)
        }
    }.distinctUntilChanged()

    private fun createNetworkCallback(
        onStateChanged: (NetworkStatus) -> Unit
    ): ConnectivityManager.NetworkCallback {
        return object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val currentState = getCurrentNetworkState()
                onStateChanged(currentState)
            }

            override fun onLost(network: Network) {
                onStateChanged(NetworkStatus.Unavailable)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities
            ) {
                onStateChanged(getNetworkStateFromCapabilities(capabilities))
            }
        }
    }

    private fun createRssiReceiver(
        onStrengthChanged: (NetworkStatus) -> Unit
    ): BroadcastReceiver {
        return object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
                    ?.let { capabilities ->
                        if (ConnectionType.WIFI == getConnectionType(capabilities)) {
                            val currentSsid = getCurrentSsid(capabilities)
                            currentSsid?.let { ssid ->
                                val currentRssi = getCurrentRssi(capabilities)
                                currentRssi?.let { rssi ->
                                    val currentLevel =
                                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                                            WifiManager.calculateSignalLevel(rssi, 5)
                                        } else {
                                            wifiManager?.calculateSignalLevel(rssi)
                                        }

                                    val hasInternet =
                                        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                                    onStrengthChanged(
                                        NetworkStatus.wifiConnected(
                                            ssid = ssid,
                                            hasInternet = hasInternet,
                                            signalStrength = currentLevel
                                        )
                                    )
                                }
                            }
                        }
                    }
            }
        }
    }

    private fun getCurrentNetworkState(): NetworkStatus {
        val activeNetwork = connectivityManager.activeNetwork ?: return NetworkStatus.Unavailable
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
            ?: return NetworkStatus.Unavailable
        return getNetworkStateFromCapabilities(capabilities)
    }

    private fun getNetworkStateFromCapabilities(capabilities: NetworkCapabilities): NetworkStatus {
        Timber.d("NetworkCapabilities: $capabilities")
        val connectionType = getConnectionType(capabilities)
        val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isMetered = !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

        return if (ConnectionType.WIFI == connectionType) {
            val ssid = getCurrentSsid(capabilities) ?: "UNKNOWN"
            NetworkStatus.wifiConnected(ssid, hasInternet)
        } else if (ConnectionType.ETHERNET == connectionType) {
            NetworkStatus.ethernetConnected(hasInternet)
        } else {
            NetworkStatus.Unavailable
        }
    }

    private fun getConnectionType(capabilities: NetworkCapabilities): ConnectionType {
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionType.ETHERNET
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionType.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionType.CELLULAR
//            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> ConnectionType.VPN
//            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> ConnectionType.BLUETOOTH
            else -> ConnectionType.UNKNOWN
        }
    }

    private fun getCurrentSsid(capabilities: NetworkCapabilities): String? {
        return if (wifiManager?.isWifiEnabled == true) {
//            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                val connectionInfo = wifiManager.connectionInfo
                connectionInfo?.ssid?.removeSurrounding("\"")
                    ?.takeIf { it != "<unknown ssid>" && it.isNotBlank() }
//            } else {
//                val wifiInfo: WifiInfo = capabilities.transportInfo as WifiInfo
//                wifiInfo.ssid?.takeIf { it != "<unknown ssid>" && it.isNotBlank() }
//            }
        } else null
    }

    private fun getCurrentRssi(capabilities: NetworkCapabilities): Int? {
        return if (wifiManager?.isWifiEnabled == true) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                wifiManager.connectionInfo.rssi
            } else {
                val wifiInfo: WifiInfo = capabilities.transportInfo as WifiInfo
                wifiInfo.rssi
            }
        } else null
    }
}