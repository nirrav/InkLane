package com.nirrav.panel

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.nirrav.panel.ui.theme.PanelTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PanelTheme {
                ComicShelf()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicShelf() {

    val context = LocalContext.current

    val preferences = remember {
        context.getSharedPreferences("panel_preferences", 0)
    }

    var folderUri by remember {
        mutableStateOf(preferences.getString("folder_uri", null))
    }

    var comics by remember {
        mutableStateOf(listOf<DocumentFile>())
    }

    var isScanning by remember {
        mutableStateOf(false)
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

            folderUri = uri.toString()
        }
    }

    LaunchedEffect(folderUri) {

        if (folderUri != null) {

            isScanning = true

            comics = withContext(Dispatchers.IO) {

                val folder = DocumentFile.fromTreeUri(
                    context,
                    Uri.parse(folderUri)
                )

                val result = mutableListOf<DocumentFile>()

                fun search(directory: DocumentFile) {

                    directory.listFiles().forEach { file ->

                        if (file.isDirectory) {

                            search(file)

                        } else if (
                            file.name?.endsWith(
                                ".cbr",
                                ignoreCase = true
                            ) == true
                        ) {

                            result.add(file)
                        }
                    }
                }

                if (folder != null && folder.isDirectory) {
                    search(folder)
                }

                result.sortedBy {
                    it.name?.lowercase() ?: ""
                }
            }

            isScanning = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Panel")
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {

            Button(
                onClick = {
                    folderPicker.launch(null)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Choose Comics Folder")
            }

            Spacer(modifier = Modifier.height(16.dp))

            when {

                isScanning -> {

                    CircularProgressIndicator(
                        modifier = Modifier.align(
                            Alignment.CenterHorizontally
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Scanning comics...",
                        modifier = Modifier.align(
                            Alignment.CenterHorizontally
                        )
                    )
                }

                folderUri == null -> {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Choose a folder to find your comics.")
                    }
                }

                comics.isEmpty() -> {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No CBR files found.")
                    }
                }

                else -> {

                    Text(
                        text = "${comics.size} comics found",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn {

                        items(comics) { comic ->

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {

                                        val intent = Intent(
                                            context,
                                            ComicThumbnailsActivity::class.java
                                        )

                                        intent.putExtra(
                                            ComicThumbnailsActivity.EXTRA_COMIC_URI,
                                            comic.uri.toString()
                                        )

                                        intent.putExtra(
                                            ComicThumbnailsActivity.EXTRA_COMIC_NAME,
                                            comic.name ?: "Comic"
                                        )

                                        context.startActivity(intent)
                                    }
                            ) {

                                Text(
                                    text = comic.name ?: "Unknown comic",
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}