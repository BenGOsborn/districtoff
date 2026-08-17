package com.bengosborn.distractoff.lib

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build

@JvmInline
value class PackageName(val value: String)

data class App(
    val name: String,
    val packageName: PackageName,
    val icon: Drawable
)

interface AppsProvider {
    fun getLaunchableApps(): List<App>

    fun getAppFromPackageName(packageName: PackageName): App?

    fun getCurrentApp(): App

    fun getForegroundPackageName(): PackageName?
}

class AndroidAppsProvider(
    private val context: Context,
    private val clock: Clock
) : AppsProvider {
    private val packageManager = context.packageManager

    override fun getLaunchableApps(): List<App> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        return queryLauncherActivities(launcherIntent)
            .asSequence()
            .map { resolveInfo ->
                App(
                    name = resolveInfo.loadLabel(packageManager).toString(),
                    packageName = PackageName(resolveInfo.activityInfo.packageName),
                    icon = resolveInfo.loadIcon(packageManager)
                )
            }
            .distinctBy { it.packageName }
            .toList()
    }

    override fun getAppFromPackageName(packageName: PackageName): App? {
        return getLaunchableApps().firstOrNull { it.packageName == packageName }
    }

    override fun getCurrentApp(): App {
        val applicationInfo = context.applicationInfo

        return App(
            name = applicationInfo.loadLabel(packageManager).toString(),
            packageName = PackageName(context.packageName),
            icon = applicationInfo.loadIcon(packageManager)
        )
    }

    override fun getForegroundPackageName(): PackageName? {
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = clock.nowMillis()
        val startTime = endTime - FOREGROUND_LOOKBACK_MILLISECONDS
        val events = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()
        var foregroundPackageName: PackageName? = null

        while (events.hasNextEvent()) {
            events.getNextEvent(event)

            if (event.isForegroundEvent()) {
                foregroundPackageName = PackageName(event.packageName)
            }
        }

        return foregroundPackageName
    }

    private fun queryLauncherActivities(intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
    }

    @Suppress("DEPRECATION")
    private fun UsageEvents.Event.isForegroundEvent(): Boolean {
        return eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            eventType == UsageEvents.Event.ACTIVITY_RESUMED
    }

    private companion object {
        const val FOREGROUND_LOOKBACK_MILLISECONDS = 10_000L
    }
}
