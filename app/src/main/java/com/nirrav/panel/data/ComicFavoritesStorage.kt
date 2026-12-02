package com.nirrav.panel.data

import android.content.Context
import android.net.Uri

/**
 * Persistent storage for favorite comics using SharedPreferences.
 *
 * Stored separately from per-page bookmarks ([com.nirrav.panel.ComicBookmarkStorage])
 * and keyed by comic URI string.
 */
object ComicFavoritesStorage {

    private const val PREFERENCES_NAME = "panel_preferences"
    private const val KEY_FAVORITE_COMICS = "favorite_comic_uris"

    fun loadFavorites(context: Context): Set<String> {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, 0)
        return preferences.getStringSet(KEY_FAVORITE_COMICS, emptySet())
            ?.toSet()
            ?: emptySet()
    }

    fun toggleFavorite(context: Context, comicUri: Uri): Set<String> {
        val current = loadFavorites(context)
        val updated = toggleFavoriteSet(current, comicUri.toString())
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, 0)
        preferences.edit()
            .putStringSet(KEY_FAVORITE_COMICS, updated)
            .apply()
        return updated
    }

    internal fun toggleFavoriteSet(current: Set<String>, uriString: String): Set<String> {
        return if (uriString in current) {
            current - uriString
        } else {
            current + uriString
        }
    }
}
