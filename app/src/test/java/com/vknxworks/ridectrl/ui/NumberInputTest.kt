package com.vknxworks.ridectrl.ui

import com.vknxworks.ridectrl.ui.components.NumberCheck
import com.vknxworks.ridectrl.ui.components.NumberProblem.NONE
import com.vknxworks.ridectrl.ui.components.NumberProblem.NOT_A_NUMBER
import com.vknxworks.ridectrl.ui.components.NumberProblem.NOT_WHOLE
import com.vknxworks.ridectrl.ui.components.numberProblem
import com.vknxworks.ridectrl.ui.components.readsNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NumberInputTest {
    private fun whole(t: String) = numberProblem(t, decimals = false, reads = ::readsNumber)
    private fun any(t: String) = numberProblem(t, decimals = true, reads = ::readsNumber)

    @Test fun `an empty field isn't marked`() {
        for (t in listOf("", " ", "   ")) {
            assertEquals(NONE, whole(t))
            assertEquals(NONE, any(t))
        }
    }

    @Test fun `a whole number field says so when a point or a comma is typed`() {
        for (t in listOf("1.5", "12,75", "21.5", "1.", ",5", "1.000", "1.2.3")) assertEquals(t, NOT_WHOLE, whole(t))
        for (t in listOf("0", "7", "15", "007", " 12 ")) assertEquals(t, NONE, whole(t))
    }

    @Test fun `what is no number is marked in both kinds of field`() {
        for (t in listOf("-", ".", ",", "abc", "1e5", "NaN", "Infinity", "0x10", "5d", "1/2")) {
            assertEquals(t, NOT_A_NUMBER, whole(t))
            assertEquals(t, NOT_A_NUMBER, any(t))
        }
        assertEquals(NOT_A_NUMBER, whole("-5"))
        for (t in listOf("1-2", "5-", "--5")) assertEquals(t, NOT_A_NUMBER, any(t))
    }

    @Test fun `a comma and a point both stand before the decimals`() {
        for (t in listOf("1.5", "12,75", "0,5", ",5", "12,", "-5", "-1.5", "100")) assertEquals(t, NONE, any(t))
    }

    @Test fun `a field is marked exactly when the app can't read it`() {
        for (reads in listOf(true, false)) assertEquals(if (reads) NONE else NOT_A_NUMBER, numberProblem("12,5", decimals = true) { reads })
    }

    @Test fun `save waits while one field of the form is marked`() {
        val check = NumberCheck()
        assertTrue(check.ok)
        check.mark("a", true)
        check.mark("b", true)
        check.mark("a", false)
        assertFalse(check.ok)
        check.mark("b", true)
        check.mark("b", false)
        assertTrue(check.ok)
    }
}
