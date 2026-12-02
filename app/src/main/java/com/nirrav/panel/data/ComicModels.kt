package com.nirrav.panel.data

import android.net.Uri

data class ComicEntry(
    val uri: Uri,
    val name: String,
    val displayName: String,
    val folderPath: String = ""
)

enum class ComicSortOption(val label: String) {
    NAME("Name"),
    RECENTLY_OPENED("Recent"),
    PROGRESS("Progress")
}

data class ComicReadingStats(
    val lastReadPageIndex: Int?,
    val totalPages: Int,
    val lastOpenedAt: Long,
    val progressPercent: Int
)

data class ContinueReadingInfo(
    val uri: Uri,
    val name: String,
    val displayName: String,
    val lastReadPageIndex: Int,
    val totalPages: Int,
    val progressPercent: Int
)

data class FolderSummary(
    val folderName: String,
    val comicCount: Int
)

internal fun stripCbrExtension(fileName: String): String {
    return if (fileName.endsWith(".cbr", ignoreCase = true)) {
        fileName.dropLast(4)
    } else {
        fileName
    }
}

internal fun filterAndSortComics(
    comics: List<ComicEntry>,
    query: String,
    sortOption: ComicSortOption,
    statsByUri: Map<String, ComicReadingStats>
): List<ComicEntry> {
    val trimmedQuery = query.trim()
    val filtered = if (trimmedQuery.isEmpty()) {
        comics
    } else {
        comics.filter { comic ->
            comic.displayName.contains(trimmedQuery, ignoreCase = true) ||
                comic.name.contains(trimmedQuery, ignoreCase = true)
        }
    }

    return when (sortOption) {
        ComicSortOption.NAME -> filtered.sortedBy { it.displayName.lowercase() }
        ComicSortOption.RECENTLY_OPENED -> filtered.sortedWith(
            compareByDescending<ComicEntry> {
                statsByUri[it.uri.toString()]?.lastOpenedAt ?: 0L
            }.thenBy { it.displayName.lowercase() }
        )

        ComicSortOption.PROGRESS -> filtered.sortedWith(
            compareByDescending<ComicEntry> { comic ->
                val stats = statsByUri[comic.uri.toString()]
                when {
                    stats == null || stats.lastReadPageIndex == null -> -1
                    stats.totalPages > 0 -> stats.progressPercent
                    else -> 0
                }
            }.thenBy { it.displayName.lowercase() }
        )
    }
}
