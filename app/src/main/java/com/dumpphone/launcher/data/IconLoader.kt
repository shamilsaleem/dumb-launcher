package com.dumpphone.launcher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object IconLoader {
    private const val CACHE_VERSION = 2
    private val memory = ConcurrentHashMap<String, PixelMask>()
    private val missing = ConcurrentHashMap.newKeySet<String>()

    suspend fun loadMask(context: Context, entry: AppEntry): PixelMask? = withContext(Dispatchers.IO) {
        if (entry.isSettings) return@withContext HandIcons.gear

        val key = cacheKey(context, entry)
        memory[key]?.let { return@withContext it }
        if (missing.contains(key)) return@withContext null

        val file = cacheFile(context, key)
        if (file.exists()) {
            val cached = runCatching {
                PixelMask.fromCacheString(file.readText())
            }.getOrNull()
            if (cached != null) {
                memory[key] = cached
                return@withContext cached
            }
            file.delete()
        }

        val generated = runCatching {
            val drawable = loadDrawable(context, entry) ?: return@runCatching null
            IconPixelizer.pixelize(drawable)
        }.getOrNull()

        if (generated == null) {
            missing.add(key)
        } else {
            memory[key] = generated
            runCatching { file.writeText(generated.toCacheString()) }
        }
        generated
    }

    private fun loadDrawable(context: Context, entry: AppEntry): Drawable? {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        if (entry.userSerial != null && launcherApps != null) {
            val user = userForSerial(context, launcherApps, entry.userSerial)
            if (user != null) {
                val activities = runCatching {
                    launcherApps.getActivityList(entry.packageName, user)
                }.getOrDefault(emptyList())
                val activity = activities.firstOrNull {
                    it.componentName.className == entry.activityName
                } ?: activities.firstOrNull()
                if (activity != null) {
                    val density = context.resources.displayMetrics.densityDpi
                    return runCatching { activity.getIcon(density) }.getOrNull()
                }
            }
            if (entry.isWorkProfile) return null
        }
        val manager = context.packageManager
        val info = manager.getApplicationInfo(entry.packageName, 0)
        return info.loadIcon(manager)
    }

    private fun userForSerial(
        context: Context,
        launcherApps: LauncherApps,
        serial: Long
    ): UserHandle? {
        val manager = context.getSystemService(UserManager::class.java) ?: return null
        val current = Process.myUserHandle()
        if (runCatching { manager.getSerialNumberForUser(current) }.getOrNull() == serial) {
            return current
        }
        return runCatching {
            launcherApps.getProfiles().firstOrNull {
                manager.getSerialNumberForUser(it) == serial
            }
        }.getOrNull()
    }

    private fun cacheKey(context: Context, entry: AppEntry): String {
        val version = runCatching {
            val info = context.packageManager.getPackageInfo(entry.packageName, 0)
            if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        }.getOrDefault(0L)
        return "v${CACHE_VERSION}_${entry.packageName}_${entry.userSerial ?: "me"}_$version"
    }

    private fun cacheFile(context: Context, key: String): File {
        val dir = File(context.cacheDir, "icon_masks")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$key.mask")
    }
}
