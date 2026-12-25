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
        private const val KEY_CONSUMABLE_RATES = "consumable_rates"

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
        val DEFAULT_CONSUMABLE_RATES = listOf(
            ConsumableRateItem("Welding Rods", "pkt", 65_000L),
            ConsumableRateItem("Cutting Disk", "pcs", 3_500L),
            ConsumableRateItem("Grinding Disk", "pcs", 6_000L),
            ConsumableRateItem("Gas Cylinder", "cyl", 90_000L),
            ConsumableRateItem("Safety Gloves", "pair", 12_000L)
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

    fun getConsumableRates(): List<ConsumableRateItem> {
        val raw = prefs.getString(KEY_CONSUMABLE_RATES, null) ?: return DEFAULT_CONSUMABLE_RATES
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val name = obj.optString("name").trim()
                if (name.isEmpty()) return@mapNotNull null
                val unit = obj.optString("unit").trim().ifEmpty { "pcs" }
                val rate = obj.optLong("ratePaise", 0L).coerceAtLeast(0L)
                ConsumableRateItem(name, unit, rate)
            }
            if (list.isEmpty()) DEFAULT_CONSUMABLE_RATES else list
        }.getOrDefault(DEFAULT_CONSUMABLE_RATES)
    }

    fun upsertConsumableRate(item: ConsumableRateItem): List<ConsumableRateItem> =
        synchronized(listLock) {
            val name = item.name.trim()
            if (name.isEmpty()) return@synchronized getConsumableRates()
            val clean = ConsumableRateItem(
                name = name,
                unit = item.unit.trim().ifEmpty { "pcs" },
                defaultRatePaise = item.defaultRatePaise.coerceAtLeast(0L)
            )
            val current = getConsumableRates().toMutableList()
            val idx = current.indexOfFirst { it.name.equals(name, ignoreCase = true) }
            if (idx >= 0) current[idx] = clean else current.add(clean)
            saveConsumableRates(current)
            current
        }

    fun removeConsumableRate(name: String): List<ConsumableRateItem> =
        synchronized(listLock) {
            val target = name.trim()
            val updated = getConsumableRates().filterNot { it.name.equals(target, ignoreCase = true) }
            val finalList = if (updated.isEmpty()) DEFAULT_CONSUMABLE_RATES else updated
            saveConsumableRates(finalList)
            finalList
        }

    private fun saveConsumableRates(items: List<ConsumableRateItem>) {
        val arr = JSONArray()
        for (it in items) {
            val obj = org.json.JSONObject()
            obj.put("name", it.name)
            obj.put("unit", it.unit)
            obj.put("ratePaise", it.defaultRatePaise)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CONSUMABLE_RATES, arr.toString()).apply()
    }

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

data class ConsumableRateItem(
    val name: String,
    val unit: String,
    val defaultRatePaise: Long
)
