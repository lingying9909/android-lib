package com.ling.solow.framework.highconcurrency.bean.precisedelay

import java.util.concurrent.Future
import java.util.concurrent.locks.ReentrantLock

class DataSlot {
    val lock: ReentrantLock = ReentrantLock()

    @Volatile
    var data: DataLifecycle? = null
    var pendingTask: Future<*>? = null
}
