package com.nirrav.panel.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.nirrav.panel.R
import com.nirrav.panel.components.ComicSearchBar
import com.nirrav.panel.components.EmptyState
import com.nirrav.panel.components.LibraryComicItem
import com.nirrav.panel.data.ComicEntry
import com.nirrav.panel.data.ComicReadingStats
import com.nirrav.panel.data.ComicSortOption
import com.nirrav.panel.data.filterAndSortComics

@Composable
fun ComicLibraryScreen(
    comics: List<ComicEntry>,
    favoriteUris: Set<String>,
    statsByUri: Map<String, ComicReadingStats>,
    folderSelected: Boolean,
    isScanning: Boolean,
    initialFolderFilter: String?,
    onClearFolderFilter: () -> Unit,
    onComicClick: (ComicEntry) -> Unit,
    onToggleFavorite: (ComicEntry) -> Unit,
    onChooseFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortOption by rememberSaveable { mutableStateOf(ComicSortOption.NAME) }

    val folderScopedComics = remember(comics, initialFolderFilter) {
        if (initialFolderFilter.isNullOrBlank()) {
            comics
        } else if (initialFolderFilter == "/") {
            comics.filter { it.folderPath.isBlank() }
        } else {
            comics.filter { it.folderPath == initialFolderFilter }
        }
    }

    val displayedComics = remember(folderScopedComics, searchQuery, sortOption, statsByUri) {
        filterAndSortComics(
            comics = folderScopedComics,
            query = searchQuery,
            sortOption = sortOption,
            statsByUri = statsByUri
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (folderSelected && !isScanning) {
                Text(
                    text = "${displayedComics.size} comics",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when {
            isScanning -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Scanning comics...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            !folderSelected -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "No folder selected",
                        message = "Choose a folder containing .cbr files to browse your collection.",
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_folder),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        },
                        actionLabel = "Choose Comics Folder",
                        onActionClick = onChooseFolder
                    )
                }
            }

            comics.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "No comics found",
                        message = "No .cbr comic archives were found in the selected folder.",
                        actionLabel = "Change Folder",
                        onActionClick = onChooseFolder
                    )
                }
            }

            else -> {
                ComicSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sort),
                        contentDescription = "Sort by",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )

                    ComicSortOption.entries.forEach { option ->
                        SortChip(
                            label = option.label,
                            selected = option == sortOption,
                            onClick = { sortOption = option }
                        )
                    }
                }

                if (!initialFolderFilter.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SortChip(
                        label = if (initialFolderFilter == "/") {
                            "Folder: Root  ×"
                        } else {
                            "Folder: $initialFolderFilter  ×"
                        },
                        selected = true,
                        onClick = onClearFolderFilter
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (displayedComics.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            title = "No matching comics",
                            message = "Try a different search term or clear your filter.",
                            actionLabel = "Clear Filters",
                            onActionClick = {
                                searchQuery = ""
                                onClearFolderFilter()
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = displayedComics,
                            key = { it.uri.toString() }
                        ) { comic ->
                            val uriKey = comic.uri.toString()
                            LibraryComicItem(
                                comic = comic,
                                stats = statsByUri[uriKey],
                                isFavorite = uriKey in favoriteUris,
                                onClick = { onComicClick(comic) },
                                onFavoriteClick = { onToggleFavorite(comic) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SortChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            }
        ),
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
