package com.dumpphone.launcher.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import java.util.Calendar

object UsageRepository {

    fun hasPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = runCatching {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }.getOrNull()
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun excludedPackages(context: Context): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = context.packageManager
            .queryIntentActivities(home, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }
        return (launchers + context.packageName + "com.android.systemui").toSet()
    }

    fun todayUsageMillis(context: Context): Long? =
        computeUsage(context)?.values?.sum()

    private fun computeUsage(context: Context): Map<String, Long>? {
        if (!hasPermission(context)) return null
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return null

        val dayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val now = System.currentTimeMillis()

        val events = runCatching { manager.queryEvents(dayStart, now) }.getOrNull()
            ?: return null

        val excluded = excludedPackages(context)
        val totals = HashMap<String, Long>()
        val seenForeground = HashSet<String>()
        val event = UsageEvents.Event()
        var currentPackage: String? = null
        var currentStart = dayStart

        fun tracked(pkg: String): Boolean = pkg !in excluded

        fun addUsage(pkg: String, start: Long, end: Long) {
            if (end > start && tracked(pkg)) {
                totals[pkg] = (totals[pkg] ?: 0L) + (end - start)
            }
        }

        fun closeCurrent(at: Long) {
            val pkg = currentPackage ?: return
            if (at > currentStart) addUsage(pkg, currentStart, at)
            currentPackage = null
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName?.toString() ?: continue
            val at = event.timeStamp.coerceIn(dayStart, now)

            when (event.eventType) {
                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.KEYGUARD_SHOWN -> {
                    closeCurrent(at)
                }

                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    if (pkg == currentPackage) continue
                    closeCurrent(at)
                    if (tracked(pkg)) {
                        seenForeground.add(pkg)
                        currentPackage = pkg
                        currentStart = at
                    }
                }

                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    if (pkg == currentPackage) {
                        closeCurrent(at)
                    } else if (
                        currentPackage == null &&
                        tracked(pkg) &&
                        pkg !in seenForeground
                    ) {
                        addUsage(pkg, dayStart, at)
                        seenForeground.add(pkg)
                    }
                }
            }
        }

        closeCurrent(now)
        return totals
    }

    fun formatDuration(millis: Long): String {
        val minutes = millis / 60_000L
        val hours = minutes / 60L
        val rest = minutes % 60L
        return if (hours > 0) "${hours}H ${rest}M" else "${rest}M"
    }
}
