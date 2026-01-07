package com.ling.solow.baselib

import android.content.Context

class BaseLibEntry private constructor(ctx: Context) {

    companion object {
        private var mIns: BaseLibEntry? = null

        @JvmStatic
        fun initInstance(ctx: Context): BaseLibEntry {
            if (null == mIns) {
                mIns = BaseLibEntry(ctx)
            }

            return mIns!!
        }
    }
}
