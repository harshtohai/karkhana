package com.karkhana.app.data.prefs

import android.content.Context
import com.karkhana.app.ui.strings.AppLang
import org.json.JSONArray

enum class AppThemeMode(val code: String) {
    LIGHT("light"),
    DARK("dark"),
    SUNLIGHT("sunlight"),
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
        private const val KEY_SITE_ORDER = "site_order_ids"
        private const val KEY_PINNED_SITES = "pinned_site_ids"
        private const val KEY_PINNED_PHOTOS = "pinned_photo_ids"
        private const val KEY_TEMP_WORKERS = "temp_worker_ids"
        private const val KEY_RECYCLE_BIN = "recycle_bin_v1"
        private const val RECYCLE_TTL_MS = 30L * 24L * 60L * 60L * 1000L
        private const val RECYCLE_MAX_ITEMS = 100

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
        "sunlight" -> AppThemeMode.SUNLIGHT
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

    // --- Site Order & Pinning (zero migration) ---
    fun getSiteOrderIds(): List<Long> = readLongList(KEY_SITE_ORDER)
    fun setSiteOrderIds(ids: List<Long>) = writeLongList(KEY_SITE_ORDER, ids)

    fun getPinnedSiteIds(): Set<Long> = readLongList(KEY_PINNED_SITES).toSet()
    fun togglePinnedSite(siteId: Long): Set<Long> = synchronized(listLock) {
        val next = readLongList(KEY_PINNED_SITES).toMutableSet()
        if (!next.add(siteId)) next.remove(siteId)
        writeLongList(KEY_PINNED_SITES, next.toList())
        next
    }

    fun removePinnedSite(siteId: Long): Set<Long> = synchronized(listLock) {
        val next = readLongList(KEY_PINNED_SITES).toMutableSet()
        if (next.remove(siteId)) {
            writeLongList(KEY_PINNED_SITES, next.toList())
        }
        next
    }

    fun removeSiteOrderId(siteId: Long): List<Long> = synchronized(listLock) {
        val current = readLongList(KEY_SITE_ORDER)
        val next = current.filterNot { it == siteId }
        if (next.size != current.size) {
            writeLongList(KEY_SITE_ORDER, next)
        }
        next
    }

    // --- Pinned Drawing / Reference Photos (zero migration) ---
    fun getPinnedPhotoIds(): Set<Long> = readLongList(KEY_PINNED_PHOTOS).toSet()
    fun togglePinnedPhoto(photoId: Long): Set<Long> = synchronized(listLock) {
        val next = readLongList(KEY_PINNED_PHOTOS).toMutableSet()
        if (!next.add(photoId)) next.remove(photoId)
        writeLongList(KEY_PINNED_PHOTOS, next.toList())
        next
    }

    fun removePinnedPhoto(photoId: Long): Set<Long> = synchronized(listLock) {
        val next = readLongList(KEY_PINNED_PHOTOS).toMutableSet()
        if (next.remove(photoId)) {
            writeLongList(KEY_PINNED_PHOTOS, next.toList())
        }
        next
    }

    // --- Quick Daily / Badli Temp Workers (zero migration) ---
    fun getTempWorkerIds(): Set<Long> = readLongList(KEY_TEMP_WORKERS).toSet()
    fun setTempWorker(workerId: Long, isTemp: Boolean): Set<Long> = synchronized(listLock) {
        val next = readLongList(KEY_TEMP_WORKERS).toMutableSet()
        if (isTemp) next.add(workerId) else next.remove(workerId)
        writeLongList(KEY_TEMP_WORKERS, next.toList())
        next
    }

    // --- 30-Day Recycle Bin (zero migration) ---
    fun extractRecyclePhotoPath(item: RecycleBinItem): String? = runCatching {
        val obj = org.json.JSONObject(item.payloadJson)
        val key = if (item.kind == "SITE_PHOTO") "photoPath" else "receiptPhotoPath"
        obj.optString(key).trim().takeIf { it.isNotEmpty() }
    }.getOrNull()

