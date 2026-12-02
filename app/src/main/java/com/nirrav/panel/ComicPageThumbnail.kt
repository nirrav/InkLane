package com.nirrav.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import coil.size.Scale

private val BOOKMARK_ACTIVE_TINT = Color(0xFFFFD54F)

/**
 * Reusable comic page thumbnail card that loads a downsampled thumbnail asynchronously
 * via Coil, displays its 1-based page number, and renders an independent bookmark button
 * in the top-right corner.
 *
 * Accepts a [Modifier], [onClick], and [onBookmarkClick] cleanly so additional touch
 * interactions can be layered on later without modifying the component itself.
 */
@Composable
fun ComicPageThumbnail(
    pageImage: Any?,
    pageNumber: Int,
    isBookmarked: Boolean,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnailMaxWidth: Dp = 200.dp
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val cardShape = RoundedCornerShape(8.dp)

    val thumbnailWidthPx = remember(thumbnailMaxWidth, density) {
        with(density) { thumbnailMaxWidth.roundToPx().coerceAtLeast(1) }
    }
    val thumbnailHeightPx = remember(thumbnailWidthPx) {
        (thumbnailWidthPx * 1.5f).toInt().coerceAtLeast(1)
    }

    val imageRequest = remember(pageImage, thumbnailWidthPx, thumbnailHeightPx) {
        pageImage?.let { source ->
            ImageRequest.Builder(context)
                .data(source)
                .size(thumbnailWidthPx, thumbnailHeightPx)
                .scale(Scale.FIT)
                .crossfade(true)
                .build()
        }
    }

    var imageState by remember(imageRequest) {
        mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
    }

    Card(
        shape = cardShape,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .clickable(onClick = onClick)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (imageRequest == null) {
                        ThumbnailUnavailablePlaceholder()
                    } else {
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = "Page $pageNumber",
                            contentScale = ContentScale.Fit,
                            onState = { state ->
                                imageState = state
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        when (imageState) {
                            is AsyncImagePainter.State.Empty,
                            is AsyncImagePainter.State.Loading -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            }

                            is AsyncImagePainter.State.Error -> {
                                ThumbnailUnavailablePlaceholder()
                            }

                            is AsyncImagePainter.State.Success -> Unit
                        }
                    }
                }

                Text(
                    text = "Page $pageNumber",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.6f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                IconButton(
                    onClick = onBookmarkClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            if (isBookmarked) {
                                R.drawable.ic_bookmark_filled
                            } else {
                                R.drawable.ic_bookmark_outline
                            }
                        ),
                        contentDescription = if (isBookmarked) {
                            "Remove bookmark for page $pageNumber"
                        } else {
                            "Bookmark page $pageNumber"
                        },
                        tint = if (isBookmarked) {
                            BOOKMARK_ACTIVE_TINT
                        } else {
                            Color.White
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ThumbnailUnavailablePlaceholder() {
    Text(
        text = "Page\nunavailable",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(8.dp)
    )
}
