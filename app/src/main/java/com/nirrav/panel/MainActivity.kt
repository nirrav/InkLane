package com.nirrav.panel

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nirrav.panel.data.ComicEntry
import com.nirrav.panel.data.ComicFavoritesStorage
import com.nirrav.panel.data.ComicReadingHistoryStorage
import com.nirrav.panel.data.ComicReadingStats
import com.nirrav.panel.data.ContinueReadingInfo
import com.nirrav.panel.data.stripCbrExtension
import com.nirrav.panel.favorites.FavoritesScreen
import com.nirrav.panel.folders.FoldersScreen
import com.nirrav.panel.home.HomeScreen
import com.nirrav.panel.library.ComicLibraryScreen
import com.nirrav.panel.settings.SettingsScreen
import com.nirrav.panel.ui.theme.PanelTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PanelTheme {
                PanelApp()
            }
        }
    }
}

private enum class PanelTab(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    FAVORITES("Favorites"),
    FOLDERS("Folders")
}

private data class FolderScanResult(
    val folderName: String?,
    val comics: List<ComicEntry>
)

@Composable
private fun PanelApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val preferences = remember {
        context.getSharedPreferences("panel_preferences", 0)
    }

    var folderUri by remember {
        mutableStateOf(preferences.getString("folder_uri", null))
    }
    var folderName by remember {
        mutableStateOf<String?>(null)
    }
    var comics by remember {
        mutableStateOf<List<ComicEntry>>(emptyList())
    }
    var isScanning by remember {
        mutableStateOf(false)
    }

    var favoriteUris by remember {
        mutableStateOf(ComicFavoritesStorage.loadFavorites(context))
    }
    var statsByUri by remember {
        mutableStateOf<Map<String, ComicReadingStats>>(emptyMap())
    }
    var continueReading by remember {
        mutableStateOf<ContinueReadingInfo?>(null)
    }
    var resumeCounter by remember {
        mutableIntStateOf(0)
    }

    var selectedTab by rememberSaveable {
        mutableStateOf(PanelTab.HOME)
    }
    var showSettings by rememberSaveable {
        mutableStateOf(false)
    }
    var libraryFolderFilter by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }

            preferences.edit()
                .putString("folder_uri", uri.toString())
                .apply()

            libraryFolderFilter = null
            folderUri = uri.toString()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeCounter++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(folderUri) {
        if (folderUri != null) {
            isScanning = true
            val scanResult = withContext(Dispatchers.IO) {
                scanComicsFolder(context, Uri.parse(folderUri))
            }
            folderName = scanResult.folderName
            comics = scanResult.comics
            isScanning = false
        } else {
            folderName = null
            comics = emptyList()
            isScanning = false
        }
    }

    LaunchedEffect(comics, resumeCounter) {
        val (loadedFavorites, loadedStats, loadedContinue) = withContext(Dispatchers.IO) {
            val favorites = ComicFavoritesStorage.loadFavorites(context)
            val stats = ComicReadingHistoryStorage.loadStatsForComics(context, comics)
            val continueInfo = ComicReadingHistoryStorage.loadContinueReading(context, comics)
            Triple(favorites, stats, continueInfo)
        }
        favoriteUris = loadedFavorites
        statsByUri = loadedStats
        continueReading = loadedContinue
    }

    val favoriteComics = remember(comics, favoriteUris) {
        comics.filter { it.uri.toString() in favoriteUris }
    }

    val inProgressCount = remember(statsByUri) {
        statsByUri.values.count { it.lastReadPageIndex != null }
    }

    val openThumbnails: (ComicEntry) -> Unit = { comic ->
        val intent = Intent(context, ComicThumbnailsActivity::class.java).apply {
            putExtra(ComicThumbnailsActivity.EXTRA_COMIC_URI, comic.uri.toString())
            putExtra(ComicThumbnailsActivity.EXTRA_COMIC_NAME, comic.displayName)
        }
        context.startActivity(intent)
    }

    val openContinueReader: (ContinueReadingInfo) -> Unit = { info ->
        val intent = Intent(context, ComicReaderActivity::class.java).apply {
            putExtra(ComicReaderActivity.EXTRA_COMIC_URI, info.uri.toString())
            putExtra(ComicReaderActivity.EXTRA_COMIC_NAME, info.displayName)
        }
        context.startActivity(intent)
    }

    val toggleFavorite: (ComicEntry) -> Unit = { comic ->
        favoriteUris = ComicFavoritesStorage.toggleFavorite(context, comic.uri)
    }

    if (showSettings) {
        BackHandler {
            showSettings = false
        }
        SettingsScreen(
            currentFolderName = folderName,
            currentFolderUri = folderUri,
            onChangeFolderClick = { folderPicker.launch(null) },
            onBack = { showSettings = false }
        )
        return
    }

    BackHandler(enabled = selectedTab != PanelTab.HOME) {
        libraryFolderFilter = null
        selectedTab = PanelTab.HOME
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outline
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    PanelTab.entries.forEach { tab ->
                        val isSelected = tab == selectedTab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (tab != PanelTab.LIBRARY) {
                                    libraryFolderFilter = null
                                }
                                selectedTab = tab
                            },
                            icon = {
                                when (tab) {
                                    PanelTab.HOME -> Icon(
                                        imageVector = Icons.Filled.Home,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )

                                    PanelTab.LIBRARY -> Icon(
                                        painter = painterResource(R.drawable.ic_library),
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )

                                    PanelTab.FAVORITES -> Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )

                                    PanelTab.FOLDERS -> Icon(
                                        painter = painterResource(R.drawable.ic_folder),
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                PanelTab.HOME -> HomeScreen(
                    comics = comics,
                    favoriteComics = favoriteComics,
                    favoriteUris = favoriteUris,
                    continueReading = continueReading,
                    inProgressCount = inProgressCount,
                    folderSelected = folderUri != null,
                    folderName = folderName,
                    isScanning = isScanning,
                    onContinueReadingClick = openContinueReader,
                    onComicClick = openThumbnails,
                    onToggleFavorite = toggleFavorite,
                    onOpenLibrary = {
                        libraryFolderFilter = null
                        selectedTab = PanelTab.LIBRARY
                    },
                    onOpenFavorites = { selectedTab = PanelTab.FAVORITES },
                    onOpenFolders = { selectedTab = PanelTab.FOLDERS },
                    onOpenSearch = {
                        libraryFolderFilter = null
                        selectedTab = PanelTab.LIBRARY
                    },
                    onOpenSettings = { showSettings = true },
                    onChooseFolder = { folderPicker.launch(null) }
                )

                PanelTab.LIBRARY -> ComicLibraryScreen(
                    comics = comics,
                    favoriteUris = favoriteUris,
                    statsByUri = statsByUri,
                    folderSelected = folderUri != null,
                    isScanning = isScanning,
                    initialFolderFilter = libraryFolderFilter,
                    onClearFolderFilter = { libraryFolderFilter = null },
                    onComicClick = openThumbnails,
                    onToggleFavorite = toggleFavorite,
                    onChooseFolder = { folderPicker.launch(null) }
                )

                PanelTab.FAVORITES -> FavoritesScreen(
                    favoriteComics = favoriteComics,
                    favoriteUris = favoriteUris,
                    onComicClick = openThumbnails,
                    onToggleFavorite = toggleFavorite,
                    onOpenLibrary = {
                        libraryFolderFilter = null
                        selectedTab = PanelTab.LIBRARY
                    }
                )

                PanelTab.FOLDERS -> FoldersScreen(
                    folderSelected = folderUri != null,
                    folderName = folderName,
                    folderUriString = folderUri,
                    comics = comics,
                    onChooseFolder = { folderPicker.launch(null) },
                    onOpenSubfolder = { subfolderPath ->
                        libraryFolderFilter = subfolderPath
                        selectedTab = PanelTab.LIBRARY
                    }
                )
            }
        }
    }
}

private fun scanComicsFolder(
    context: android.content.Context,
    treeUri: Uri
): FolderScanResult {
    val rootFolder = DocumentFile.fromTreeUri(context, treeUri)
    val result = mutableListOf<ComicEntry>()

    fun search(directory: DocumentFile, relativePath: String) {
        directory.listFiles().forEach { file ->
            if (file.isDirectory) {
                val childName = file.name.orEmpty()
                val nextPath = if (relativePath.isBlank()) {
                    childName
                } else if (childName.isBlank()) {
                    relativePath
                } else {
                    "$relativePath/$childName"
                }
                search(file, nextPath)
            } else {
                val fileName = file.name
                if (fileName != null && fileName.endsWith(".cbr", ignoreCase = true)) {
                    result.add(
                        ComicEntry(
                            uri = file.uri,
                            name = fileName,
                            displayName = stripCbrExtension(fileName),
                            folderPath = relativePath
                        )
                    )
                }
            }
        }
    }

    if (rootFolder != null && rootFolder.isDirectory) {
        search(rootFolder, "")
    }

    return FolderScanResult(
        folderName = rootFolder?.name,
        comics = result.sortedBy { it.displayName.lowercase() }
    )
}
