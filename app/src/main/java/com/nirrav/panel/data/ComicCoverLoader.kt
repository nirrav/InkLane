package com.nirrav.panel.data

import android.content.Context
import android.net.Uri
import com.github.junrar.Archive
import com.nirrav.panel.ComicCbrExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Asynchronously resolves and caches the first-page cover image for a `.cbr` comic.
 *
 * Reuses already-extracted page caches in `cacheDir/comic_<hash>` when present, and
 * otherwise extracts only the single first page image into `cacheDir/comic_covers`
 * with bounded concurrency so large libraries remain responsive.
 */
object ComicCoverLoader {

    private const val COVERS_DIR_NAME = "comic_covers"
    private val SUPPORTED_EXTENSIONS = listOf("jpg", "jpeg", "png", "webp", "gif")
    private val inMemoryCovers = ConcurrentHashMap<String, File>()
    private val coverMutexes = ConcurrentHashMap<String, Mutex>()
    private val archiveSemaphore = Semaphore(permits = 2)

    suspend fun loadCover(
        context: Context,
        comicUri: Uri
    ): File? = withContext(Dispatchers.IO) {
        val uriKey = comicUri.toString()
        inMemoryCovers[uriKey]?.takeIf { it.exists() }?.let { return@withContext it }

        val hash = uriKey.hashCode().toString()
        val mutex = coverMutexes.computeIfAbsent(hash) { Mutex() }

        mutex.withLock {
            inMemoryCovers[uriKey]?.takeIf { it.exists() }?.let { return@withLock it }

            readCoverFromFullExtractionCache(context, comicUri)?.let { cachedFirstPage ->
                inMemoryCovers[uriKey] = cachedFirstPage
                return@withLock cachedFirstPage
            }

            val coversDir = File(context.cacheDir, COVERS_DIR_NAME)
            val emptyMarker = File(coversDir, "cover_${hash}.none")
            if (emptyMarker.exists()) {
                return@withLock null
            }

            findExistingCoverFile(coversDir, hash)?.let { existingCover ->
                inMemoryCovers[uriKey] = existingCover
                return@withLock existingCover
            }

            archiveSemaphore.withPermit {
                findExistingCoverFile(coversDir, hash)?.let { existingCover ->
                    inMemoryCovers[uriKey] = existingCover
                    return@withPermit existingCover
                }

                extractFirstPageCover(
                    context = context,
                    comicUri = comicUri,
                    coversDir = coversDir,
                    hash = hash,
                    emptyMarker = emptyMarker
                )?.also { extractedCover ->
                    inMemoryCovers[uriKey] = extractedCover
                }
            }
        }
    }

    private fun readCoverFromFullExtractionCache(context: Context, comicUri: Uri): File? {
        val comicCacheDir = ComicCbrExtractor.cacheDirectoryFor(context, comicUri)
        val manifestFile = File(comicCacheDir, ".pages_manifest")
        if (!manifestFile.exists()) return null

        val lines = manifestFile.readLines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return null

        ComicReadingHistoryStorage.saveTotalPagesIfMissing(context, comicUri, lines.size)
        return File(comicCacheDir, lines.first()).takeIf { it.exists() }
    }

    private fun findExistingCoverFile(coversDir: File, hash: String): File? {
        if (!coversDir.exists()) return null
        return SUPPORTED_EXTENSIONS
            .asSequence()
            .map { ext -> File(coversDir, "cover_${hash}.$ext") }
            .firstOrNull { it.exists() && it.length() > 0L }
    }

    private fun extractFirstPageCover(
        context: Context,
        comicUri: Uri,
        coversDir: File,
        hash: String,
        emptyMarker: File
    ): File? {
        return try {
            coversDir.mkdirs()

            val inputStream = context.contentResolver.openInputStream(comicUri) ?: return null
            inputStream.use { input ->
                Archive(input).use { archive ->
                    val imageHeaders = archive.fileHeaders
                        .filter { header ->
                            !header.isDirectory &&
                                ComicCbrExtractor.isSupportedImageName(header.fileNameString)
                        }
                        .sortedBy { header ->
                            ComicCbrExtractor.naturalSortKey(header.fileNameString)
                        }

                    if (imageHeaders.isEmpty()) {
                        emptyMarker.writeText("")
                        return null
                    }

                    ComicReadingHistoryStorage.saveTotalPagesIfMissing(
                        context = context,
                        comicUri = comicUri,
                        totalPages = imageHeaders.size
                    )

                    val firstHeader = imageHeaders.first()
                    val extension = firstHeader.fileNameString
                        .substringAfterLast(".", "jpg")
                        .lowercase()

                    val outputFile = File(coversDir, "cover_${hash}.$extension")
                    val tempFile = File(coversDir, "cover_${hash}.$extension.tmp")

                    archive.getInputStream(firstHeader).use { pageInput ->
                        tempFile.outputStream().use { output ->
                            pageInput.copyTo(output)
                        }
                    }

                    if (!tempFile.renameTo(outputFile)) {
                        tempFile.copyTo(outputFile, overwrite = true)
                        tempFile.delete()
                    }

                    outputFile.takeIf { it.exists() && it.length() > 0L }
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
