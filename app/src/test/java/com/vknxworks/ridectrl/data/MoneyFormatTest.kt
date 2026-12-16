package com.vknxworks.ridectrl.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Money uses the same decimal and grouping marks as the plain numbers next to it (Android's en-BE didn't). */
class MoneyFormatTest {
    private val eur = Currency.getInstance("EUR")

    @Test fun marksFollowPlainNumbers() {
        for (tag in listOf("en-BE", "nl-BE", "fr-BE", "de-DE", "en-US", "en-GB", "nl-NL")) {
            val l = Locale.forLanguageTag(tag)
            val plain = (NumberFormat.getNumberInstance(l) as DecimalFormat).decimalFormatSymbols
            val text = moneyFormat(l, eur).format(1649.8)
            val digits = text.filter { it.isDigit() || it == plain.decimalSeparator || it == plain.groupingSeparator }
            assertEquals(tag, "1${plain.groupingSeparator}649${plain.decimalSeparator}80", digits)
        }
    }

    @Test fun belgianEnglishReadsLikeItsNumbers() {
        val text = moneyFormat(Locale.forLanguageTag("en-BE"), eur).format(649.8)
        val plain = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-BE")).format(649.25)
        assertEquals(plain.contains(','), text.contains(','))
    }

    @Test fun perDistanceKeepsTheSymbolWhereTheLanguagePutsIt() {
        val de = moneyFormat(Locale.GERMANY, eur).apply { minimumFractionDigits = 3; maximumFractionDigits = 3 }.format(0.16)
        assertEquals("0,160 €", de.replace('\u00A0', ' '))
    }
}
