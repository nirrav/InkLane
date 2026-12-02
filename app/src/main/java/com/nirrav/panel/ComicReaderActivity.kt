package com.nirrav.panel

import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.github.junrar.Archive
import com.nirrav.panel.ui.theme.PanelTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ComicReaderActivity : ComponentActivity() {

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )

        val comicUri = Uri.parse(
            intent.getStringExtra("comic_uri")
        )

        val comicName = intent.getStringExtra("comic_name")
            ?: "Comic"

        setContent {
            PanelTheme {
                ComicReader(
                    comicUri = comicUri,
                    comicName = comicName,
                    onBack = {
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicReader(
    comicUri: Uri,
    comicName: String,
    onBack: () -> Unit
) {

    val context = LocalContext.current

    val preferences = remember {
        context.getSharedPreferences("panel_preferences", 0)
    }

    val comicKey = comicUri.toString().hashCode().toString()

    var pages by remember {
        mutableStateOf<List<File>>(emptyList())
    }

    var currentPage by remember {
        mutableIntStateOf(0)
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var progressReady by remember {
        mutableStateOf(false)
    }

    var bookmarks by remember {
        mutableStateOf(
            preferences.getString("bookmarks_$comicKey", "")
                ?.split(",")
                ?.filter { it.isNotEmpty() }
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet()
                ?: emptySet()
        )
    }

    var showBookmarks by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(comicUri) {

        loading = true
        error = null
        progressReady = false

        try {

            val extractedPages = withContext(Dispatchers.IO) {

                val outputFolder = File(
                    context.cacheDir,
                    "comic_${comicUri.toString().hashCode()}"
                )

                outputFolder.mkdirs()

                val inputStream = context.contentResolver
                    .openInputStream(comicUri)
                    ?: throw Exception("Cannot open comic file")

                val extractedPages = mutableListOf<File>()

                inputStream.use { input ->

                    Archive(input).use { archive ->

                        val imageHeaders = archive.fileHeaders
                            .filter { header ->

                                !header.isDirectory &&
                                        header.fileNameString
                                            .lowercase()
                                            .let { name ->

                                                name.endsWith(".jpg") ||
                                                        name.endsWith(".jpeg") ||
                                                        name.endsWith(".png") ||
                                                        name.endsWith(".webp") ||
                                                        name.endsWith(".gif")
                                            }
                            }
                            .sortedBy { header ->

                                header.fileNameString
                                    .lowercase()
                                    .replace(Regex("\\d+")) { match ->
                                        match.value.padStart(12, '0')
                                    }
                            }

                        imageHeaders.forEachIndexed { index, header ->

                            val extension = header.fileNameString
                                .substringAfterLast(".", "jpg")

                            val outputFile = File(
                                outputFolder,
                                "$index.$extension"
                            )

                            if (!outputFile.exists()) {

                                archive.getInputStream(header).use { pageInput ->

                                    outputFile.outputStream().use { output ->

                                        pageInput.copyTo(output)
                                    }
                                }
                            }

                            extractedPages.add(outputFile)
                        }
                    }
                }

                extractedPages
            }

            pages = extractedPages

            if (extractedPages.isEmpty()) {

                error = "No comic images found."

            } else {

                currentPage = preferences.getInt(
                    "last_page_$comicKey",
                    0
                ).coerceIn(0, extractedPages.lastIndex)
            }

            progressReady = true

        } catch (e: Exception) {

            error = e.message ?: "Unable to open this comic."

        } finally {

            loading = false
        }
    }

    LaunchedEffect(currentPage, comicKey, progressReady) {

        if (progressReady) {

            preferences.edit()
                .putInt("last_page_$comicKey", currentPage)
                .apply()
        }
    }

    LaunchedEffect(bookmarks, comicKey) {

        preferences.edit()
            .putString(
                "bookmarks_$comicKey",
                bookmarks.sorted().joinToString(",")
            )
            .apply()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = comicName,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    TextButton(
                        onClick = onBack
                    ) {
                        Text("Back")
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            when {

                loading -> {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            CircularProgressIndicator()

                            Spacer(
                                modifier = Modifier.height(16.dp)
                            )

                            Text("Loading comic...")
                        }
                    }
                }

                error != null -> {

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = error ?: "Unknown error"
                        )
                    }
                }

                pages.isNotEmpty() -> {

                    AsyncImage(
                        model = pages[currentPage],
                        contentDescription = "Comic page ${currentPage + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .pointerInput(currentPage, pages.size) {

                                var dragAmount = 0f

                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { _, dragDelta ->

                                        dragAmount += dragDelta
                                    },
                                    onDragEnd = {

                                        if (dragAmount < -80f) {

                                            if (currentPage < pages.lastIndex) {
                                                currentPage++
                                            }

                                        } else if (dragAmount > 80f) {

                                            if (currentPage > 0) {
                                                currentPage--
                                            }
                                        }

                                        dragAmount = 0f
                                    },
                                    onDragCancel = {
                                        dragAmount = 0f
                                    }
                                )
                            }
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Button(
                                onClick = {
                                    if (currentPage > 0) {
                                        currentPage--
                                    }
                                },
                                enabled = currentPage > 0
                            ) {
                                Text("Previous")
                            }

                            Text(
                                text = "${currentPage + 1} / ${pages.size}"
                            )

                            Button(
                                onClick = {
                                    if (currentPage < pages.lastIndex) {
                                        currentPage++
                                    }
                                },
                                enabled = currentPage < pages.lastIndex
                            ) {
                                Text("Next")
                            }
                        }

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {

                            Button(
                                onClick = {

                                    bookmarks = if (currentPage in bookmarks) {
                                        bookmarks - currentPage
                                    } else {
                                        bookmarks + currentPage
                                    }
                                }
                            ) {

                                Text(
                                    if (currentPage in bookmarks) {
                                        "Remove Bookmark"
                                    } else {
                                        "Bookmark Page"
                                    }
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    showBookmarks = true
                                }
                            ) {

                                Text(
                                    "Bookmarks (${bookmarks.size})"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBookmarks) {

        AlertDialog(
            onDismissRequest = {
                showBookmarks = false
            },
            title = {
                Text("Bookmarks")
            },
            text = {

                if (bookmarks.isEmpty()) {

                    Text("No bookmarks yet.")

                } else {

                    Column {

                        bookmarks.sorted().forEach { page ->

                            TextButton(
                                onClick = {

                                    currentPage = page
                                    showBookmarks = false
                                }
                            ) {

                                Text("Page ${page + 1}")
                            }
                        }
                    }
                }
            },
            confirmButton = {

                TextButton(
                    onClick = {
                        showBookmarks = false
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}