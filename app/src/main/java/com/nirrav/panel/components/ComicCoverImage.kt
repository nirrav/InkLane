package com.nirrav.panel.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Scale
import com.nirrav.panel.R
import com.nirrav.panel.data.ComicCoverLoader
import java.io.File

/**
 * Loads and renders a downsampled first-page comic cover asynchronously via Coil.
 */
@Composable
internal fun ComicCoverImage(
    comicUri: Uri,
    contentDescription: String,
    modifier: Modifier = Modifier,
    requestWidth: Dp = 180.dp
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val coverFile by produceState<File?>(initialValue = null, key1 = comicUri) {
        value = ComicCoverLoader.loadCover(context, comicUri)
    }

    val widthPx = remember(requestWidth, density) {
        with(density) { requestWidth.roundToPx().coerceAtLeast(1) }
    }
    val heightPx = remember(widthPx) {
        (widthPx * 1.5f).toInt().coerceAtLeast(1)
    }

    val imageRequest = remember(coverFile, widthPx, heightPx) {
        coverFile?.let { file ->
            ImageRequest.Builder(context)
                .data(file)
                .size(widthPx, heightPx)
                .scale(Scale.FIT)
                .crossfade(true)
                .build()
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_library),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(24.dp)
        )

        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
