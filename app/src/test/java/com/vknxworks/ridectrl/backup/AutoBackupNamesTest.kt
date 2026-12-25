package com.vknxworks.ridectrl.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupNamesTest {
    @Test
    fun finishedBackupsCount() {
        assertTrue(AutoBackup.isBackupName("RideCtrl-auto-2026-11-21-0300.zip"))
        assertTrue(AutoBackup.isBackupName("RideCtrl-auto-2026-11-21-0300.ridectrl"))
    }

    @Test
    fun aCutOffBackupIsNeverCountedButIsCleanedUp() {
        val part = "RideCtrl-auto-2026-11-21-0300.zip" + AutoBackup.PART
        assertFalse(AutoBackup.isBackupName(part))
        assertTrue(AutoBackup.isStalePart(part))
        assertTrue(AutoBackup.isStalePart("RideCtrl-auto-2026-11-21-0300.ridectrl.part"))
    }

    @Test
    fun oneWithoutSomePhotosNeverCostsAWholeOne() {
        fun n(day: Int, more: String = "") = "RideCtrl-auto-2026-11-0$day-0300$more.zip"
        val part = "-incomplete"
        assertTrue(AutoBackup.isIncompleteName(n(1, part)))
        assertFalse(AutoBackup.isBackupName(n(1, part)))
        assertFalse(AutoBackup.isIncompleteName(n(1)))
        assertFalse(AutoBackup.isIncompleteName("RideCtrl-auto-notes-incomplete.zip"))
        val names = listOf(n(3), n(1), n(2), n(5, part), n(4, part), n(7, part), n(6, part))
        // After one that isn't whole: the newest two and the oldest incomplete one stay, and every whole one.
        assertEquals(listOf(n(5, part)), AutoBackup.surplus(names, 2, whole = false))
        assertEquals(listOf(n(1), n(5, part), n(4, part)), AutoBackup.surplus(names, 2, whole = true))
        assertEquals(emptyList<String>(), AutoBackup.surplus(names, 7, whole = true))
    }

    @Test
    fun otherFilesAreLeftAlone() {
        assertFalse(AutoBackup.isStalePart("holiday.zip.part"))
        assertFalse(AutoBackup.isStalePart("RideCtrl-auto-2026-11-21-0300.zip"))
        assertFalse(AutoBackup.isBackupName("RideCtrl-backup-2026-11-21.zip"))
        assertFalse(AutoBackup.isStalePart("RideCtrl-auto-latest.zip.part"))
    }
}
