package com.vknxworks.ridectrl.data

import com.vknxworks.ridectrl.data.crypto.DataKeyStore
import com.vknxworks.ridectrl.data.crypto.KeyWrapper
import com.vknxworks.ridectrl.data.crypto.SealedFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

/** Logs and photos that can't be opened are never deleted, replaced, written unencrypted or taken for an empty garage. */
class KeptAsideTest {
    private lateinit var dir: File
    private val photos get() = File(dir, "photos")
    private val log get() = File(dir, "data.json")
    private val scopes = mutableListOf<CoroutineScope>()

    /** Wraps by turning the key around and adding which key of the phone it is; [dead] ones don't open. */
    private class Phone : KeyWrapper {
        var now = 0
        val dead = mutableSetOf<Int>()
        var busy = false
        override fun wrap(plain: ByteArray) = if (busy) throw IOException("busy") else plain.reversedArray() + (++now).toByte()
        override fun unwrap(wrapped: ByteArray): ByteArray = when {
            busy -> throw IOException("busy")
            wrapped.last().toInt() in dead -> error("dead")
            else -> wrapped.dropLast(1).reversed().toByteArray()
        }
        override fun isBusy(error: Throwable) = error is IOException
        fun kill() { dead += 1..now }
    }

    private val phone = Phone()

    @Before fun setUp() {
        dir = Files.createTempDirectory("ride").toFile()
        photos.mkdirs()
        for (n in listOf("old1.jpg", "old2.jpg", "new.jpg")) File(photos, n).writeText(n)
    }

    @After fun tearDown() {
        scopes.forEach { it.cancel() }
        dir.deleteRecursively()
    }

