package com.ling.solow.framework.highconcurrency.bean.precisedelay

import java.util.concurrent.atomic.AtomicBoolean

/**
 * id: 唯一标识
 * spanNanos：持续时间（纳秒）
 */
abstract class DataLifecycle(val id: Int, val spanNanos: Long) {
    abstract fun onTimeStart()
    abstract fun onTimeEnd()

    // 触发时刻（纳秒）
    var startTime: Long = 0

    // 预计弹起时间（纳秒）
    var expectedEndTime: Long = 0

    private var starting: AtomicBoolean = AtomicBoolean(false)

    val isEnd: Boolean
        get() = System.nanoTime() - expectedEndTime > 0

    @Synchronized
    fun isStarting():Boolean {
        val ret = starting.get()
        starting.set(true)
        return ret
    }
}
