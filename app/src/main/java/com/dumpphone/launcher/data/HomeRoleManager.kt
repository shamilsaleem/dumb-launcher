package com.dumpphone.launcher.data

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

object HomeRoleManager {
    private const val PROMPT_PREFS = "home_role_prompt"
    private const val PROMPT_SHOWN = "shown"

    fun isDefaultHome(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 29) {
            val manager = context.getSystemService(RoleManager::class.java)
            if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return runCatching { manager.isRoleHeld(RoleManager.ROLE_HOME) }
                    .getOrDefault(false)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun shouldPrompt(context: Context): Boolean {
        if (isDefaultHome(context)) return false
        val prefs = context.applicationContext
            .getSharedPreferences(PROMPT_PREFS, Context.MODE_PRIVATE)
        return !prefs.getBoolean(PROMPT_SHOWN, false)
    }

    fun markPrompted(context: Context) {
        context.applicationContext
            .getSharedPreferences(PROMPT_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(PROMPT_SHOWN, true)
            .apply()
    }

    fun requestDefaultHome(context: Context) {
        openHomeSettings(context)
    }

    fun openHomeSettings(context: Context) {
        val candidates = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            if (runCatching {
                    context.startActivity(
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }.isSuccess
            ) {
                return
            }
        }
    }
}
