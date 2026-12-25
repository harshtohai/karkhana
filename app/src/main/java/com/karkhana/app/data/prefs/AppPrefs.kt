package com.karkhana.app.data.prefs

import android.content.Context
import com.karkhana.app.ui.strings.AppLang
import org.json.JSONArray

enum class AppThemeMode(val code: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system")
}

class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("karkhana_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LANG = "lang"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ROLE_TAGS = "role_tags"
        private const val KEY_PAID_BY_TAGS = "paid_by_tags"
        private const val KEY_LAST_BACKUP = "last_backup_ms"

        val DEFAULT_ROLE_TAGS = listOf(
            "Helper", "Karigar", "Welder", "Fitter", "Grinder", "Painter", "Supervisor"
        )
        val DEFAULT_PAID_BY_TAGS = listOf(
            "Self", "Partner", "Site Supervisor"
        )
        val DEFAULT_MACHINE_TYPES = listOf(
            "Welding Machine", "Angle Grinder", "Drill Machine", "Cut-off Saw", "Gas Cutter", "Compressor", "Generator"
        )
        val DEFAULT_CONSUMABLE_PRESETS = listOf(
            "Welding Rods" to "pkt",
            "Cutting Disk" to "pcs",
            "Grinding Disk" to "pcs",
            "Gas Cylinder" to "cyl",
            "Safety Gloves" to "pair"
        )
    }

    fun getLang(): AppLang =
        if (prefs.getString(KEY_LANG, "en") == "hi") AppLang.HI else AppLang.EN

    fun setLang(lang: AppLang) {
        prefs.edit().putString(KEY_LANG, lang.code).apply()
    }

    fun getThemeMode(): AppThemeMode = when (prefs.getString(KEY_THEME_MODE, "light")) {
        "dark" -> AppThemeMode.DARK
        "system" -> AppThemeMode.SYSTEM
        else -> AppThemeMode.LIGHT
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
    }

    fun getRoleTags(): List<String> = readList(KEY_ROLE_TAGS, DEFAULT_ROLE_TAGS)
    fun addRoleTag(tag: String): List<String> = addToList(KEY_ROLE_TAGS, DEFAULT_ROLE_TAGS, tag)
    fun removeRoleTag(tag: String): List<String> = removeFromList(KEY_ROLE_TAGS, DEFAULT_ROLE_TAGS, tag)

    fun getPaidByTags(): List<String> = readList(KEY_PAID_BY_TAGS, DEFAULT_PAID_BY_TAGS)
    fun addPaidByTag(tag: String): List<String> = addToList(KEY_PAID_BY_TAGS, DEFAULT_PAID_BY_TAGS, tag)
    fun removePaidByTag(tag: String): List<String> = removeFromList(KEY_PAID_BY_TAGS, DEFAULT_PAID_BY_TAGS, tag)

    fun getLastBackupMs(): Long = prefs.getLong(KEY_LAST_BACKUP, 0L)
    fun setLastBackupMs(ms: Long) { prefs.edit().putLong(KEY_LAST_BACKUP, ms).apply() }

    private val listLock = Any()

    private fun readList(key: String, defaults: List<String>): List<String> {
        val raw = prefs.getString(key, null) ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length())
                .mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
            if (list.isEmpty()) defaults else list
        }.getOrDefault(defaults)
    }

    private fun addToList(key: String, defaults: List<String>, rawTag: String): List<String> =
        synchronized(listLock) {
            val tag = rawTag.trim()
            if (tag.isEmpty()) return@synchronized readList(key, defaults)
            val current = readList(key, defaults).toMutableList()
            if (current.none { it.equals(tag, ignoreCase = true) }) {
                current.add(tag)
                prefs.edit().putString(key, JSONArray(current).toString()).apply()
            }
            current
        }

    private fun removeFromList(key: String, defaults: List<String>, tag: String): List<String> =
        synchronized(listLock) {
            val target = tag.trim()
            val current = readList(key, defaults).filterNot { it.equals(target, ignoreCase = true) }
            val updated = if (current.isEmpty()) defaults else current
            prefs.edit().putString(key, JSONArray(updated).toString()).apply()
            updated
        }
}
