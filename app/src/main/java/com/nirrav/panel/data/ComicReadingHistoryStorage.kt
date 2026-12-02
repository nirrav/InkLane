package com.nirrav.panel.data

import android.content.Context
import android.net.Uri
import com.nirrav.panel.ComicBookmarkStorage
import java.io.File

/**
 * Reads and persists comic reading progress and last-opened metadata in `panel_preferences`.
 *
 * Preserves the existing `"last_page_<comicKey>"` key format used by [com.nirrav.panel.ComicReaderActivity].
 */
object ComicReadingHistoryStorage {

    private const val PREFERENCES_NAME = "panel_preferences"
    private const val KEY_LAST_OPENED_URI = "last_opened_comic_uri"
    private const val KEY_LAST_OPENED_NAME = "last_opened_comic_name"

    fun recordProgress(
        context: Context,
        comicUri: Uri,
        comicName: String,
        currentPageIndex: Int,
        totalPages: Int
    ) {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, 0)
        val comicKey = ComicBookmarkStorage.comicKey(comicUri)
        preferences.edit()
            .putInt("last_page_$comicKey", currentPageIndex)
            .putInt("total_pages_$comicKey", totalPages)
            .putLong("last_opened_at_$comicKey", System.currentTimeMillis())
            .putString(KEY_LAST_OPENED_URI, comicUri.toString())
            .putString(KEY_LAST_OPENED_NAME, comicName)
            .apply()
    }

    fun saveTotalPagesIfMissing(
        context: Context,
        comicUri: Uri,
        totalPages: Int
    ) {
        if (totalPages <= 0) return
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, 0)
        val comicKey = ComicBookmarkStorage.comicKey(comicUri)
        val key = "total_pages_$comicKey"
        if (!preferences.contains(key)) {
            preferences.edit().putInt(key, totalPages).apply()
        }
    }

    fun loadContinueReading(
        context: Context,
        comics: List<ComicEntry>
    ): ContinueReadingInfo? {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, 0)
        val lastUriString = preferences.getString(KEY_LAST_OPENED_URI, null)
        if (lastUriString.isNullOrBlank()) {
            return null
        }

        val matchingComic = comics.firstOrNull { it.uri.toString() == lastUriString }
        val comicUri = matchingComic?.uri ?: Uri.parse(lastUriString)
        val rawName = matchingComic?.name
            ?: preferences.getString(KEY_LAST_OPENED_NAME, null)
            ?: return null

        val comicKey = ComicBookmarkStorage.comicKey(comicUri)
        if (!preferences.contains("last_page_$comicKey")) {
            return null
        }

        val lastPageIndex = preferences.getInt("last_page_$comicKey", 0).coerceAtLeast(0)
        val totalPages = resolveTotalPages(context, comicUri, comicKey)
        val clampedPageIndex = if (totalPages > 0) {
            lastPageIndex.coerceIn(0, totalPages - 1)
        } else {
            lastPageIndex
        }

        return ContinueReadingInfo(
            uri = comicUri,
            name = rawName,
            displayName = matchingComic?.displayName ?: stripCbrExtension(rawName),
            lastReadPageIndex = clampedPageIndex,
            totalPages = totalPages,
            progressPercent = calculateProgressPercent(clampedPageIndex, totalPages)
        )
    }

    fun loadStatsForComics(
        context: Context,
        comics: List<ComicEntry>
    ): Map<String, ComicReadingStats> {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, 0)
        return comics.associate { comic ->
            val comicKey = ComicBookmarkStorage.comicKey(comic.uri)
            val hasLastPage = preferences.contains("last_page_$comicKey")
            val lastReadPage = if (hasLastPage) {
                preferences.getInt("last_page_$comicKey", 0).coerceAtLeast(0)
            } else {
                null
            }
            val totalPages = resolveTotalPages(context, comic.uri, comicKey)
            val lastOpenedAt = preferences.getLong("last_opened_at_$comicKey", 0L)
            val progressPercent = if (lastReadPage != null) {
                calculateProgressPercent(lastReadPage, totalPages)
            } else {
                0
            }

            comic.uri.toString() to ComicReadingStats(
                lastReadPageIndex = lastReadPage,
                totalPages = totalPages,
                lastOpenedAt = lastOpenedAt,
                progressPercent = progressPercent
            )
        }
    }

    internal fun calculateProgressPercent(lastReadPageIndex: Int, totalPages: Int): Int {
        if (totalPages <= 0) return 0
        val currentPageOneBased = (lastReadPageIndex + 1).coerceIn(1, totalPages)
        return ((currentPageOneBased.toFloat() / totalPages.toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 100)
    }

    private fun resolveTotalPages(context: Context, comicUri: Uri, comicKey: String): Int {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, 0)
        val stored = preferences.getInt("total_pages_$comicKey", 0)
        if (stored > 0) return stored

        val manifestFile = File(
            File(context.cacheDir, "comic_${comicUri.toString().hashCode()}"),
            ".pages_manifest"
        )
        if (!manifestFile.exists()) return 0

        val count = manifestFile.readLines().count { it.isNotBlank() }
        if (count > 0) {
            preferences.edit().putInt("total_pages_$comicKey", count).apply()
        }
        return count
    }
}
