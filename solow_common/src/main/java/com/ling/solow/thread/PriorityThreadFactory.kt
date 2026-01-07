package com.ling.solow.thread

import java.util.concurrent.ThreadFactory

class PriorityThreadFactory(
    private val priority: Int,
    private val t_name: String,
) : ThreadFactory {
    override fun newThread(r: Runnable): Thread {
        return Thread {
            // 设置线程优先级
            android.os.Process.setThreadPriority(priority)
            r.run()
        }.apply { name = t_name }
    }
}