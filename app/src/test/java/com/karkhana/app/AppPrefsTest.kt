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
}
