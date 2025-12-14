package com.ling.solow.baselib.runtime;

import android.app.AppOpsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;

import java.util.List;

public class RunningInfo {
    public static String getTopPackageName(Context context) {
        if (!hasUsageStatsPermission(context)) {
            return null;
        }

        UsageStatsManager usageStatsManager = (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
        long currentTime = System.currentTimeMillis();

        // 获取最近5秒内的使用统计
        List<UsageStats> stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_BEST,
                currentTime - 5000,
                currentTime
        );

        if (stats != null) {
            UsageStats recentStats = null;
            for (UsageStats usageStats : stats) {
                if (recentStats == null ||
                        usageStats.getLastTimeUsed() > recentStats.getLastTimeUsed()) {
                    recentStats = usageStats;
                }
            }

            if (recentStats != null) {
                return recentStats.getPackageName();
            }
        }

        return null;
    }

    // 检查是否有使用情况访问权限
    private static boolean hasUsageStatsPermission(Context context) {
        AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }
}
