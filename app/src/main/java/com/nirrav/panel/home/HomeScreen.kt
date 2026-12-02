package com.nirrav.panel.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nirrav.panel.R
import com.nirrav.panel.components.ComicCoverCard
import com.nirrav.panel.components.ContinueReadingCard
import com.nirrav.panel.components.EmptyState
import com.nirrav.panel.components.SectionHeader
import com.nirrav.panel.data.ComicEntry
import com.nirrav.panel.data.ContinueReadingInfo

@Composable
fun HomeScreen(
    comics: List<ComicEntry>,
    favoriteComics: List<ComicEntry>,
    favoriteUris: Set<String>,
    continueReading: ContinueReadingInfo?,
    inProgressCount: Int,
    folderSelected: Boolean,
    folderName: String?,
    isScanning: Boolean,
    onContinueReadingClick: (ContinueReadingInfo) -> Unit,
    onComicClick: (ComicEntry) -> Unit,
    onToggleFavorite: (ComicEntry) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onChooseFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        HomeTopHeader(
            onSearchClick = onOpenSearch,
            onSettingsClick = onOpenSettings
        )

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
                            text = "Scanning your library...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            !folderSelected -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "Welcome to InkLane",
                        message = "Choose a folder on your device containing .cbr comics to build your personal library.",
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_folder),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        },
                        actionLabel = "Choose Comics Folder",
                        onActionClick = onChooseFolder
                    )
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "summary") {
                        Text(
                            text = "${comics.size} comics · ${favoriteComics.size} favorites · $inProgressCount reading",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (continueReading != null) {
                        item(key = "continue_reading") {
                            ContinueReadingCard(
                                info = continueReading,
                                onContinueClick = { onContinueReadingClick(continueReading) }
                            )
                        }
                    }

                    item(key = "favorites_section") {
                        Column {
                            SectionHeader(
                                title = "Your Favorites",
                                actionLabel = if (favoriteComics.isNotEmpty()) "See all" else null,
                                onActionClick = if (favoriteComics.isNotEmpty()) onOpenFavorites else null
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            if (favoriteComics.isEmpty()) {
                                EmptyState(
                                    title = "No favorites yet",
                                    message = "Tap the heart icon on any comic in your library to keep it handy here."
                                )
                            } else {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = favoriteComics,
                                        key = { it.uri.toString() }
                                    ) { comic ->
                                        ComicCoverCard(
                                            comicUri = comic.uri,
                                            title = comic.displayName,
                                            isFavorite = comic.uri.toString() in favoriteUris,
                                            onClick = { onComicClick(comic) },
                                            onFavoriteClick = { onToggleFavorite(comic) },
                                            modifier = Modifier.width(136.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "browse_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = "Collection")

                            HomeNavigationCard(
                                title = "Browse Comics",
                                subtitle = if (comics.isEmpty()) {
                                    "No CBR comics found in this folder"
                                } else {
                                    "Search, sort, and explore all ${comics.size} comics"
                                },
                                iconRes = R.drawable.ic_library,
                                highlighted = true,
                                onClick = onOpenLibrary
                            )

                            HomeNavigationCard(
                                title = "Browse Folders",
                                subtitle = folderName?.let { "$it · ${comics.size} comics" }
                                    ?: "${comics.size} comics in selected folder",
                                iconRes = R.drawable.ic_folder,
                                highlighted = false,
                                onClick = onOpenFolders
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "InkLane",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = onSearchClick) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Search comics",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(onClick = onSettingsClick) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Settings",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HomeNavigationCard(
    title: String,
    subtitle: String,
    iconRes: Int,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (highlighted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = if (highlighted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
