package com.focusguard.app.util

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import com.focusguard.app.data.AppUsageItem
import com.focusguard.app.data.InstalledAppInfo
import java.util.Calendar

object UsageTracker {

    fun getTodayUsage(context: Context): List<AppUsageItem> {
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val pm = context.packageManager

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = calendar.timeInMillis
        val now = System.currentTimeMillis()

        val stats = usageStatsManager.queryAndAggregateUsageStats(startOfDay, now)

        return stats.values
            .filter { it.totalTimeInForeground >= 60_000L }
            .mapNotNull { stat ->
                runCatching {
                    val appInfo = pm.getApplicationInfo(stat.packageName, 0)
                    val label = pm.getApplicationLabel(appInfo).toString()
                    AppUsageItem(
                        packageName = stat.packageName,
                        appName = label,
                        totalTimeMillis = stat.totalTimeInForeground
                    )
                }.getOrNull()
            }
            .sortedByDescending { it.totalTimeMillis }
    }

    fun getLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return pm.queryIntentActivities(intent, 0)
            .mapNotNull { resolveInfo ->
                val pkg = resolveInfo.activityInfo.packageName
                if (pkg == context.packageName) return@mapNotNull null
                val name = resolveInfo.loadLabel(pm).toString()
                InstalledAppInfo(packageName = pkg, appName = name)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }

    fun formatDuration(millis: Long): String {
        val totalMinutes = millis / 60_000L
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }
}
