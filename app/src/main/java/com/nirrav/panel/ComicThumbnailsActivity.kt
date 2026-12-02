package com.nirrav.panel

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.nirrav.panel.ui.theme.PanelTheme

class ComicThumbnailsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val comicUriString = intent.getStringExtra(EXTRA_COMIC_URI)
        if (comicUriString.isNullOrBlank()) {
            finish()
            return
        }

        val comicUri = Uri.parse(comicUriString)
        val comicName = intent.getStringExtra(EXTRA_COMIC_NAME) ?: "Comic"

        setContent {
            PanelTheme {
                ComicThumbnailsScreen(
                    comicUri = comicUri,
                    comicName = comicName,
                    onPageSelected = { pageIndex ->
                        val readerIntent = Intent(
                            this,
                            ComicReaderActivity::class.java
                        ).apply {
                            putExtra(ComicReaderActivity.EXTRA_COMIC_URI, comicUri.toString())
                            putExtra(ComicReaderActivity.EXTRA_COMIC_NAME, comicName)
                            putExtra(ComicReaderActivity.EXTRA_SELECTED_PAGE, pageIndex)
                        }
                        startActivity(readerIntent)
                    },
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
    }
}
