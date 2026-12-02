package com.nirrav.panel

import android.content.Context
import android.net.Uri
import com.github.junrar.Archive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Extracts and caches comic pages from local `.cbr` archives using Junrar.
 *
 * Extracted pages are stored under the app cache directory so subsequent opens
 * (such as moving from the thumbnail grid to the reader) reuse cached files
 * without re-reading or re-extracting the archive.
 */
object ComicCbrExtractor {

    private const val MANIFEST_FILE_NAME = ".pages_manifest"
    private val NUMBER_REGEX = Regex("\\d+")
    private val SUPPORTED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif")
    private val extractionMutexes = ConcurrentHashMap<String, Mutex>()

    suspend fun extractPages(
        context: Context,
        comicUri: Uri
    ): List<File> = withContext(Dispatchers.IO) {
        val outputFolder = cacheDirectoryFor(context, comicUri)
        val mutex = extractionMutexes.computeIfAbsent(outputFolder.absolutePath) { Mutex() }

        mutex.withLock {
            readCachedPages(outputFolder)?.let { cachedPages ->
                return@withLock cachedPages
            }

            outputFolder.mkdirs()

            val inputStream = context.contentResolver
                .openInputStream(comicUri)
                ?: throw Exception("Cannot open comic file")

            val extractedPages = mutableListOf<File>()

            inputStream.use { input ->
                Archive(input).use { archive ->
                    val imageHeaders = archive.fileHeaders
                        .filter { header ->
                            !header.isDirectory && isSupportedImageName(header.fileNameString)
                        }
                        .sortedBy { header ->
                            naturalSortKey(header.fileNameString)
                        }

                    imageHeaders.forEachIndexed { index, header ->
                        val extension = header.fileNameString
                            .substringAfterLast(".", "jpg")

                        val outputFile = File(
                            outputFolder,
                            "$index.$extension"
                        )

                        if (!outputFile.exists()) {
                            val tempFile = File(
                                outputFolder,
                                "$index.$extension.tmp"
                            )
                            archive.getInputStream(header).use { pageInput ->
                                tempFile.outputStream().use { output ->
                                    pageInput.copyTo(output)
                                }
                            }
                            if (!tempFile.renameTo(outputFile)) {
                                tempFile.copyTo(outputFile, overwrite = true)
                                tempFile.delete()
                            }
                        }

                        extractedPages.add(outputFile)
                    }
                }
            }

            if (extractedPages.isNotEmpty()) {
                writeManifest(outputFolder, extractedPages)
            }

            extractedPages
        }
    }

    internal fun cacheDirectoryFor(context: Context, comicUri: Uri): File {
        return File(
            context.cacheDir,
            "comic_${comicUri.toString().hashCode()}"
        )
    }

    internal fun isSupportedImageName(fileName: String): Boolean {
        val extension = fileName.substringAfterLast(".", "").lowercase()
        return extension in SUPPORTED_EXTENSIONS
    }

    internal fun naturalSortKey(fileName: String): String {
        return fileName
            .lowercase()
            .replace(NUMBER_REGEX) { match ->
                match.value.padStart(12, '0')
            }
    }

    private fun readCachedPages(outputFolder: File): List<File>? {
        val manifestFile = File(outputFolder, MANIFEST_FILE_NAME)
        if (!manifestFile.exists()) {
            return null
        }

        val pageFiles = manifestFile.readLines()
            .filter { it.isNotBlank() }
            .map { fileName -> File(outputFolder, fileName) }

        return pageFiles.takeIf { files ->
            files.isNotEmpty() && files.all { it.exists() }
        }
    }

    private fun writeManifest(outputFolder: File, pages: List<File>) {
        val manifestFile = File(outputFolder, MANIFEST_FILE_NAME)
        val tempManifest = File(outputFolder, "$MANIFEST_FILE_NAME.tmp")
        tempManifest.writeText(pages.joinToString("\n") { it.name })
        if (!tempManifest.renameTo(manifestFile)) {
            tempManifest.copyTo(manifestFile, overwrite = true)
            tempManifest.delete()
        }
    }
}
