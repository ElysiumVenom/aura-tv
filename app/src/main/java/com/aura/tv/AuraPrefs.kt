package com.aura.tv

import android.content.Context

/** Tiny SharedPreferences wrapper: accent choice, pinned featured app, launch counts. */
class AuraPrefs(context: Context) {
    private val settings = context.getSharedPreferences("aura_settings", Context.MODE_PRIVATE)
    private val usage = context.getSharedPreferences("aura_usage", Context.MODE_PRIVATE)

    var accentIndex: Int
        get() = settings.getInt("accent", 0).coerceIn(0, ACCENTS.size - 1)
        set(value) {
            settings.edit().putInt("accent", value).apply()
        }

    var pinnedPackage: String?
        get() = settings.getString("pinned", null)
        set(value) {
            val editor = settings.edit()
            if (value == null) editor.remove("pinned") else editor.putString("pinned", value)
            editor.apply()
        }

    fun launches(pkg: String): Int = usage.getInt(pkg, 0)

    fun recordLaunch(pkg: String) {
        usage.edit().putInt(pkg, usage.getInt(pkg, 0) + 1).apply()
    }

    fun clearLaunches(pkg: String) {
        usage.edit().remove(pkg).apply()
    }
}
