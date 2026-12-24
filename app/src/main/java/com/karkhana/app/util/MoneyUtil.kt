package com.karkhana.app.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object MoneyUtil {
    private val indiaLocale = Locale.forLanguageTag("en-IN")
    private val validRupeePattern = Regex("""^(\d+(\.\d+)?|\.\d+)$""")
    // Cap at ₹1,00,000 crore (10^14 paise) so summing thousands of entries never overflows Long
    private const val MAX_PAISE = 100_000_000_000_000L

    /** Format integer paise into Indian-grouped rupee string, e.g. ₹1,25,000 or ₹1,250.50 */
    fun formatPaise(paise: Long, showSign: Boolean = false): String {
        val negative = paise < 0L
        // Dividing before negating avoids abs(Long.MIN_VALUE) overflow
        val rupees: Long
        val remPaise: Long
        if (negative) {
            rupees = -(paise / 100L)
            remPaise = -(paise % 100L)
        } else {
            rupees = paise / 100L
            remPaise = paise % 100L
        }

        val formatted = if (remPaise == 0L) {
            formatIndianInteger(rupees)
        } else {
            val dec = String.format(indiaLocale, "%02d", remPaise)
            "${formatIndianInteger(rupees)}.$dec"
        }

        val prefix = when {
            negative -> "-₹"
            showSign && paise > 0L -> "+₹"
            else -> "₹"
        }
        return "$prefix$formatted"
    }

    /** Convert user rupee input string (e.g. "750" or "750.50") safely to paise using exact BigDecimal math. */
    fun parseRupeesToPaise(raw: String): Long? {
        var cleaned = raw.replace('\u00A0', ' ').trim()
        if (cleaned.startsWith("₹")) {
            cleaned = cleaned.removePrefix("₹").trim()
        }
        cleaned = cleaned.replace(",", "")
        if (cleaned.isEmpty() || !validRupeePattern.matches(cleaned)) return null

        return runCatching {
            val paise = BigDecimal(cleaned)
                .movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
            if (paise < 0L || paise > MAX_PAISE) null else paise
        }.getOrNull()
    }

    fun paiseToInput(paise: Long): String {
        if (paise == 0L) return ""
        return if (paise % 100L == 0L) {
            (paise / 100L).toString()
        } else {
            String.format(Locale.US, "%.2f", paise / 100.0)
        }
    }

    private fun formatIndianInteger(n: Long): String {
        val s = n.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        var rest = s.dropLast(3)
        val sb = StringBuilder()
        while (rest.length > 2) {
            sb.insert(0, ",${rest.takeLast(2)}")
            rest = rest.dropLast(2)
        }
        sb.insert(0, rest)
        sb.append(",").append(lastThree)
        return sb.toString()
    }

    private val qtyFormat = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue() = DecimalFormat("#.##", DecimalFormatSymbols(Locale.US))
    }

    fun formatQty(qty: Double): String {
        if (!qty.isFinite()) return "0"
        return qtyFormat.get()?.format(qty) ?: "0"
    }
}
