package com.karkhana.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.karkhana.app.data.prefs.AppPrefs
import com.karkhana.app.ui.strings.AppLang
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppPrefsTest {

    private lateinit var context: Context
    private lateinit var prefs: AppPrefs

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("karkhana_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        prefs = AppPrefs(context)
    }

    @Test
    fun defaultsAndLanguagePersistence() {
        assertEquals(AppLang.EN, prefs.getLang())
        prefs.setLang(AppLang.HI)
        assertEquals(AppLang.HI, prefs.getLang())
        assertEquals(AppPrefs.DEFAULT_ROLE_TAGS, prefs.getRoleTags())
        assertEquals(AppPrefs.DEFAULT_PAID_BY_TAGS, prefs.getPaidByTags())
        assertEquals(0L, prefs.getLastBackupMs())
        prefs.setLastBackupMs(1_700_000_000_000L)
        assertEquals(1_700_000_000_000L, prefs.getLastBackupMs())
    }

    @Test
    fun addTrimCaseInsensitiveDedupAndBlankRejection() {
        val afterBlank = prefs.addRoleTag("   ")
        assertEquals(AppPrefs.DEFAULT_ROLE_TAGS, afterBlank)

        val afterAdd = prefs.addRoleTag("  Rigger Foreman  ")
        assertTrue(afterAdd.contains("Rigger Foreman"))
        assertEquals(AppPrefs.DEFAULT_ROLE_TAGS.size + 1, afterAdd.size)

        val afterDup = prefs.addRoleTag("rigger foreman")
        assertEquals(afterAdd.size, afterDup.size)
        val afterDupUpper = prefs.addRoleTag("  WELDER  ")
        assertEquals(afterAdd.size, afterDupUpper.size)

        // PaidBy tags behave identically
        val pb = prefs.addPaidByTag("  Munim Ji ")
        assertTrue(pb.contains("Munim Ji"))
        assertEquals(pb.size, prefs.addPaidByTag("munim ji").size)
    }

    @Test
    fun removingLastTagRestoresDefaults() {
        var tags = prefs.getRoleTags()
        for (t in tags.toList()) {
            tags = prefs.removeRoleTag(t)
        }
        assertEquals(AppPrefs.DEFAULT_ROLE_TAGS, tags)
        assertEquals(AppPrefs.DEFAULT_ROLE_TAGS, prefs.getRoleTags())

        var paidBy = prefs.getPaidByTags()
        for (t in paidBy.toList()) {
            paidBy = prefs.removePaidByTag(t)
        }
        assertEquals(AppPrefs.DEFAULT_PAID_BY_TAGS, paidBy)
    }

    @Test
    fun removeRoleTagShouldBeCaseInsensitiveConsistentWithAdd() {
        prefs.addRoleTag("Crane Operator")
        val afterRemove = prefs.removeRoleTag("crane operator")
        assertFalse(
            "addRoleTag deduplicates case-insensitively, so removeRoleTag should match case-insensitively too",
            afterRemove.contains("Crane Operator")
        )
    }

    @Test
    fun corruptedJsonFallsBackToDefaults() {
        context.getSharedPreferences("karkhana_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("role_tags", "{not-a-json-array")
            .putString("paid_by_tags", "[]")
            .commit()
        assertEquals(AppPrefs.DEFAULT_ROLE_TAGS, prefs.getRoleTags())
        assertEquals(AppPrefs.DEFAULT_PAID_BY_TAGS, prefs.getPaidByTags())
    }

    @Test
    fun persistsThemeModePreference() {
        assertEquals(com.karkhana.app.data.prefs.AppThemeMode.LIGHT, prefs.getThemeMode())
        prefs.setThemeMode(com.karkhana.app.data.prefs.AppThemeMode.DARK)
        assertEquals(com.karkhana.app.data.prefs.AppThemeMode.DARK, prefs.getThemeMode())
        prefs.setThemeMode(com.karkhana.app.data.prefs.AppThemeMode.SYSTEM)
        assertEquals(com.karkhana.app.data.prefs.AppThemeMode.SYSTEM, prefs.getThemeMode())
    }

    @Test
    fun consumableRateCardCrudAndFallback() {
        val defaults = prefs.getConsumableRates()
        assertEquals(AppPrefs.DEFAULT_CONSUMABLE_RATES, defaults)

        val updated = prefs.upsertConsumableRate(
            com.karkhana.app.data.prefs.ConsumableRateItem("  welding rods ", "box", 72_000L)
        )
        assertEquals(defaults.size, updated.size)
        val match = updated.first { it.name.equals("Welding Rods", ignoreCase = true) }
        assertEquals("box", match.unit)
        assertEquals(72_000L, match.defaultRatePaise)

        val added = prefs.upsertConsumableRate(
            com.karkhana.app.data.prefs.ConsumableRateItem("Primer Paint", "ltr", 28_000L)
        )
        assertEquals(defaults.size + 1, added.size)

        val removed = prefs.removeConsumableRate("primer paint")
        assertEquals(defaults.size, removed.size)

        // Removing all restores defaults
        var cur = prefs.getConsumableRates()
        for (item in cur.toList()) {
            cur = prefs.removeConsumableRate(item.name)
        }
        assertEquals(AppPrefs.DEFAULT_CONSUMABLE_RATES, cur)

        // Corrupted JSON falls back cleanly
        context.getSharedPreferences("karkhana_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("consumable_rates", "{bad")
            .commit()
        assertEquals(AppPrefs.DEFAULT_CONSUMABLE_RATES, prefs.getConsumableRates())
    }

    @Test
    fun sunlightThemePinsOrderAndRecycleBinExpiry() {
        prefs.setThemeMode(com.karkhana.app.data.prefs.AppThemeMode.SUNLIGHT)
        assertEquals(com.karkhana.app.data.prefs.AppThemeMode.SUNLIGHT, prefs.getThemeMode())

        prefs.setSiteOrderIds(listOf(3L, 1L, 2L, 1L))
        assertEquals(listOf(3L, 1L, 2L), prefs.getSiteOrderIds())

        assertTrue(prefs.togglePinnedSite(2L).contains(2L))
        assertFalse(prefs.togglePinnedSite(2L).contains(2L))

        assertTrue(prefs.togglePinnedPhoto(10L).contains(10L))
        assertTrue(prefs.setTempWorker(7L, true).contains(7L))
        assertFalse(prefs.setTempWorker(7L, false).contains(7L))

        val now = 1_800_000_000_000L
        val oldItem = com.karkhana.app.data.prefs.RecycleBinItem(
            id = "old",
            kind = "PAYMENT",
            title = "Old",
            subtitle = "Expired",
            payloadJson = "{}",
            deletedAtMs = now - (31L * 24L * 60L * 60L * 1000L)
        )
        val freshItem = com.karkhana.app.data.prefs.RecycleBinItem(
            id = "fresh",
            kind = "SITE_PHOTO",
            title = "Fresh",
            subtitle = "Kept",
            payloadJson = "{}",
            deletedAtMs = now - (2L * 24L * 60L * 60L * 1000L)
        )
        prefs.addRecycleBinItem(oldItem, nowMs = oldItem.deletedAtMs)
        val after = prefs.addRecycleBinItem(freshItem, nowMs = now)
        assertEquals(listOf("fresh"), after.map { it.id })
        assertTrue(prefs.clearRecycleBin().isEmpty())
    }

    @Test
    fun recycleBinEvictionAndClearReturnPhotoPaths() {
        val now = 1_800_000_000_000L
        val expiredPhoto = com.karkhana.app.data.prefs.RecycleBinItem(
            id = "expired_p",
            kind = "SITE_PHOTO",
            title = "Old Photo",
            subtitle = "Site",
            payloadJson = """{"siteId":1,"photoPath":"old_work.jpg","caption":"Old"}""",
            deletedAtMs = now - (31L * 24L * 60L * 60L * 1000L)
        )
        prefs.addRecycleBinItem(expiredPhoto, nowMs = expiredPhoto.deletedAtMs)
        val freshPay = com.karkhana.app.data.prefs.RecycleBinItem(
            id = "fresh_pay",
            kind = "PAYMENT",
            title = "Bill",
            subtitle = "Site",
            payloadJson = """{"siteId":1,"receiptPhotoPath":"bill_1.jpg"}""",
            deletedAtMs = now
        )
        val (_, evicted) = prefs.addRecycleBinItemWithEvicted(freshPay, nowMs = now)
        assertEquals(listOf("old_work.jpg"), evicted)

        val cleared = prefs.clearRecycleBinReturningPhotos()
        assertEquals(listOf("bill_1.jpg"), cleared)
        assertTrue(prefs.getRecycleBin().isEmpty())

        // Overflow past 100 items returns oldest photo path
        for (i in 1..101) {
            prefs.addRecycleBinItemWithEvicted(
                com.karkhana.app.data.prefs.RecycleBinItem(
                    id = "item_$i",
                    kind = "SITE_PHOTO",
                    title = "P$i",
                    subtitle = "",
                    payloadJson = """{"siteId":1,"photoPath":"p_$i.jpg"}""",
                    deletedAtMs = now + i
                ),
                nowMs = now + 200
            )
        }
        assertEquals(100, prefs.getRecycleBin(nowMs = now + 200).size)
        val (afterOverflow, overflowEvicted) = prefs.addRecycleBinItemWithEvicted(
            com.karkhana.app.data.prefs.RecycleBinItem(
                id = "item_102",
                kind = "SITE_PHOTO",
                title = "P102",
                subtitle = "",
                payloadJson = """{"siteId":1,"photoPath":"p_102.jpg"}""",
                deletedAtMs = now + 102
            ),
            nowMs = now + 200
        )
        assertEquals(100, afterOverflow.size)
        assertEquals(listOf("p_2.jpg"), overflowEvicted)
    }

    @Test
    fun prefsExportImportRoundTripAndClearIdBound() {
        prefs.setLang(AppLang.HI)
        prefs.setThemeMode(com.karkhana.app.data.prefs.AppThemeMode.DARK)
        prefs.addRoleTag("Rigger")
        prefs.togglePinnedSite(5L)
        prefs.setSiteOrderIds(listOf(5L, 2L))
        prefs.togglePinnedPhoto(9L)
        prefs.setTempWorker(11L, true)
        prefs.addRecycleBinItem(
            com.karkhana.app.data.prefs.RecycleBinItem(
                id = "rb1", kind = "PAYMENT", title = "T", subtitle = "S", payloadJson = "{}"
            )
        )

        val exported = prefs.exportPrefsJson()
        // Wipe everything and re-import
        context.getSharedPreferences("karkhana_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        assertTrue(prefs.importPrefsJson(exported))
        assertEquals(AppLang.HI, prefs.getLang())
        assertEquals(com.karkhana.app.data.prefs.AppThemeMode.DARK, prefs.getThemeMode())
        assertTrue(prefs.getRoleTags().contains("Rigger"))
        assertEquals(setOf(5L), prefs.getPinnedSiteIds())
        assertEquals(listOf(5L, 2L), prefs.getSiteOrderIds())
        assertEquals(setOf(9L), prefs.getPinnedPhotoIds())
        assertEquals(setOf(11L), prefs.getTempWorkerIds())
        assertEquals(1, prefs.getRecycleBin().size)

        // Legacy clear preserves lang/theme/tags while removing ID-bound state & recycle bin
        prefs.clearIdBoundPrefs()
        assertEquals(AppLang.HI, prefs.getLang())
        assertTrue(prefs.getRoleTags().contains("Rigger"))
        assertTrue(prefs.getPinnedSiteIds().isEmpty())
        assertTrue(prefs.getSiteOrderIds().isEmpty())
        assertTrue(prefs.getPinnedPhotoIds().isEmpty())
        assertTrue(prefs.getTempWorkerIds().isEmpty())
        assertTrue(prefs.getRecycleBin().isEmpty())
    }
}