    /** A start of the app. */
    private fun start(retries: List<Long> = emptyList(), onNotSaved: () -> Unit = {}): LogRepository {
        scopes.forEach { it.cancel() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also(scopes::add)
        return LogRepository(dir, scope, DataKeyStore(dir, phone), onNotSaved, retries).also { r -> wait { r.ready.first { it } } }
    }

    private fun wait(what: suspend () -> Unit) = runBlocking { withTimeout(5_000) { what() } }
    private fun until(what: () -> Boolean) {
        val end = System.currentTimeMillis() + 5_000
        while (!what()) { check(System.currentTimeMillis() < end) { "took too long" }; Thread.sleep(5) }
    }

    private fun LogRepository.add(id: String) {
        update { it.copy(vehicles = it.vehicles + Vehicle(id = id, name = "Bike $id")) }
        // In its place, not only written out: the next start would otherwise save beside this one.
        until { log.exists() && runCatching { readSaved() }.getOrNull()?.vehicles?.any { v -> v.id == id } == true }
    }

    private fun LogRepository.ids() = data.value.vehicles.map { it.id }.toSet()
    private fun asides() = dir.listFiles()!!.filter { it.name.startsWith("data.json.unreadable") }

    private fun unneeded(opens: (File) -> Boolean = { true }) =
        PhotoStore.unneeded(photos, setOf("new.jpg"), Long.MAX_VALUE, logsOpen = true, opens).map { it.name }.toSet()

    @Test fun photosNothingRefersToAreCleanedUpAsBefore() {
        assertEquals(setOf("old1.jpg", "old2.jpg"), unneeded())
        assertEquals("not while the logs can't be opened", 0, PhotoStore.unneeded(photos, setOf("new.jpg"), Long.MAX_VALUE, logsOpen = false) { true }.size)
        assertEquals("a new photo stays an hour", 0, PhotoStore.unneeded(photos, emptySet(), System.currentTimeMillis() - 3_600_000, logsOpen = true) { true }.size)
        assertEquals("one that is still locked stays", setOf("old2.jpg"), unneeded { it.name != "old1.jpg" })
    }

    @Test fun noPhotoGoesWhileLogsAreKeptAside() {
        // Every name RideCtrl has given to such a file so far.
        for (n in listOf("data.json.unreadable", "data.json.unreadable.1766500000000", "data.json.unreadable-1766500000000")) {
            val f = File(dir, n).apply { writeText("x") }
            assertEquals(n, emptySet<String>(), unneeded())
            f.delete()
        }
        assertEquals(2, unneeded().size)
        assertTrue("can't be told", LogRepository.hasAside(File(dir, "gone")))
    }

    @Test fun aDeadKeyChangesNothingUntilYouStartEmptyAndTheOldLogsComeBack() {
        start().add("a")
        val before = log.readBytes()
        phone.kill()
        val shut = start()
        assertTrue(shut.unreadable.value)
        assertTrue(shut.mayStartEmpty.value)
        assertNull(shut.readSaved())
        shut.update { AppData() }
        Thread.sleep(50)
        assertArrayEquals(before, log.readBytes())

        assertTrue(runBlocking { shut.startEmpty() })
        shut.add("b")
        assertTrue("never unencrypted", SealedFile.isSealed(log))
        assertArrayEquals(before, asides().single().readBytes())
        assertEquals(setOf("b"), start().ids())
        assertArrayEquals(before, asides().single().readBytes())

        phone.dead.clear()
        val back = start()
        assertEquals(setOf("a", "b"), back.ids())
        assertTrue(asides().isEmpty())
        assertEquals(setOf("a", "b"), start().ids())
    }

    @Test fun twoEmptyStartsKeepBothLogs() {
        for (id in listOf("a", "b")) {
            start().add(id)
            phone.kill()
            assertTrue(runBlocking { start().startEmpty() })
        }
        assertEquals(2, asides().size)
        phone.dead.clear()
        assertEquals(setOf("a", "b"), start().ids())
    }

    @Test fun busyIsNotLostAndGoesOnByItself() {
        start().add("a")
        val before = log.readBytes()
        phone.busy = true
        val r = start(retries = List(200) { 10L })
        assertTrue(r.unreadable.value)
        assertFalse("nothing to give up yet", r.mayStartEmpty.value)
        assertArrayEquals(before, log.readBytes())
        phone.busy = false
        wait { r.unreadable.first { !it } }
        assertEquals(setOf("a"), r.ids())
        assertTrue(asides().isEmpty())
    }

    @Test fun startingEmptyIsOfferedWhenTryingAgainDidNotHelp() {
        start().add("a")
        phone.busy = true
        val r = start()
        assertFalse(r.mayStartEmpty.value)
        r.retry()
        wait { r.mayStartEmpty.first { it } }
        assertFalse("no key to save with: nothing is moved", runBlocking { r.startEmpty() })
        assertTrue(r.unreadable.value)
        assertTrue(log.exists() && asides().isEmpty())
    }

    @Test fun whatCantBeSavedIsNeverWrittenUnencryptedAndIsSavedLater() {
        phone.busy = true
        var told = 0
        val r = start(retries = List(200) { 10L }) { told++ }
        r.update { it.copy(vehicles = listOf(Vehicle(id = "a", name = "Bike a"))) }
        until { told == 1 }
        Thread.sleep(60)
        assertFalse(log.exists())
        phone.busy = false
        until { log.exists() }
        assertTrue(SealedFile.isSealed(log))
        assertEquals(setOf("a"), start().ids())
        assertEquals(1, told)
    }

    @Test fun theUnencryptedLogsOfAnEarlierVersionAreSealedAlsoWithADeadKey() {
        start().add("a")
        phone.kill()
        // Up to 0.15.2: started empty, and went on unencrypted beside the dead key.
        log.renameTo(File(dir, "data.json.unreadable"))
        log.writeText(dataJson.encodeToString(AppData.serializer(), AppData(vehicles = listOf(Vehicle(id = "b", name = "Bike b")))))
        assertEquals(setOf("b"), start().ids())
        assertTrue(SealedFile.isSealed(log))
        assertEquals(1, asides().size)
        phone.dead.clear()
        assertEquals(setOf("a", "b"), start().ids())
    }

    @Test fun aSaveThatWasCutOffIsNotAnEmptyGarage() {
        start().add("a")
        val tmp = File(dir, "data.json.tmp")
        log.renameTo(tmp)
        phone.busy = true
        assertTrue(start().unreadable.value)
        assertTrue(tmp.exists())
        phone.busy = false
        assertEquals(setOf("a"), start().ids())

        log.renameTo(tmp)
        tmp.writeBytes(tmp.readBytes().dropLast(5).toByteArray())
        val r = start()
        assertFalse(r.unreadable.value)
        assertEquals("the half one is kept", 1, dir.list()!!.count { it.startsWith("data.json.cutoff-") })
    }

    @Test fun damagedLogsStayAsTheyAre() {
        start().add("a")
        for (bad in listOf(log.readBytes().dropLast(3).toByteArray(), "not logs".toByteArray())) {
            log.writeBytes(bad)
            assertTrue(start().unreadable.value)
            assertArrayEquals(bad, log.readBytes())
        }
    }

    // A save that was written out and couldn't take its place (a storage fault). A folder nothing can be renamed in imitates it.

    private fun stuck(folder: File, what: () -> Unit) {
        assertTrue(folder.setWritable(false))
        try { what() } finally { folder.setWritable(true) }
    }

    @Test fun theOnlyCopyIsNeverWrittenOver() {
        start().add("a")
        val tmp = File(dir, "data.json.tmp")
        val r = start()
        assertTrue(log.renameTo(tmp))
        val only = tmp.readBytes()
        stuck(dir) {
            r.update { it.copy(vehicles = it.vehicles + Vehicle(id = "b", name = "Bike b")) }
            Thread.sleep(150)
            assertArrayEquals(only, tmp.readBytes())
            val again = start()
            assertTrue("not an empty garage", again.unreadable.value)
            assertArrayEquals(only, tmp.readBytes())
        }
        assertEquals(setOf("a"), start().ids())
        assertTrue(log.exists() && !tmp.exists())
    }

    @Test fun aFirstSaveThatWasCutOffIsNotTakenForOldLogs() {
        start().add("a")
        assertTrue(log.delete())
        File(dir, "data.json.tmp").writeBytes("RIDECTRL-REST1".toByteArray() + ByteArray(5))
        val r = start()
        assertFalse(r.unreadable.value)
        assertEquals(1, dir.list()!!.count { it.startsWith("data.json.cutoff-") })
        assertFalse(LogRepository.hasAside(dir))
        assertEquals(setOf("old1.jpg", "old2.jpg"), unneeded())
    }

    @Test fun stoppedBetweenTheNewKeyAndSettingTheLogsAside() {
        start().add("a")
        phone.kill()
        assertTrue(DataKeyStore(dir, phone).startNew() != null)
        assertTrue(start().unreadable.value)
        phone.dead.clear()
        assertEquals(setOf("a"), start().ids())
        // From now on with the key of today: the old one may go.
        dir.listFiles()!!.filter { it.name.startsWith("data.key") && ".unreadable" in it.name }.forEach { it.delete() }
        assertEquals(setOf("a"), start().ids())
    }

    @Test fun theOnlyCopyOfAPhotoIsPutBackAndNotCleanedUp() {
        for (left in listOf("new.jpg.seal.tmp", "new.jpg.tmp")) {
            assertTrue(File(photos, "new.jpg").renameTo(File(photos, left)))
            assertFalse(left, left in unneeded())
            stuck(photos) { assertFalse(PhotoStore.recover(photos, "new.jpg") { true }) }
            assertTrue(PhotoStore.recover(photos, "new.jpg") { true })
            assertEquals("new.jpg", File(photos, "new.jpg").readText())
        }
        File(photos, "new.jpg.seal.tmp").writeText("cut off")
        File(photos, "gone.jpg.tmp").writeText("x")
        assertTrue(PhotoStore.recover(photos, "new.jpg") { true })
        assertEquals("the photo that is there counts", "new.jpg", File(photos, "new.jpg").readText())
        assertEquals("what is left over goes", setOf("old1.jpg", "old2.jpg", "new.jpg.seal.tmp", "gone.jpg.tmp"), unneeded())
    }

    @Test fun encryptedBackupsAreNotForgottenWithThePassword() {
        var remembered = false
        fun on() = com.vknxworks.ridectrl.backup.AutoBackup.encrypted(dir, remembered) { remembered = true }
        assertFalse("never switched on", on() || remembered)
        // An update with encryption on: only the file says so.
        val pw = File(dir, "backup.pw").apply { writeText("x") }
        assertTrue(on() && remembered)
        // The file is lost: still on, so no backup without a password.
        assertTrue(pw.delete())
        assertTrue(on())
        // Only the copy that was being written is there.
        remembered = false
        File(dir, "backup.pw.tmp").writeText("x")
        assertTrue(on() && remembered)
    }
}
