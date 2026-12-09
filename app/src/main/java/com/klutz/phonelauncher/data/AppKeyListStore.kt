// app/src/main/java/com/klutz/phonelauncher/data/AppKeyListStore.kt
// A small saved, ordered list of app keys that survives restarts and reboots.
// One instance each backs the Hidden, Pinned and Recent lists, so all three save and load the same way.

package com.klutz.phonelauncher.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * @param prefKey where this list is saved.
 * @param maxSize oldest entries beyond this are dropped (used to keep "Recent" short).
 */
class AppKeyListStore(context: Context, private val prefKey: String, private val maxSize: Int = Int.MAX_VALUE) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Saved as one newline-joined string, because a StringSet would lose the order Pinned and Recent need.
    private val _keys = MutableStateFlow(
        prefs.getString(prefKey, null)?.split(SEPARATOR)?.filter { it.isNotEmpty() }.orEmpty(),
    )
    val keys: StateFlow<List<String>> = _keys.asStateFlow()

    /** Adds [key] at the end (or leaves it where it is if already there). */
    fun add(key: String) {
        if (key !in _keys.value) save(_keys.value + key)
    }

    /** Moves [key] to the front, e.g. the app that was just opened. */
    fun moveToFront(key: String) = save(listOf(key) + (_keys.value - key))

    fun remove(key: String) {
        if (key in _keys.value) save(_keys.value - key)
    }

    private fun save(keys: List<String>) {
        val trimmed = keys.take(maxSize)
        _keys.value = trimmed
        // commit (not apply) so the write is on disk even if the app is killed right after.
        prefs.edit(commit = true) { putString(prefKey, trimmed.joinToString(SEPARATOR)) }
    }

    private companion object {
        const val PREFS_NAME = "launcher"
        const val SEPARATOR = "\n"
    }
}
