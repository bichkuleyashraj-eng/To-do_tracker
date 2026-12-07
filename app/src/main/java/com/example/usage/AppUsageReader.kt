package com.example.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import java.util.Calendar

data class InstalledAppInfo(
    val packageName: String,
    val appLabel: String
)

data class DeviceAppUsage(
    val packageName: String,
    val appLabel: String,
    val usageMinutes: Int
)

data class DeviceUsageSnapshot(
    val hasPermission: Boolean,
    val apps: List<DeviceAppUsage>,
    val installedApps: List<InstalledAppInfo>,
    val totalMinutes: Int
)

object AppUsageReader {

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun readTodayUsage(context: Context): DeviceUsageSnapshot {
        val installedMap = loadLauncherApps(context)
        val installedList = installedMap.entries
            .map { InstalledAppInfo(packageName = it.key, appLabel = it.value) }
            .sortedBy { it.appLabel.lowercase() }

        if (!hasUsageStatsPermission(context)) {
            return DeviceUsageSnapshot(
                hasPermission = false,
                apps = emptyList(),
                installedApps = installedList,
                totalMinutes = 0
            )
        }

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return DeviceUsageSnapshot(
                    hasPermission = true,
                    apps = emptyList(),
                    installedApps = installedList,
                    totalMinutes = 0
                )

        val now = System.currentTimeMillis()
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val foregroundMillisByPkg = mutableMapOf<String, Long>()
        val activeStartByPkg = mutableMapOf<String, Long>()

        try {
            val events = usageStatsManager.queryEvents(startOfDay, now)
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (pkg == context.packageName) continue

                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        activeStartByPkg[pkg] = event.timeStamp
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> {
                        val startedAt = activeStartByPkg.remove(pkg)
                        if (startedAt != null && event.timeStamp > startedAt) {
                            foregroundMillisByPkg[pkg] =
                                (foregroundMillisByPkg[pkg] ?: 0L) + (event.timeStamp - startedAt)
                        }
                    }
                }
            }
            // Close any app still currently open in foreground
            activeStartByPkg.forEach { (pkg, startedAt) ->
                if (now > startedAt) {
                    foregroundMillisByPkg[pkg] =
                        (foregroundMillisByPkg[pkg] ?: 0L) + (now - startedAt)
                }
            }
        } catch (_: SecurityException) {
            return DeviceUsageSnapshot(
                hasPermission = false,
                apps = emptyList(),
                installedApps = installedList,
                totalMinutes = 0
            )
        }

        // Fallback to aggregate queryUsageStats if event stream is empty
        if (foregroundMillisByPkg.isEmpty()) {
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startOfDay,
                now
            ).orEmpty()
            stats.forEach { stat ->
                val pkg = stat.packageName ?: return@forEach
                if (pkg == context.packageName) return@forEach
                if (stat.totalTimeInForeground > 0L && stat.lastTimeUsed >= startOfDay) {
                    foregroundMillisByPkg[pkg] =
                        (foregroundMillisByPkg[pkg] ?: 0L) + stat.totalTimeInForeground
                }
            }
        }

        val pm = context.packageManager
        val usageApps = foregroundMillisByPkg.entries
            .mapNotNull { (pkg, millis) ->
                val minutes = (millis / 60_000L).toInt()
                if (minutes <= 0 && millis < 30_000L) return@mapNotNull null
                val effectiveMinutes = minutes.coerceAtLeast(1)
                val label = installedMap[pkg] ?: resolveAppLabel(pm, pkg)
                // Focus on launcher / user apps when launcher list is populated
                if (installedMap.isNotEmpty() && pkg !in installedMap && pkg.startsWith("com.android.systemui")) {
                    return@mapNotNull null
                }
                DeviceAppUsage(
                    packageName = pkg,
                    appLabel = label,
                    usageMinutes = effectiveMinutes
                )
            }
            .sortedByDescending { it.usageMinutes }

        return DeviceUsageSnapshot(
            hasPermission = true,
            apps = usageApps,
            installedApps = installedList,
            totalMinutes = usageApps.sumOf { it.usageMinutes }
        )
    }

    private fun loadLauncherApps(context: Context): Map<String, String> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities = pm.queryIntentActivities(launcherIntent, 0)
        val result = mutableMapOf<String, String>()
        for (info in activities) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName) continue
            val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
            if (label.isNotEmpty()) {
                result[pkg] = label
            }
        }
        return result
    }

    private fun resolveAppLabel(pm: android.content.pm.PackageManager, packageName: String): String {
        return try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    fun getCurrentForegroundPackage(context: Context): Pair<String, String>? {
        if (!hasUsageStatsPermission(context)) return null
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return null

        val now = System.currentTimeMillis()
        val windowStart = now - 3 * 60_000L
        var latestPkg: String? = null
        var latestTimestamp = 0L

        try {
            val events = usageStatsManager.queryEvents(windowStart, now)
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED &&
                    event.timeStamp >= latestTimestamp
                ) {
                    latestTimestamp = event.timeStamp
                    latestPkg = pkg
                }
            }
        } catch (_: SecurityException) {
            return null
        }

        val foregroundPkg = latestPkg ?: return null
        if (foregroundPkg == context.packageName) return null
        if (foregroundPkg.startsWith("com.android.systemui")) return null
        val launcherPkg = resolveDefaultLauncherPackage(context)
        if (launcherPkg != null && foregroundPkg == launcherPkg) return null

        val label = resolveAppLabel(context.packageManager, foregroundPkg)
        return foregroundPkg to label
    }

    private fun resolveDefaultLauncherPackage(context: Context): String? {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        return try {
            context.packageManager.resolveActivity(homeIntent, 0)?.activityInfo?.packageName
        } catch (_: Exception) {
            null
        }
    }

    fun formatDuration(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h 0m"
            else -> "${mins}m"
        }
    }
}
