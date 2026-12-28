package com.aladhkar.core

import kotlin.time.Clock

fun UserSettings.recordReading(key: String): UserSettings =
    if (history.firstOrNull() == key) this else copy(history = listOf(key) + (history - key))

fun UserSettings.setFavorite(route: String, active: Boolean): UserSettings =
    copy(favoriteChapterIds = if (active) (listOf(route) + favoriteChapterIds).distinct() else favoriteChapterIds - route)

fun UserSettings.setBookmark(key: String, active: Boolean): UserSettings =
    if (active) copy(bookmarks = (listOf(key) + bookmarks).distinct())
    else copy(bookmarks = bookmarks - key, bookmarkNotes = bookmarkNotes - key)

fun UserSettings.setBookmarkNote(key: String, note: String): UserSettings =
    copy(bookmarkNotes = if (note.isBlank()) bookmarkNotes - key else bookmarkNotes + (key to note))

fun UserSettings.setCollectionMembership(index: Int, key: String, active: Boolean): UserSettings =
    copy(collections = collections.mapIndexed { offset, item ->
        if (offset != index || active == (key in item.entries)) item
        else item.copy(
            entries = if (active) item.entries + key else item.entries - key,
            updatedAt = Clock.System.now().toEpochMilliseconds(),
        )
    })

fun UserSettings.saveCollection(index: Int, name: String, description: String, color: String?, icon: String?): UserSettings {
    val title = name.trim()
    if (title.isEmpty() || collections.withIndex().any { it.index != index && it.value.name.equals(title, true) }) {
        return this
    }
    val item = EntryCollection(
        name = title,
        entries = collections.getOrNull(index)?.entries.orEmpty(),
        description = description.trim(), color = color, icon = icon,
        updatedAt = Clock.System.now().toEpochMilliseconds(),
    )
    return copy(collections = if (index == -1) collections + item else
        collections.mapIndexed { offset, current -> if (offset == index) item else current })
}
