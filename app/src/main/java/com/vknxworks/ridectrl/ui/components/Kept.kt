package com.vknxworks.ridectrl.ui.components

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.snapshots.SnapshotStateMap
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

// What you fill in stays while another page lies on top of the editor (a shortcut or a reminder opens one): these are
// for rememberSaveable, which keeps plain texts and numbers by itself but not these.

private fun <T> keptAs(kind: KSerializer<T>): Saver<MutableState<T>, String> =
    Saver(save = { Json.encodeToString(kind, it.value) }, restore = { mutableStateOf(Json.decodeFromString(kind, it)) })

/** Lists of names, such as photos. */
val KeptList: Saver<MutableState<List<String>>, String> = keptAs(ListSerializer(String.serializer()))

/** What is ticked or picked. */
val KeptSet: Saver<MutableState<Set<String>>, String> = keptAs(SetSerializer(String.serializer()))

/** Parts used, with how many. */
val KeptParts: Saver<MutableState<List<com.vknxworks.ridectrl.data.PartUse>>, String> = keptAs(ListSerializer(com.vknxworks.ridectrl.data.PartUse.serializer()))

private val texts = MapSerializer(String.serializer(), String.serializer())

/** Typed texts by field. */
val KeptTexts: Saver<SnapshotStateMap<String, String>, String> = Saver(
    save = { Json.encodeToString(texts, it.toMap()) },
    restore = { SnapshotStateMap<String, String>().apply { putAll(Json.decodeFromString(texts, it)) } },
)
