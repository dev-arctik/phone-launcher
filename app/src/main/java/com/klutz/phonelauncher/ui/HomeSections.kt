// app/src/main/java/com/klutz/phonelauncher/ui/HomeSections.kt
// Decides which apps go in which part of the home screen: Pinned, Recent, All apps, and the Hidden list.
// Plain data in, plain lists out, so the rules live in one place instead of being spread through the UI.

package com.klutz.phonelauncher.ui

import com.klutz.phonelauncher.data.AppEntry

/** Pinned and Recent each hold at most two rows of the grid, so All apps stays close to the top. */
const val SECTION_LIMIT = LauncherDimens.GRID_COLUMNS * 2

data class HomeSections(
    val pinned: List<AppEntry>,
    val recent: List<AppEntry>,
    /** All visible apps A–Z, or only the matches while searching. */
    val all: List<AppEntry>,
    val hidden: List<AppEntry>,
)

/**
 * @param apps every installed app, already sorted A–Z.
 * @param pinnedKeys in the order the user pinned them.
 * @param recentKeys most recently opened first.
 */
fun buildHomeSections(
    apps: List<AppEntry>,
    hiddenKeys: List<String>,
    pinnedKeys: List<String>,
    recentKeys: List<String>,
    query: String,
): HomeSections {
    val hiddenSet = hiddenKeys.toSet()
    val visible = apps.filter { it.key !in hiddenSet }
    val hidden = apps.filter { it.key in hiddenSet }

    // While searching, show only the matches: sections would just repeat the same apps.
    val needle = query.trim()
    if (needle.isNotEmpty()) {
        val matches = visible.filter { it.label.contains(needle, ignoreCase = true) }
        return HomeSections(pinned = emptyList(), recent = emptyList(), all = matches, hidden = hidden)
    }

    // Saved keys can point at apps that were uninstalled since; looking them up drops those quietly.
    val visibleByKey = visible.associateBy { it.key }
    val pinned = pinnedKeys.mapNotNull { visibleByKey[it] }
    val pinnedSet = pinnedKeys.toSet()
    val recent = recentKeys
        .filter { it !in pinnedSet }
        .mapNotNull { visibleByKey[it] }
        .take(SECTION_LIMIT)

    return HomeSections(pinned = pinned, recent = recent, all = visible, hidden = hidden)
}