    fun getRecycleBin(nowMs: Long = System.currentTimeMillis()): List<RecycleBinItem> =
        getRecycleBinWithEvicted(nowMs).first

    fun getRecycleBinWithEvicted(nowMs: Long = System.currentTimeMillis()): Pair<List<RecycleBinItem>, List<String>> =
        synchronized(listLock) {
            val raw = prefs.getString(KEY_RECYCLE_BIN, null) ?: return@synchronized emptyList<RecycleBinItem>() to emptyList()
            val parsed = runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { idx ->
                    val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val id = obj.optString("id").trim()
                    val kind = obj.optString("kind").trim()
                    val payload = obj.optString("payload")
                    val deletedAt = obj.optLong("deletedAtMs", 0L)
                    if (id.isEmpty() || kind.isEmpty() || deletedAt <= 0L) return@mapNotNull null
                    RecycleBinItem(
                        id = id,
                        kind = kind,
                        title = obj.optString("title"),
                        subtitle = obj.optString("subtitle"),
                        payloadJson = payload,
                        deletedAtMs = deletedAt
                    )
                }
            }.getOrDefault(emptyList())
            val fresh = parsed.filter { nowMs - it.deletedAtMs <= RECYCLE_TTL_MS }
                .sortedByDescending { it.deletedAtMs }
                .take(RECYCLE_MAX_ITEMS)
            val keptIds = fresh.mapTo(HashSet()) { it.id }
            val evictedPhotos = parsed.filter { it.id !in keptIds }.mapNotNull { extractRecyclePhotoPath(it) }
            if (fresh.size != parsed.size) saveRecycleBin(fresh)
            fresh to evictedPhotos
        }

    fun addRecycleBinItem(item: RecycleBinItem, nowMs: Long = System.currentTimeMillis()): List<RecycleBinItem> =
        addRecycleBinItemWithEvicted(item, nowMs).first

    fun addRecycleBinItemWithEvicted(
        item: RecycleBinItem,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<RecycleBinItem>, List<String>> = synchronized(listLock) {
        val (existing, expiredPhotos) = getRecycleBinWithEvicted(nowMs)
        val current = existing.toMutableList()
        current.removeAll { it.id == item.id }
        current.add(0, item)
        val trimmed = current.take(RECYCLE_MAX_ITEMS)
        val overflowPhotos = if (current.size > RECYCLE_MAX_ITEMS) {
            current.drop(RECYCLE_MAX_ITEMS).mapNotNull { extractRecyclePhotoPath(it) }
        } else emptyList()
        saveRecycleBin(trimmed)
        trimmed to (expiredPhotos + overflowPhotos).distinct()
    }

    fun removeRecycleBinItem(id: String): List<RecycleBinItem> = synchronized(listLock) {
        val updated = getRecycleBin().filterNot { it.id == id }
        saveRecycleBin(updated)
        updated
    }

    fun clearRecycleBin(): List<RecycleBinItem> {
        clearRecycleBinReturningPhotos()
        return emptyList()
    }

    fun clearRecycleBinReturningPhotos(): List<String> = synchronized(listLock) {
        val existingPhotos = getRecycleBinWithEvicted().let { (fresh, evicted) ->
            fresh.mapNotNull { extractRecyclePhotoPath(it) } + evicted
        }.distinct()
        prefs.edit().remove(KEY_RECYCLE_BIN).apply()
        existingPhotos
    }

    private fun saveRecycleBin(items: List<RecycleBinItem>) {
        val arr = JSONArray()
        for (it in items) {
            val obj = org.json.JSONObject()
            obj.put("id", it.id)
            obj.put("kind", it.kind)
            obj.put("title", it.title)
            obj.put("subtitle", it.subtitle)
            obj.put("payload", it.payloadJson)
            obj.put("deletedAtMs", it.deletedAtMs)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_RECYCLE_BIN, arr.toString()).apply()
    }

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

    /** Exports allowlisted preferences as versioned JSON for inclusion in backup ZIPs. */
    fun exportPrefsJson(): String = synchronized(listLock) {
        val root = org.json.JSONObject()
        root.put("version", 1)
        root.put(KEY_LANG, prefs.getString(KEY_LANG, "en") ?: "en")
        root.put(KEY_THEME_MODE, prefs.getString(KEY_THEME_MODE, "light") ?: "light")
        root.put(KEY_LAST_BACKUP, prefs.getLong(KEY_LAST_BACKUP, 0L))
        listOf(
            KEY_ROLE_TAGS,
            KEY_PAID_BY_TAGS,
            KEY_CONSUMABLE_RATES,
            KEY_SITE_ORDER,
            KEY_PINNED_SITES,
            KEY_PINNED_PHOTOS,
            KEY_TEMP_WORKERS,
            KEY_RECYCLE_BIN
        ).forEach { key ->
            prefs.getString(key, null)?.let { root.put(key, it) }
        }
        root.toString()
    }

    /** Restores allowlisted preferences from backup JSON safely; ignores unknown keys. */
    fun importPrefsJson(jsonStr: String): Boolean = synchronized(listLock) {
        runCatching {
            val root = org.json.JSONObject(jsonStr)
            val editor = prefs.edit()
            val lang = root.optString(KEY_LANG, "")
            if (lang == "en" || lang == "hi") editor.putString(KEY_LANG, lang)
            val theme = root.optString(KEY_THEME_MODE, "")
            if (theme in setOf("light", "dark", "sunlight", "system")) {
                editor.putString(KEY_THEME_MODE, theme)
            }
            if (root.has(KEY_LAST_BACKUP)) {
                editor.putLong(KEY_LAST_BACKUP, root.optLong(KEY_LAST_BACKUP, 0L).coerceAtLeast(0L))
            }
            val arrayKeys = listOf(
                KEY_ROLE_TAGS,
                KEY_PAID_BY_TAGS,
                KEY_CONSUMABLE_RATES,
                KEY_SITE_ORDER,
                KEY_PINNED_SITES,
                KEY_PINNED_PHOTOS,
                KEY_TEMP_WORKERS,
                KEY_RECYCLE_BIN
            )
            for (key in arrayKeys) {
                if (root.has(key) && !root.isNull(key)) {
                    val rawArr = root.optString(key, "")
                    // Validate JSON array syntax before persisting
                    JSONArray(rawArr)
                    editor.putString(key, rawArr)
                } else {
                    editor.remove(key)
                }
            }
            editor.commit()
        }.getOrDefault(false)
    }

    /** Clears row-ID-bound prefs & Recycle Bin when restoring a legacy v1 backup without prefs.json. */
    fun clearIdBoundPrefs() = synchronized(listLock) {
        prefs.edit()
            .remove(KEY_SITE_ORDER)
            .remove(KEY_PINNED_SITES)
            .remove(KEY_PINNED_PHOTOS)
            .remove(KEY_TEMP_WORKERS)
            .remove(KEY_RECYCLE_BIN)
            .commit()
    }

    private val listLock = Any()

    private fun readLongList(key: String): List<Long> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val v = arr.optLong(idx, Long.MIN_VALUE)
                if (v == Long.MIN_VALUE) null else v
            }
        }.getOrDefault(emptyList())
    }

    private fun writeLongList(key: String, ids: List<Long>) {
        val arr = JSONArray()
        ids.distinct().forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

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

data class RecycleBinItem(
    val id: String,
    val kind: String, // "PAYMENT" | "SITE_PHOTO"
    val title: String,
    val subtitle: String,
    val payloadJson: String,
    val deletedAtMs: Long = System.currentTimeMillis()
)
