package com.ayati.quranvideo.data

import android.content.Context
import android.media.MediaMetadataRetriever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Serves one MP3 per ayah from EveryAyah.com (or bundled offline assets/audio/ for Juz Amma).
 * Each ayah's start and end timestamps come STRICTLY from the real MP3 duration measured via
 * MediaMetadataRetriever — never estimated from word count.
 */
class AudioRepository(private val context: Context) {

    private val cacheRoot = File(context.filesDir, "audio_cache").apply { mkdirs() }

    suspend fun resolveAyahAudio(
        reciter: ReciterInfo,
        surahNumber: Int,
        ayahNumber: Int
    ): Pair<String, Long>? = withContext(Dispatchers.IO) {
        val surahStr = surahNumber.toString().padStart(3, '0')
        val ayahStr = ayahNumber.toString().padStart(3, '0')
        val fileName = "$surahStr$ayahStr.mp3"

        val localDir = File(cacheRoot, reciter.everyAyahFolder).apply { mkdirs() }
        val localFile = File(localDir, fileName)

        // 1. Existing cached file
        if (localFile.exists() && localFile.length() > 1024L) {
            val dur = readExactDurationMs(localFile.absolutePath)
            if (dur > 0L) return@withContext localFile.absolutePath to dur
        }

        // 2. Bundled offline asset (e.g. Juz Amma MP3s copied by scripts/fetch_assets.py)
        val assetPath = "audio/${reciter.everyAyahFolder}/$fileName"
        val copiedFromAsset = runCatching {
            context.assets.open(assetPath).use { input ->
                localFile.outputStream().use { output -> input.copyTo(output) }
            }
            true
        }.getOrDefault(false)

        if (copiedFromAsset && localFile.length() > 1024L) {
            val dur = readExactDurationMs(localFile.absolutePath)
            if (dur > 0L) return@withContext localFile.absolutePath to dur
        }

        // 3. Download per-ayah MP3 from EveryAyah.com with timeout
        val url = "https://everyayah.com/data/${reciter.everyAyahFolder}/$fileName"
        val downloaded = downloadFile(url, localFile, timeoutMs = 15_000)
        if (downloaded && localFile.length() > 1024L) {
            val dur = readExactDurationMs(localFile.absolutePath)
            if (dur > 0L) return@withContext localFile.absolutePath to dur
        }

        null
    }

    fun readExactDurationMs(filePath: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun downloadFile(urlStr: String, target: File, timeoutMs: Int): Boolean {
        val tmp = File(target.parentFile, "${target.name}.part")
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            requestMethod = "GET"
        }
        return try {
            if (conn.responseCode !in 200..299) return false
            conn.inputStream.use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            if (tmp.length() > 1024L) {
                tmp.renameTo(target)
            } else {
                tmp.delete()
                false
            }
        } catch (_: Exception) {
            tmp.delete()
            false
        } finally {
            conn.disconnect()
        }
    }
}
