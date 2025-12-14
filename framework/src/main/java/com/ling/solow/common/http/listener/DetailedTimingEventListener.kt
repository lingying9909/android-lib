package com.ling.solow.common.http.listener

import okhttp3.Call
import okhttp3.Connection
import okhttp3.EventListener
import okhttp3.Handshake
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import timber.log.Timber
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy

class DetailedTimingEventListener: EventListener() {
    private val callTimings = mutableMapOf<String, CallTiming>()

    // 定义时间记录类
    data class CallTiming(
        var callStart: Long = 0,
        var dnsStart: Long = 0,
        var dnsEnd: Long = 0,
        var connectStart: Long = 0,
        var connectEnd: Long = 0,
        var secureConnectStart: Long = 0,
        var secureConnectEnd: Long = 0,
        var connectionAcquired: Long = 0,
        var requestHeadersStart: Long = 0,
        var requestHeadersEnd: Long = 0,
        var requestBodyStart: Long = 0,
        var requestBodyEnd: Long = 0,
        var responseHeadersStart: Long = 0,
        var responseHeadersEnd: Long = 0,
        var responseBodyStart: Long = 0,
        var responseBodyEnd: Long = 0,
        var connectionReleased: Long = 0
    )

    companion object {
        private const val TAG = "NetworkTiming"
    }

    override fun callStart(call: Call) {
        val key = call.toString()
        callTimings[key] = CallTiming().apply {
            callStart = System.nanoTime()
        }
        logEvent("callStart", call)
    }

    override fun dnsStart(call: Call, domainName: String) {
        updateTiming(call) { it.dnsStart = System.nanoTime() }
        logEvent("dnsStart - 域名: $domainName", call)
    }

    override fun dnsEnd(call: Call, domainName: String, inetAddressList: List<InetAddress>) {
        updateTiming(call) { it.dnsEnd = System.nanoTime() }
        logDuration("DNS解析", call) { it.dnsEnd - it.dnsStart }
        logEvent("dnsEnd - 解析结果: ${inetAddressList.joinToString()}", call)
    }

    override fun connectStart(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy) {
        updateTiming(call) { it.connectStart = System.nanoTime() }
        logEvent("connectStart - 地址: $inetSocketAddress", call)
    }

    override fun secureConnectStart(call: Call) {
        updateTiming(call) { it.secureConnectStart = System.nanoTime() }
        logEvent("secureConnectStart", call)
    }

    override fun secureConnectEnd(call: Call, handshake: Handshake?) {
        updateTiming(call) { it.secureConnectEnd = System.nanoTime() }
        logDuration("TLS握手", call) { it.secureConnectEnd - it.secureConnectStart }
        logEvent("secureConnectEnd", call)
    }

    override fun connectEnd(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy, protocol: Protocol?) {
        updateTiming(call) { it.connectEnd = System.nanoTime() }
        logDuration("TCP连接", call) { it.connectEnd - it.connectStart }
        logEvent("connectEnd - 协议: $protocol", call)
    }

    override fun connectionAcquired(call: Call, connection: Connection) {
        updateTiming(call) { it.connectionAcquired = System.nanoTime() }
        logEvent("connectionAcquired", call)
    }

    override fun requestHeadersStart(call: Call) {
        updateTiming(call) { it.requestHeadersStart = System.nanoTime() }
        logEvent("requestHeadersStart", call)
    }

    override fun requestHeadersEnd(call: Call, request: Request) {
        updateTiming(call) { it.requestHeadersEnd = System.nanoTime() }
        logDuration("请求头发送", call) { it.requestHeadersEnd - it.requestHeadersStart }
        logEvent("requestHeadersEnd - 方法: ${request.method}", call)
    }

    override fun requestBodyStart(call: Call) {
        updateTiming(call) { it.requestBodyStart = System.nanoTime() }
        logEvent("requestBodyStart", call)
    }

    override fun requestBodyEnd(call: Call, byteCount: Long) {
        updateTiming(call) { it.requestBodyEnd = System.nanoTime() }
        logDuration("请求体发送", call) { it.requestBodyEnd - it.requestBodyStart }
        logEvent("requestBodyEnd - 字节数: $byteCount", call)
    }

    override fun responseHeadersStart(call: Call) {
        updateTiming(call) { it.responseHeadersStart = System.nanoTime() }
        logEvent("responseHeadersStart", call)
    }

    override fun responseHeadersEnd(call: Call, response: Response) {
        updateTiming(call) { it.responseHeadersEnd = System.nanoTime() }
        logDuration("响应头接收", call) { it.responseHeadersEnd - it.responseHeadersStart }
        logEvent("responseHeadersEnd - 状态码: ${response.code}", call)
    }

    override fun responseBodyStart(call: Call) {
        updateTiming(call) { it.responseBodyStart = System.nanoTime() }
        logEvent("responseBodyStart", call)
    }

    override fun responseBodyEnd(call: Call, byteCount: Long) {
        updateTiming(call) { it.responseBodyEnd = System.nanoTime() }
        logDuration("响应体接收", call) { it.responseBodyEnd - it.responseBodyStart }
        logEvent("responseBodyEnd - 字节数: $byteCount", call)
    }

    override fun connectionReleased(call: Call, connection: Connection) {
        updateTiming(call) { it.connectionReleased = System.nanoTime() }
        logEvent("connectionReleased", call)
    }

    override fun callEnd(call: Call) {
        val timing = callTimings.remove(call.toString()) ?: return
        val totalTime = System.nanoTime() - timing.callStart

        // 输出完整的时间分析
        printCompleteTimingAnalysis(call, timing, totalTime)
    }

    private fun updateTiming(call: Call, update: (CallTiming) -> Unit) {
        callTimings[call.toString()]?.let(update)
    }

    private fun logEvent(event: String, call: Call) {
        Timber.tag(TAG).d("[${call.request().url}] $event")
    }

    private fun logDuration(phase: String, call: Call, durationProvider: (CallTiming) -> Long) {
        callTimings[call.toString()]?.let { timing ->
            val duration = durationProvider(timing) / 1_000_000 // 转换为毫秒
            Timber.tag(TAG).d("[${call.request().url}] $phase 耗时: ${duration}ms")
        }
    }

    private fun printCompleteTimingAnalysis(call: Call, timing: CallTiming, totalTimeNanos: Long) {
        val totalTimeMs = totalTimeNanos / 1_000_000

        val analysis = """
        ====== HTTP请求耗时分析 ======
        URL: ${call.request().url}
        总耗时: ${totalTimeMs}ms
        
        详细分解:
        - DNS解析: ${(timing.dnsEnd - timing.dnsStart) / 1_000_000}ms
        - TCP连接: ${(timing.connectEnd - timing.connectStart) / 1_000_000}ms
        - TLS握手: ${(timing.secureConnectEnd - timing.secureConnectStart) / 1_000_000}ms
        - 请求头发送: ${(timing.requestHeadersEnd - timing.requestHeadersStart) / 1_000_000}ms
        - 请求体发送: ${(timing.requestBodyEnd - timing.requestBodyStart) / 1_000_000}ms
        - 响应头接收: ${(timing.responseHeadersEnd - timing.responseHeadersStart) / 1_000_000}ms
        - 响应体接收: ${(timing.responseBodyEnd - timing.responseBodyStart) / 1_000_000}ms
        
        网络时间: ${(timing.responseBodyEnd - timing.callStart) / 1_000_000}ms
        处理时间: ${(totalTimeNanos - (timing.responseBodyEnd - timing.callStart)) / 1_000_000}ms
        =============================
        """.trimIndent()

        Timber.tag(TAG).d(analysis)
    }

}