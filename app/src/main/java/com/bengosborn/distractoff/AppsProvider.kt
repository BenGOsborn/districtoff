package com.bengosborn.distractoff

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
}

class InstalledAppsProvider(
    private val context: Context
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
}
