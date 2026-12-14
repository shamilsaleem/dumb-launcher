package com.dumpphone.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import android.provider.Settings

class AppRepository(private val context: Context) {

    fun loadLaunchableApps(): List<AppEntry> {
        val viaLauncherApps = loadWithLauncherApps()
        if (viaLauncherApps.isNotEmpty()) return viaLauncherApps
        return loadWithPackageManager()
    }

    private fun loadWithLauncherApps(): List<AppEntry> {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        val userManager = context.getSystemService(UserManager::class.java) ?: return emptyList()
        val profiles = runCatching { launcherApps.getProfiles() }.getOrNull().orEmpty()
        if (profiles.isEmpty()) return emptyList()

        val current = Process.myUserHandle()
        val byKey = LinkedHashMap<String, AppEntry>()
        for (user in profiles) {
            val activities = runCatching { launcherApps.getActivityList(null, user) }
                .getOrDefault(emptyList())
            val serial = runCatching { userManager.getSerialNumberForUser(user) }.getOrNull()
            for (info in activities) {
                val packageName = info.applicationInfo.packageName
                if (packageName == context.packageName) continue
                val label = runCatching { info.label?.toString()?.trim() }
                    .getOrNull()
                    .orEmpty()
                    .ifEmpty { packageName }
                val entry = AppEntry(
                    packageName = packageName,
                    activityName = info.componentName.className,
                    label = label,
                    userSerial = serial,
                    isWorkProfile = user != current
                )
                val existing = byKey[entry.key]
                if (existing == null || entry.activityName.orEmpty() < existing.activityName.orEmpty()) {
                    byKey[entry.key] = entry
                }
            }
        }
        return byKey.values.toList()
    }

    private fun loadWithPackageManager(): List<AppEntry> {
        val manager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching { manager.queryIntentActivities(intent, 0) }
            .getOrDefault(emptyList())

        val byPackage = LinkedHashMap<String, AppEntry>()
        for (info in resolved) {
            val activity = info.activityInfo ?: continue
            val application = activity.applicationInfo ?: continue
            val packageName = application.packageName
            if (packageName == context.packageName) continue

            val label = runCatching { info.loadLabel(manager).toString().trim() }
                .getOrNull()
                .orEmpty()
                .ifEmpty { packageName }

            val candidate = AppEntry(packageName, activity.name, label)
            val existing = byPackage[packageName]
            if (existing == null || candidate.label < existing.label) {
                byPackage[packageName] = candidate
            }
        }
        return byPackage.values.toList()
    }

    fun alwaysUnlockedPackages(): Set<String> {
        val manager = context.packageManager
        val result = mutableSetOf<String>()

        fun collect(intent: Intent) {
            runCatching { manager.queryIntentActivities(intent, 0) }
                .getOrDefault(emptyList())
                .forEach { info ->
                    info.activityInfo?.packageName?.let(result::add)
                }
        }

        collect(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
        collect(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
        collect(Intent("android.emergency.ACTION_EMERGENCY_DIAL"))
        return result
    }

    fun defaultEssentialEntries(apps: List<AppEntry>): List<AppEntry> {
        val manager = context.packageManager
        fun resolve(intent: Intent): String? = runCatching {
            manager.queryIntentActivities(intent, 0)
                .firstOrNull()
                ?.activityInfo
                ?.packageName
        }.getOrNull()

        val phone = resolve(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
            ?: resolve(Intent(Intent.ACTION_DIAL))
        val messages = resolve(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)
        )
        val gallery = resolve(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_GALLERY)
        ) ?: resolve(Intent(Intent.ACTION_VIEW).setType("image/*"))
        val camera = resolve(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

        return listOf(phone, messages, gallery, camera)
            .filterNotNull()
            .distinct()
            .mapNotNull { packageName ->
                apps.firstOrNull { it.packageName == packageName && !it.isWorkProfile }
                    ?: apps.firstOrNull { it.packageName == packageName }
            }
    }

    fun launch(entry: AppEntry): Boolean {
        if (entry.isSettings) return true
        if (entry.userSerial != null) {
            val launcherApps = context.getSystemService(LauncherApps::class.java)
            val user = userForSerial(entry.userSerial)
            if (launcherApps != null && user != null && entry.activityName != null) {
                val component = ComponentName(entry.packageName, entry.activityName)
                val launched = runCatching {
                    launcherApps.startMainActivity(component, user, null, null)
                    true
                }.getOrDefault(false)
                if (launched) return true
            }
        }
        val intent = context.packageManager.getLaunchIntentForPackage(entry.packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openUrl(url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(entry: AppEntry) {
        if (entry.isSettings) return
        if (entry.userSerial != null && entry.activityName != null) {
            val launcherApps = context.getSystemService(LauncherApps::class.java)
            val user = userForSerial(entry.userSerial)
            if (launcherApps != null && user != null) {
                val component = ComponentName(entry.packageName, entry.activityName)
                val opened = runCatching {
                    launcherApps.startAppDetailsActivity(component, user, null, null)
                    true
                }.getOrDefault(false)
                if (opened) return
            }
        }
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${entry.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun requestUsageAccess() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun currentUserSerial(): Long? {
        val manager = context.getSystemService(UserManager::class.java) ?: return null
        return runCatching {
            manager.getSerialNumberForUser(Process.myUserHandle())
        }.getOrNull()
    }

    fun userForSerial(serial: Long): UserHandle? {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return null
        val manager = context.getSystemService(UserManager::class.java) ?: return null
        return runCatching {
            launcherApps.getProfiles().firstOrNull {
                manager.getSerialNumberForUser(it) == serial
            }
        }.getOrNull()
    }
}
