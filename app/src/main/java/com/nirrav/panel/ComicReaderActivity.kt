package com.nirrav.panel

import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.nirrav.panel.data.ComicReadingHistoryStorage
import com.nirrav.panel.ui.theme.PanelTheme
import kotlinx.coroutines.CancellationException
import java.io.File
import kotlin.math.abs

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

        val comicUriString = intent.getStringExtra(EXTRA_COMIC_URI)
        if (comicUriString.isNullOrBlank()) {
            finish()
            return
        }

        val comicUri = Uri.parse(comicUriString)

        val comicName = intent.getStringExtra(EXTRA_COMIC_NAME)
            ?: "Comic"

        val selectedPage = if (savedInstanceState == null) {
            intent.getIntExtra(EXTRA_SELECTED_PAGE, -1).takeIf { it >= 0 }
        } else {
            null
        }

        setContent {
            PanelTheme {
                ComicReader(
                    comicUri = comicUri,
                    comicName = comicName,
                    initialPage = selectedPage,
                    onBack = {
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_COMIC_URI = "comic_uri"
        const val EXTRA_COMIC_NAME = "comic_name"
        const val EXTRA_SELECTED_PAGE = "selected_page"
    }
}

@Composable
fun ComicReader(
    comicUri: Uri,
    comicName: String,
    initialPage: Int? = null,
    onBack: () -> Unit
) {

    val context = LocalContext.current

    val preferences = remember {
        context.getSharedPreferences("panel_preferences", 0)
    }

    val comicKey = ComicBookmarkStorage.comicKey(comicUri)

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
            ComicBookmarkStorage.loadBookmarks(context, comicUri)
        )
    }

    var showBookmarks by remember {
        mutableStateOf(false)
    }

    var controlsVisible by remember {
        mutableStateOf(true)
    }

    var scale by remember {
        mutableFloatStateOf(1f)
    }

    var offset by remember {
        mutableStateOf(Offset.Zero)
    }

    LaunchedEffect(comicUri, initialPage) {

        loading = true
        error = null
        progressReady = false

        try {

            val extractedPages = ComicCbrExtractor.extractPages(
                context = context,
                comicUri = comicUri
            )

            pages = extractedPages

            if (extractedPages.isEmpty()) {

                error = "No comic images found."

            } else {

                currentPage = (initialPage ?: preferences.getInt(
                    "last_page_$comicKey",
                    0
                )).coerceIn(0, extractedPages.lastIndex)

                progressReady = true
            }

        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {

            error = e.message ?: "Unable to open this comic."

        } finally {

            loading = false
        }
    }

    LaunchedEffect(currentPage) {
        scale = 1f
        offset = Offset.Zero
    }

    LaunchedEffect(currentPage, comicKey, progressReady, pages.size) {

        if (progressReady && pages.isNotEmpty()) {

            ComicReadingHistoryStorage.recordProgress(
                context = context,
                comicUri = comicUri,
                comicName = comicName,
                currentPageIndex = currentPage,
                totalPages = pages.size
            )
        }
    }

    LaunchedEffect(bookmarks, comicKey) {

        ComicBookmarkStorage.saveBookmarks(
            context = context,
            comicUri = comicUri,
            bookmarks = bookmarks
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {

        when {

            loading -> {

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {

                    CircularProgressIndicator(
                        color = Color.White
                    )
                }
            }

            error != null -> {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {

                    Text(
                        text = error ?: "Unknown error",
                        color = Color.White
                    )

                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                    Button(
                        onClick = onBack
                    ) {
                        Text("Back")
                    }
                }
            }

            pages.isNotEmpty() -> {

                val imageRequest = remember(pages[currentPage]) {
                    ImageRequest.Builder(context)
                        .data(pages[currentPage])
                        .size(Size.ORIGINAL)
                        .allowHardware(false)
                        .build()
                }

                AsyncImage(
                    model = imageRequest,
                    contentDescription = "Comic page ${currentPage + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                        .pointerInput(currentPage, pages.size) {

                            var swipeDistance = 0f
                            var pageChangedBySwipe = false

                            detectTransformGestures { centroid, pan, zoom, _ ->

                                val oldScale = scale
                                val newScale = (oldScale * zoom)
                                    .coerceIn(1f, 5f)

                                // Page swipes are allowed only at the fully zoomed-out scale.
                                if (
                                    scale == 1f &&
                                    newScale == 1f &&
                                    zoom == 1f &&
                                    !pageChangedBySwipe
                                ) {
                                    swipeDistance += pan.x

                                    // Require a clear horizontal swipe, not a vertical page movement.
                                    if (abs(swipeDistance) > 80f &&
                                        abs(swipeDistance) > abs(pan.y) * 1.5f
                                    ) {
                                        if (swipeDistance < 0f &&
                                            currentPage < pages.lastIndex
                                        ) {
                                            currentPage++
                                            pageChangedBySwipe = true
                                        } else if (swipeDistance > 0f &&
                                            currentPage > 0
                                        ) {
                                            currentPage--
                                            pageChangedBySwipe = true
                                        }
                                    }
                                } else if (newScale > 1f || oldScale > 1f) {

                                    val center = Offset(
                                        size.width / 2f,
                                        size.height / 2f
                                    )

                                    val focalPoint = centroid - center

                                    offset = (
                                            (offset + focalPoint) *
                                                    (newScale / oldScale) -
                                                    focalPoint +
                                                    (pan * 2.5f)
                                            )

                                    scale = newScale

                                    if (scale <= 1f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        val maxX =
                                            size.width * (scale - 1f) / 2f

                                        val maxY =
                                            size.height * (scale - 1f) / 2f

                                        offset = Offset(
                                            offset.x.coerceIn(-maxX, maxX),
                                            offset.y.coerceIn(-maxY, maxY)
                                        )
                                    }
                                }
                            }
                        }
                        .pointerInput(currentPage) {

                            detectTapGestures(
                                onTap = {
                                    controlsVisible = !controlsVisible
                                },
                                onDoubleTap = { tapPosition ->

                                    if (scale > 1f) {

                                        scale = 1f
                                        offset = Offset.Zero

                                    } else {

                                        scale = 2.5f

                                        val center = Offset(
                                            size.width / 2f,
                                            size.height / 2f
                                        )

                                        offset = Offset(
                                            (center.x - tapPosition.x) * 1.5f,
                                            (center.y - tapPosition.y) * 1.5f
                                        )
                                    }
                                }
                            )
                        }
                )

                if (controlsVisible) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(
                                horizontal = 12.dp,
                                vertical = 8.dp
                            )
                    ) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            TextButton(
                                onClick = onBack
                            ) {
                                Text(
                                    "Back",
                                    color = Color.White
                                )
                            }

                            Text(
                                text = comicName,
                                color = Color.White,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )

                            TextButton(
                                onClick = {
                                    controlsVisible = false
                                }
                            ) {
                                Text(
                                    "Hide",
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(Color.Black.copy(alpha = 0.75f))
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
                                text = "${currentPage + 1} / ${pages.size}",
                                color = Color.White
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

                            OutlinedButton(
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

                        if (scale > 1f) {

                            Text(
                                text = "Zoom: ${(scale * 100).toInt()}%",
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(top = 6.dp)
                            )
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
                                    controlsVisible = true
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