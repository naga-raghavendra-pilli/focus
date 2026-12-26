package com.focus.app

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager

data class InstalledApp(val packageName: String, val label: String)

data class Permissions(
    val usageAccess: Boolean,
    val overlay: Boolean,
    val notifications: Boolean,
    val battery: Boolean,
) {
    val canBlock get() = usageAccess && overlay
}

/** Everything Focus asks the phone about itself. */
object Phone {
    private val shownFirst = listOf(
        "com.instagram.android",
        "com.google.android.youtube",
        "com.facebook.katana",
        "com.snapchat.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.twitter.android",
    )

    fun permissions(context: Context): Permissions {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        val usage = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName,
        ) == AppOpsManager.MODE_ALLOWED
        val notifications = Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        val battery = context.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(context.packageName)
        return Permissions(usage, Settings.canDrawOverlays(context), notifications, battery)
    }

    fun homePackages(context: Context): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        // Settings registers a fallback home screen, but it is not a launcher.
        return context.packageManager.queryIntentActivities(home, 0)
            .map { it.activityInfo.packageName }.toSet() - settingsPackages(context)
    }

    private fun settingsPackages(context: Context): Set<String> = setOfNotNull(
        "com.android.settings",
        context.packageManager.resolveActivity(Intent(Settings.ACTION_SETTINGS), 0)
            ?.activityInfo?.packageName,
    )

    /** Phone, messages, Settings, launcher and Focus are never covered. */
    fun neverBlock(context: Context): Set<String> {
        val calls = context.getSystemService(TelecomManager::class.java)
        return homePackages(context) + settingsPackages(context) + setOfNotNull(
            context.packageName,
            calls?.defaultDialerPackage,
            calls?.systemDialerPackage,
            Telephony.Sms.getDefaultSmsPackage(context),
            "com.android.systemui",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.incallui",
            "com.samsung.android.incallui",
        )
    }

    fun installedApps(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val hidden = neverBlock(context)
        val launchable = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(launchable, 0)
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName !in hidden }
            .map {
                InstalledApp(
                    it.activityInfo.packageName,
                    it.activityInfo.applicationInfo.loadLabel(pm).toString(),
                )
            }
            .sortedWith(
                compareBy(
                    { app: InstalledApp ->
                        shownFirst.indexOf(app.packageName).let { if (it < 0) shownFirst.size else it }
                    },
                    { app: InstalledApp -> app.label.lowercase() },
                ),
            )
    }

    fun label(context: Context, packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }
}
