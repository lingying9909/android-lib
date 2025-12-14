package com.ling.solow.baselib.utils;


import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;

import com.ling.solow.baselib.enums.NetworkState;

import timber.log.Timber;

public class ConnectivityUtil {

    public static boolean isNetworkAvailable(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
        return activeNetwork != null && activeNetwork.isConnectedOrConnecting();
    }

    public static boolean isEthernetConnected(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo ethernetInfo = cm.getNetworkInfo(ConnectivityManager.TYPE_ETHERNET);
        return ethernetInfo != null && ethernetInfo.isConnected();
    }

    public static boolean isWifiConnected(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo wifiInfo = cm.getNetworkInfo(ConnectivityManager.TYPE_WIFI);
        return wifiInfo != null && wifiInfo.isConnected();
    }

    /**
     * checkNetworkAvailable 检查网络是否可用
     * @param context 上下文
     * @return -1 - 不可用
     *         Ethernet_Connected_Available - 有线联网；WiFi_Connected_Available - Wi-Fi联网
     */
    public static int checkNetworkAvailable(Context context) {
        // 检查有线网络
        if (isEthernetConnected(context)) {
            if (isNetworkAvailable(context)) {
                Timber.d("有线网络已联网");
                return NetworkState.Ethernet_Connected_Available.getState();
            } else {
                Timber.d("有线网络已连接但未联网");
            }
        } else {
            Timber.d("有线网络未连接");
        }

        // 检查Wi-Fi网络
        if (isWifiConnected(context)) {
            Timber.d("Wi-Fi已连接");
            // 检查Wi-Fi是否配置正确
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            WifiInfo wifiInfo = wifiManager.getConnectionInfo();
            if (wifiInfo.getNetworkId() != -1) {
                Timber.d("Wi-Fi已配置");
                if (isNetworkAvailable(context)) {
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
}
