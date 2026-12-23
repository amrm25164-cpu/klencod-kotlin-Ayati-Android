package com.ayati.quranvideo.engine

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import androidx.core.content.FileProvider
import com.ayati.quranvideo.data.LibraryVideo
import java.io.File

class LibraryRepository(private val context: Context) {

    private val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }

    fun listVideos(): List<LibraryVideo> {
        val files = exportsDir.listFiles { f -> f.isFile && f.extension.equals("mp4", true) }
            ?: return emptyList()
        return files
            .sortedByDescending { it.lastModified() }
            .map { file ->
                LibraryVideo(
                    fileName = file.name,
                    filePath = file.absolutePath,
                    sizeBytes = file.length(),
                    createdAtMs = file.lastModified(),
                    durationMs = readDuration(file.absolutePath)
                )
            }
    }

    fun deleteVideo(filePath: String): Boolean =
        runCatching { File(filePath).delete() }.getOrDefault(false)

    fun shareVideo(filePath: String) {
        val file = File(filePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الفيديو").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun readDuration(path: String): Long {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(path)
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { r.release() }
        }
    }
}
