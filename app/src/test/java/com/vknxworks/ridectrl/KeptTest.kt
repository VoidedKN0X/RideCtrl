package com.vknxworks.ridectrl

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import com.vknxworks.ridectrl.data.PartUse
import com.vknxworks.ridectrl.ui.components.KeptList
import com.vknxworks.ridectrl.ui.components.KeptParts
import com.vknxworks.ridectrl.ui.components.KeptSet
import com.vknxworks.ridectrl.ui.components.KeptTexts
import org.junit.Assert.assertEquals
import org.junit.Test

/** What an editor holds comes back the same after another page lay on top of it. */
class KeptTest {
    private fun <T : Any> again(saver: Saver<T, String>, value: T): T =
        saver.restore(with(saver) { SaverScope { true }.save(value) }!!)!!

    @Test fun listsSetsPartsAndTextsComeBack() {
        assertEquals(listOf("b.jpg", "a.jpg"), again(KeptList, mutableStateOf(listOf("b.jpg", "a.jpg"))).value)
        assertEquals(emptyList<String>(), again(KeptList, mutableStateOf(emptyList())).value)
        assertEquals(setOf("chain", "oil"), again(KeptSet, mutableStateOf(setOf("chain", "oil"))).value)
        assertEquals(listOf(PartUse("p", 3)), again(KeptParts, mutableStateOf(listOf(PartUse("p", 3)))).value)
        assertEquals(mapOf("torques" to "10 Nm\n\"head\""), again(KeptTexts, mutableStateMapOf("torques" to "10 Nm\n\"head\"")).toMap())
    }
}
