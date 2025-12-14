package com.ling.solow.baselib.helper;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.NetworkRequest;
import android.net.wifi.SupplicantState;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;

import com.ling.solow.baselib.enums.NetworkState;

import timber.log.Timber;

public class ConnectivityHelper {
    ConnectivityManager connectivityManager;
    WifiManager wifiManager;

    public ConnectivityHelper(Context context) {
        if (null == context) {
            return;
        }
        connectivityManager =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    }

    public boolean isNetworkAvailable() {
        if (null == connectivityManager) {
            return false;
        }
        NetworkInfo activeNetwork = connectivityManager.getActiveNetworkInfo();
        return activeNetwork != null && activeNetwork.isConnectedOrConnecting();
    }

    public boolean isEthernetConnected() {
        if (null == connectivityManager) {
            return false;
        }
        NetworkInfo ethernetInfo = connectivityManager.getNetworkInfo(ConnectivityManager.TYPE_ETHERNET);
        return ethernetInfo != null && ethernetInfo.isConnected();
    }

    public boolean isWifiConnected() {
        if (null == connectivityManager) {
            return false;
        }
        NetworkInfo wifiInfo = connectivityManager.getNetworkInfo(ConnectivityManager.TYPE_WIFI);
        return wifiInfo != null && wifiInfo.isConnected();
    }

    /**
     * checkNetworkAvailable 检查网络是否可用
     * @return -1 - 不可用
     *         Ethernet_Connected_Available - 有线联网；WiFi_Connected_Available - Wi-Fi联网
     */
    public int checkNetworkAvailable() {
        // 检查有线网络
        if (isEthernetConnected()) {
            if (isNetworkAvailable()) {
                Timber.d("有线网络已联网");
                return NetworkState.Ethernet_Connected_Available.getState();
            } else {
                Timber.d("有线网络已连接但未联网");
            }
        } else {
            Timber.d("有线网络未连接");
        }

        // 检查Wi-Fi网络
        if (isWifiConnected()) {
            Timber.d("Wi-Fi已连接");
            // 检查Wi-Fi是否配置正确
            WifiInfo wifiInfo = wifiManager.getConnectionInfo();
            if (wifiInfo.getNetworkId() != -1) {
                Timber.d("Wi-Fi已配置");
                if (isNetworkAvailable()) {
                    Timber.d("Wi-Fi已联网");
                    return NetworkState.WiFi_Connected_Available.getState();
                } else {
                    Timber.d("Wi-Fi已配置但未联网");
                }
            } else {
                Timber.d("Wi-Fi未配置");
            }
        } else {
            Timber.d("Wi-Fi未连接");
        }

        return NetworkState.NETWORK_Unavailable.getState();
    }

    public boolean registerNetworkMonitor(ConnectivityManager.NetworkCallback callback) {
        if (null == connectivityManager || null == callback) {
            return false;
        }

        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
        connectivityManager.registerNetworkCallback(request, callback);
        return true;
    }

    public void unregisterNetworkMonitor(ConnectivityManager.NetworkCallback callback) {
        if (null == connectivityManager || null == callback) {
            return;
        }
        connectivityManager.unregisterNetworkCallback(callback);
    }

    public boolean isSupplicantWiFi(String ssid) {
        WifiInfo wifiInfo = wifiManager.getConnectionInfo();
        if (wifiInfo != null && wifiInfo.getNetworkId() != -1) {
            String currentSSID = wifiInfo.getSSID();
            if (currentSSID.equals("\"" + ssid + "\"")) {
                // 已连接到目标WiFi
                SupplicantState supplicantState = wifiInfo.getSupplicantState();
                // 认证完成
                return supplicantState == SupplicantState.COMPLETED;
            }
        }

        return false;
    }
}
