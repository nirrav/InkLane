package com.nirrav.panel

import android.content.Context
import android.net.Uri

/**
 * Shared bookmark persistence helper backed by `panel_preferences`.
 *
 * Uses the same `"bookmarks_<comicKey>"` key and comma-separated 0-based page index
 * format used by [ComicReaderActivity] so bookmarks stay synchronized between the
 * thumbnail grid and the reader.
 */
object ComicBookmarkStorage {

    private const val PREFERENCES_NAME = "panel_preferences"

    fun comicKey(comicUri: Uri): String = comicUri.toString().hashCode().toString()

    fun loadBookmarks(context: Context, comicUri: Uri): Set<Int> {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, 0)
        return parseBookmarks(
            preferences.getString(bookmarksKey(comicUri), "")
        )
    }

    fun saveBookmarks(context: Context, comicUri: Uri, bookmarks: Set<Int>) {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, 0)
        preferences.edit()
            .putString(bookmarksKey(comicUri), formatBookmarks(bookmarks))
            .apply()
    }

    internal fun bookmarksKey(comicUri: Uri): String = "bookmarks_${comicKey(comicUri)}"

    internal fun parseBookmarks(raw: String?): Set<Int> {
        return raw
            ?.split(",")
            ?.filter { it.isNotEmpty() }
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    internal fun formatBookmarks(bookmarks: Set<Int>): String {
        return bookmarks.sorted().joinToString(",")
    }
}
