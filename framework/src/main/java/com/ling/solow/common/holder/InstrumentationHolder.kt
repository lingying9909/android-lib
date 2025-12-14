package com.ling.solow.common.holder

import android.app.Instrumentation

object InstrumentationHolder {
    lateinit var instrumentation: Instrumentation
        private set

    fun init(instrumentation: Instrumentation) {
        this.instrumentation = instrumentation
    }
}