package com.nightowleyes.owlnetguard.utils

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import android.widget.Toast
import androidx.core.net.toUri
import com.nightowleyes.owlnetguard.data.PreferencesManager

object ForegroundAppDetector {

    @Volatile
    private var lastKnownForegroundPackage: String? = null

    @Volatile
    private var lastPolledEventTime: Long = 0L

    @Volatile
    private var cachedHomeLauncherPkg: String? = null

    @Volatile
    private var cachedHomeLauncherAt: Long = 0L

    fun hasUsageStatsPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return false
            val mode = appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun openUsageAccessSettings(context: Context) {
        try {
            val intent = Intent(
                Settings.ACTION_USAGE_ACCESS_SETTINGS,
                "package:${context.packageName}".toUri()
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    "Không thể mở cài đặt Quyền truy cập dữ liệu sử dụng",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    internal fun computeIncrementalQueryStart(lastPolledTime: Long, now: Long): Long {
        if (lastPolledTime <= 0L || lastPolledTime > now) {
            return now - 180_000L
        }
        return (lastPolledTime - 1_500L).coerceAtLeast(now - 180_000L)
    }

    fun getForegroundPackage(context: Context): String? {
        if (!hasUsageStatsPermission(context)) {
            return null
        }
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return lastKnownForegroundPackage?.takeIf { !isTransientOverlayOrSystemOrExcluded(context, it) }
            val now = System.currentTimeMillis()
            val prevPolled = lastPolledEventTime
            if (lastKnownForegroundPackage != null && prevPolled in 1L..now) {
                val startTime = computeIncrementalQueryStart(prevPolled, now)
                val latestPkg = findLatestResumedPackage(context, usm, startTime, now)
                lastPolledEventTime = now
                if (latestPkg != null) {
                    lastKnownForegroundPackage = latestPkg
                }
                return lastKnownForegroundPackage?.takeIf { !isTransientOverlayOrSystemOrExcluded(context, it) }
            }

            val latestPkg = findLatestResumedPackage(context, usm, now - 180_000L, now)
                ?: findLatestResumedPackage(context, usm, now - 900_000L, now)
            lastPolledEventTime = now

            if (latestPkg != null) {
                lastKnownForegroundPackage = latestPkg
                return latestPkg
            }

            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 86_400_000L, now)
            val mostRecent = stats
                ?.filter {
                    !it.packageName.isNullOrBlank() &&
                        !isTransientOverlayOrSystemOrExcluded(context, it.packageName) &&
                        it.lastTimeUsed > 0L
                }
                ?.maxByOrNull { it.lastTimeUsed }

            if (mostRecent != null) {
                lastKnownForegroundPackage = mostRecent.packageName
            }
            lastKnownForegroundPackage?.takeIf { !isTransientOverlayOrSystemOrExcluded(context, it) }
        } catch (_: Exception) {
            lastKnownForegroundPackage?.takeIf { !isTransientOverlayOrSystemOrExcluded(context, it) }
        }
    }

    private fun findLatestResumedPackage(
        context: Context,
        usm: UsageStatsManager,
        fromTime: Long,
        toTime: Long
    ): String? {
        val events = usm.queryEvents(fromTime, toTime)
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTime = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                val pkg = event.packageName
                val cls = event.className ?: ""
                val isSettingsPanel = pkg?.contains("settings", ignoreCase = true) == true &&
                    cls.contains("panel", ignoreCase = true)
                if (!pkg.isNullOrBlank() &&
                    !isTransientOverlayOrSystemOrExcluded(context, pkg) &&
                    !isSettingsPanel &&
                    event.timeStamp >= latestTime
                ) {
                    latestTime = event.timeStamp
                    latestPkg = pkg
                }
            }
        }
        return latestPkg
    }

    fun isHomeLauncher(context: Context, packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return true
        if (packageName.contains("launcher", ignoreCase = true) || packageName.contains("quickstep", ignoreCase = true)) return true
        val now = System.currentTimeMillis()
        var homePkg = cachedHomeLauncherPkg
        if (homePkg == null || now - cachedHomeLauncherAt > 60_000L) {
            homePkg = try {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                context.packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName
            } catch (_: Exception) {
                null
            }
            if (homePkg != null) {
                cachedHomeLauncherPkg = homePkg
                cachedHomeLauncherAt = now
            }
        }
        return homePkg == packageName
    }

    /**
     * Determines whether a package belongs to Android system, settings, launcher, or OwlNetGuard itself.
     */
    fun isSystemOrSettingsOrLauncher(context: Context, packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return true
        if (packageName == "com.android.systemui" || packageName == context.packageName) return true
        if (packageName.contains("settings", ignoreCase = true)) return true
        return isHomeLauncher(context, packageName)
    }

    /**
     * Comprehensive check for transient system overlays, Wi-Fi / settings panels, keyboards,
     * permission dialogs, or user-configured excluded overlay apps (e.g. Messenger chat heads, Zalo).
     */
    fun isTransientOverlayOrSystemOrExcluded(context: Context, packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return true
        if (packageName == "com.android.systemui") return true
        if (packageName.contains("settings", ignoreCase = true)) return true
        if (packageName.contains("permissioncontroller", ignoreCase = true)) return true
        if (packageName.contains("inputmethod", ignoreCase = true) ||
            packageName.contains("keyboard", ignoreCase = true) ||
            packageName.contains("honeyboard", ignoreCase = true) ||
            packageName.contains("labankey", ignoreCase = true)
        ) return true

        // User-configured Excluded Overlay Apps (Cách B)
        try {
            val excludedSet = PreferencesManager.getExcludedOverlayPackages(context)
            if (excludedSet.contains(packageName)) return true
        } catch (_: Exception) {}

        return false
    }
}
