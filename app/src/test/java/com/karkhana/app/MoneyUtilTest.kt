package com.karkhana.app

import com.karkhana.app.util.MoneyUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyUtilTest {

    @Test
    fun formatPaiseHandlesZeroSmallPositiveNegativeAndCrores() {
        assertEquals("₹0", MoneyUtil.formatPaise(0L))
        assertEquals("₹0", MoneyUtil.formatPaise(0L, showSign = true))
        assertEquals("₹0.05", MoneyUtil.formatPaise(5L))
        assertEquals("-₹0.05", MoneyUtil.formatPaise(-5L))
        assertEquals("+₹0.50", MoneyUtil.formatPaise(50L, showSign = true))
        assertEquals("₹999", MoneyUtil.formatPaise(99_900L))
        assertEquals("₹1,000", MoneyUtil.formatPaise(100_000L))
        assertEquals("₹10,00,00,000", MoneyUtil.formatPaise(10_000_000_000L))
        assertEquals("-₹12,34,56,789.99", MoneyUtil.formatPaise(-12_345_678_999L))
    }

    @Test
    fun formatPaiseLongMinValueDoesNotOverflowToDoubleNegativeGarbage() {
        val result = MoneyUtil.formatPaise(Long.MIN_VALUE)
        assertTrue("Expected single leading minus sign, got: $result", result.startsWith("-₹"))
        assertFalse("Must not contain negative digits after ₹ (abs(Long.MIN_VALUE) overflow): $result", result.substring(2).contains("-"))
    }

    @Test
    fun parseRupeesHandlesStandardAndFormattedInputs() {
        assertEquals(75_000L, MoneyUtil.parseRupeesToPaise("750"))
        assertEquals(75_000L, MoneyUtil.parseRupeesToPaise("  750  "))
        assertEquals(75_050L, MoneyUtil.parseRupeesToPaise("750.5"))
        assertEquals(75_050L, MoneyUtil.parseRupeesToPaise("750.50"))
        assertEquals(12_500_000L, MoneyUtil.parseRupeesToPaise("₹1,25,000"))
        assertEquals(12_500_000L, MoneyUtil.parseRupeesToPaise("₹ 1,25,000.00"))
        assertEquals(0L, MoneyUtil.parseRupeesToPaise("0"))
        assertEquals(0L, MoneyUtil.parseRupeesToPaise("0.00"))
        assertEquals(5L, MoneyUtil.parseRupeesToPaise(".05"))
    }

    @Test
    fun parseRupeesRoundsThirdDecimalDigit() {
        assertEquals(1_235L, MoneyUtil.parseRupeesToPaise("12.345"))
        assertEquals(1_234L, MoneyUtil.parseRupeesToPaise("12.344"))
    }

    @Test
    fun parseRupeesRejectsEmptyNegativeAndMalformedInputs() {
        assertNull(MoneyUtil.parseRupeesToPaise(""))
        assertNull(MoneyUtil.parseRupeesToPaise("   "))
        assertNull(MoneyUtil.parseRupeesToPaise("₹"))
        assertNull(MoneyUtil.parseRupeesToPaise(",,,"))
        assertNull(MoneyUtil.parseRupeesToPaise("-1"))
        assertNull(MoneyUtil.parseRupeesToPaise("-₹500"))
        assertNull(MoneyUtil.parseRupeesToPaise("10.0.0"))
        assertNull(MoneyUtil.parseRupeesToPaise("abc"))
    }

    @Test
    fun parseRupeesRejectsNonFiniteAndTypeSuffixStrings() {
        assertNull("NaN must be rejected, not silently converted to 0 paise", MoneyUtil.parseRupeesToPaise("NaN"))
        assertNull("Infinity must be rejected, not converted to Long.MAX_VALUE", MoneyUtil.parseRupeesToPaise("Infinity"))
        assertNull("-Infinity must be rejected", MoneyUtil.parseRupeesToPaise("-Infinity"))
        assertNull("Java double suffix '100d' must be rejected", MoneyUtil.parseRupeesToPaise("100d"))
        assertNull("Java float suffix '100f' must be rejected", MoneyUtil.parseRupeesToPaise("100f"))
        assertNull("Scientific notation '1e5' should be rejected or explicitly handled", MoneyUtil.parseRupeesToPaise("1e5"))
    }

    @Test
    fun parseRupeesRejectsOverflowingHugeValues() {
        val result = MoneyUtil.parseRupeesToPaise("999999999999999999999")
        assertNull("Huge overflowing rupee amount must return null instead of saturating to Long.MAX_VALUE (got $result)", result)
    }

    @Test
    fun parseRupeesHandlesNonBreakingSpaceAfterRupeeSymbol() {
        val parsed = MoneyUtil.parseRupeesToPaise("₹\u00A01,250.50")
        assertNotNull("Copy-pasted ₹ with non-breaking space should parse", parsed)
        assertEquals(125_050L, parsed)
    }

    @Test
    fun paiseToInputRoundTripsCleanly() {
        assertEquals("", MoneyUtil.paiseToInput(0L))
        assertEquals("750", MoneyUtil.paiseToInput(75_000L))
        assertEquals("750.50", MoneyUtil.paiseToInput(75_050L))
        assertEquals("0.05", MoneyUtil.paiseToInput(5L))
        assertEquals(75_050L, MoneyUtil.parseRupeesToPaise(MoneyUtil.paiseToInput(75_050L)))
    }

    @Test
    fun formatQtyFormatsCleanly() {
        assertEquals("0", MoneyUtil.formatQty(0.0))
        assertEquals("5", MoneyUtil.formatQty(5.0))
        assertEquals("2.5", MoneyUtil.formatQty(2.5))
        assertEquals("1.24", MoneyUtil.formatQty(1.236))
    }
}
