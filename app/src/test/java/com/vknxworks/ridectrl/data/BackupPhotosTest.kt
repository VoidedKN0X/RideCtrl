package com.vknxworks.ridectrl.data

import com.vknxworks.ridectrl.data.crypto.SealedDataException
import com.vknxworks.ridectrl.data.settings.AppSettings
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayOutputStream

/** A backup is made without photos that can't be read, and says how many there are. */
class BackupPhotosTest {
    private val data = AppData(vehicles = listOf("a", "b", "c").map { Vehicle(id = it, name = it, photo = "$it.jpg") })

    private fun write(password: String?, read: (String) -> ByteArray?): Pair<Int, ReadBackup> {
        val out = ByteArrayOutputStream()
        val missing = BackupFile.write(out, data, AppSettings(), read, password?.toCharArray())
        return missing to BackupFile.read(out.toByteArray(), password?.toCharArray())
    }

    @Test fun missingPhotosAreCountedAndTheRestIsThere() {
        for (password in listOf(null, "made-up words")) {
            val (missing, back) = write(password) { name ->
                when (name) {
                    "a.jpg" -> byteArrayOf(1, 2, 3)
                    "b.jpg" -> null
                    else -> throw SealedDataException("no key")
                }
            }
            assertEquals(2, missing)
            assertEquals(setOf("a.jpg"), back.photos.keys)
            assertArrayEquals(byteArrayOf(1, 2, 3), back.photos["a.jpg"])
            assertEquals(data.photoNames(), back.manifest.data.photoNames())
        }
        assertEquals(0, write(null) { byteArrayOf(9) }.first)
    }
}
