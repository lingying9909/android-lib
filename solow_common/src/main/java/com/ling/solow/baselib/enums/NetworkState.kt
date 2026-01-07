package com.ling.solow.baselib.enums

enum class NetworkState(val state: Int) {
    NETWORK_Unavailable(-1),  // 网络不可用
    Ethernet_Connected(0),  // 有线网已连接
    Ethernet_Disconnected(1),  // 有线网断开
    Ethernet_Connected_Available(2),  // 有线网已联网
    Ethernet_Connected_Unavailable(3),  // 有线网已连接但未联网
    WiFi_Connected(4),  // Wi-Fi已连接
    WiFi_Disconnected(5),  // Wi-Fi未连接
    WiFi_Connected_Set(6),  // Wi-Fi已配置
    WiFi_Connected_NotSet(7),  // Wi-Fi未配置
    WiFi_Connected_Available(8),  // Wi-Fi已联网
    WiFi_Connected_Unavailable(9) // Wi-Fi已连接但未联网
}
