package com.vknxworks.ridectrl.data

import com.vknxworks.ridectrl.data.crypto.DataKeyStore
import com.vknxworks.ridectrl.data.crypto.KeyWrapper
import com.vknxworks.ridectrl.data.crypto.SealedFile
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Logs and photos that can't be opened are never deleted, replaced or taken for an empty garage. */
class KeptAsideTest {
    private lateinit var dir: File
    private val photos get() = File(dir, "photos")
    private val log get() = File(dir, "data.json")

    private class Wrapper(var dead: Boolean = false) : KeyWrapper {
        override fun wrap(plain: ByteArray) = plain.reversedArray()
        override fun unwrap(wrapped: ByteArray) = if (dead) error("dead") else wrapped.reversedArray()
    }

    @Before fun setUp() {
        dir = Files.createTempDirectory("ride").toFile()
        photos.mkdirs()
        for (n in listOf("old1.jpg", "old2.jpg", "new.jpg")) File(photos, n).writeText(n)
    }

    @After fun tearDown() { dir.deleteRecursively() }

    private fun unneeded() = PhotoStore.unneeded(photos, setOf("new.jpg"), Long.MAX_VALUE, logsOpen = true).map { it.name }.toSet()

    @Test fun photosNothingRefersToAreCleanedUpAsBefore() {
        assertEquals(setOf("old1.jpg", "old2.jpg"), unneeded())
        assertEquals("not while the logs can't be opened", 0, PhotoStore.unneeded(photos, setOf("new.jpg"), Long.MAX_VALUE, logsOpen = false).size)
        assertEquals("a new photo stays an hour", 0, PhotoStore.unneeded(photos, emptySet(), System.currentTimeMillis() - 3_600_000, logsOpen = true).size)
    }

    @Test fun noPhotoGoesWhileLogsOrAKeyAreKeptAside() {
        // Every name RideCtrl has given to such a file so far.
        for (n in listOf("data.json.unreadable", "data.json.unreadable.1766500000000", "data.key.unreadable", "data.key.unreadable.1766500000000")) {
            val f = File(dir, n).apply { writeText("x") }
            assertEquals(n, emptySet<String>(), unneeded())
            f.delete()
        }
        assertEquals(2, unneeded().size)
        assertTrue("can't be told", LogRepository.hasAside(File(dir, "gone")))
    }

    @Test fun aSecondKeySetAsideNeverReplacesTheFirst() {
        val all = (1..4).map {
            val keys = DataKeyStore(dir, Wrapper())
            keys.get(create = true)
            val bytes = File(dir, "data.key").readBytes()
            keys.discard(keep = true)
            bytes.toList()
        }
        assertEquals(4, all.toSet().size)
        assertEquals(all.toSet(), dir.listFiles()!!.filter { it.name.startsWith("data.key.unreadable") }.map { it.readBytes().toList() }.toSet())
    }

    @Test fun logsThatCantBeOpenedOrReadAreNotAnEmptyGarage() {
        val wrapper = Wrapper()
        val key = DataKeyStore(dir, wrapper).get(create = true)!!
        val good = """{"vehicles":[]}""".toByteArray()
        log.writeBytes(SealedFile.sealChecked(key, good)!!)
        assertNotNull(LogRepository.load(log, DataKeyStore(dir, wrapper), migrate = true))

        val before = log.readBytes()
        wrapper.dead = true
        assertNull(LogRepository.load(log, DataKeyStore(dir, wrapper), migrate = true))
        assertArrayEquals(before, log.readBytes())
        wrapper.dead = false

        for (bad in listOf(SealedFile.sealChecked(key, "not logs".toByteArray())!!, "not logs".toByteArray())) {
            log.writeBytes(bad)
            assertNull(LogRepository.load(log, DataKeyStore(dir, wrapper), migrate = true))
            assertArrayEquals(bad, log.readBytes())
        }
        log.delete()
        assertNotNull("no file is an empty garage", LogRepository.load(log, DataKeyStore(dir, wrapper), migrate = true))
        assertFalse(log.exists())
    }
}
