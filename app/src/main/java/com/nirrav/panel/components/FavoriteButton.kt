package com.nirrav.panel.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Independent favorite toggle button designed to be layered over cards or placed in list rows
 * without triggering parent click handlers.
 */
@Composable
fun FavoriteButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    showBackdrop: Boolean = true
) {
    val iconTint = if (isFavorite) {
        MaterialTheme.colorScheme.primary
    } else if (showBackdrop) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val buttonContent: @Composable () -> Unit = {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = if (isFavorite) {
                    Icons.Filled.Favorite
                } else {
                    Icons.Filled.FavoriteBorder
                },
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }

    if (showBackdrop) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.62f),
            modifier = modifier
        ) {
            buttonContent()
        }
    } else {
        Surface(
            color = Color.Transparent,
            modifier = modifier
        ) {
            buttonContent()
        }
    }
}
