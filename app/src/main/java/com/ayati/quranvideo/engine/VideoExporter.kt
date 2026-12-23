package com.ayati.quranvideo.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.ayati.quranvideo.data.AyahItem
import com.ayati.quranvideo.data.AyatiSettings
import com.ayati.quranvideo.data.BackgroundType
import com.ayati.quranvideo.data.QualityOption
import com.ayati.quranvideo.data.computeExportDimensions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.io.File

sealed class ExportResult {
    data class Success(val outputFile: File, val galleryUri: Uri?) : ExportResult()
    data class Error(val messageAr: String, val technicalLog: String) : ExportResult()
}

/**
 * Real Android FFmpegKit exporter (dev.ffmpegkit-maintained:ffmpeg-kit-full:8.1.9).
 * - Uses per-ayah REAL audio durations (zero word-count estimation).
 * - Yields once per rendered frame so the 60Hz preview stays responsive.
 * - Produces H.264 + AAC inside MP4 with `-movflags +faststart` (moov atom before mdat).
 * - Tries MediaCodec hardware H.264 first (LGPL build), falling back cleanly to software encoder.
 */
class VideoExporter(
    private val context: Context,
    private val frameRenderer: AyahFrameRenderer
) {

    suspend fun exportVideo(
        ayahs: List<AyahItem>,
        surahNameAr: String,
        settings: AyatiSettings,
        onProgress: (fraction: Float, statusAr: String) -> Unit
    ): ExportResult = withContext(Dispatchers.Default) {
        if (ayahs.isEmpty()) {
            return@withContext ExportResult.Error("لا توجد آيات محددة للتصدير.", "Empty ayah list")
        }

        val missingAudio = !settings.exportWithoutAudio && ayahs.any { it.audioPath.isNullOrBlank() || it.durationMs <= 0L }
        if (missingAudio) {
            return@withContext ExportResult.Error(
                "ملفات الصوت لبعض الآيات غير جاهزة. تأكد من الاتصال بالإنترنت أو فعّل خيار التصدير بدون صوت.",
                "Missing audio path or duration"
            )
        }

        val workDir = File(context.cacheDir, "export_job_${System.currentTimeMillis()}").apply { mkdirs() }
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }

        val safeBase = settings.lastFileName
            .trim()
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .ifBlank { "ayati_video" }
        val outputFile = File(exportsDir, "${safeBase}_${System.currentTimeMillis()}.mp4")

        val dims = settings.computeExportDimensions()
        val w = dims.evenWidth
        val h = dims.evenHeight
        val fps = if (settings.fps >= 60) 60 else 30
        val quality = QualityOption.entries.firstOrNull { it.id == settings.qualityId } ?: QualityOption.MEDIUM
        val videoBitrate = "${quality.videoBitrateKbps}k"

        val useVideoBg = settings.backgroundTypeId == BackgroundType.IMPORTED_VIDEO.id &&
            !settings.importedMediaUri.isNullOrBlank()

        try {
            // 1. Render one opaque PNG frame per ayah (yields once per frame to prevent UI jank)
            val pngFiles = mutableListOf<Pair<File, Long>>()
            ayahs.forEachIndexed { index, ayah ->
                onProgress(
                    0.05f + 0.35f * (index.toFloat() / ayahs.size),
                    "جاري تجهيز إطار الآية ${ayah.ayahNumber} من ${ayahs.last().ayahNumber}..."
                )
                val bmp = frameRenderer.renderFrame(
                    width = w,
                    height = h,
                    ayah = ayah,
                    surahNameAr = surahNameAr,
                    settings = settings,
                    transparentBackground = useVideoBg
                )
                val pngFile = File(workDir, "frame_${index.toString().padStart(4, '0')}.png")
                pngFile.outputStream().use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                bmp.recycle()

                val durationMs = if (ayah.durationMs > 0L) ayah.durationMs else 4000L
                pngFiles.add(pngFile to durationMs)

                // Yield once per frame so UI keeps rendering smoothly at 60Hz
                yield()
            }

            // 2. Write FFmpeg concat list for video frames (repeat last entry per FFmpeg spec)
            val videoConcatFile = File(workDir, "video_concat.txt")
            videoConcatFile.bufferedWriter().use { writer ->
                pngFiles.forEach { (file, durMs) ->
                    val sec = "%.6f".format(durMs / 1000.0)
                    writer.write("file '${escapeConcatPath(file.absolutePath)}'\n")
                    writer.write("duration $sec\n")
                }
                writer.write("file '${escapeConcatPath(pngFiles.last().first.absolutePath)}'\n")
            }

            // 3. Optional audio concat list
            val audioConcatFile = if (!settings.exportWithoutAudio) {
                File(workDir, "audio_concat.txt").also { af ->
                    af.bufferedWriter().use { writer ->
                        ayahs.forEach { ayah ->
                            val ap = ayah.audioPath ?: return@forEach
                            writer.write("file '${escapeConcatPath(ap)}'\n")
                        }
                    }
                }
            } else {
                null
            }

            val totalDurationSec = ayahs.sumOf { if (it.durationMs > 0L) it.durationMs else 4000L } / 1000.0

            // 4. Optional imported video background copy to cache for FFmpeg access
            val localBgVideo = if (useVideoBg) {
                copyUriToTemp(Uri.parse(settings.importedMediaUri!!), File(workDir, "bg_input.mp4"))
            } else {
                null
            }

            onProgress(0.50f, "جاري ترميز الفيديو عبر FFmpeg...")

            // Try MediaCodec HW H.264 first (LGPL ffmpeg-kit-full), then mpeg4/libopenh264 fallback
            val encodersToTry = listOf("h264_mediacodec", "libopenh264", "mpeg4")
            var lastLog = ""
            var encodedOk = false

            for (encoder in encodersToTry) {
                if (outputFile.exists()) outputFile.delete()

                val cmd = buildFfmpegCommand(
                    videoConcatPath = videoConcatFile.absolutePath,
                    audioConcatPath = audioConcatFile?.absolutePath,
                    bgVideoPath = localBgVideo?.absolutePath,
                    outputPath = outputFile.absolutePath,
                    width = w,
                    height = h,
                    fps = fps,
                    videoBitrate = videoBitrate,
                    encoder = encoder,
                    totalDurationSec = totalDurationSec
                )

                val session = FFmpegKit.execute(cmd)
                lastLog = session.output ?: ""
                if (ReturnCode.isSuccess(session.returnCode) && outputFile.exists() && outputFile.length() > 2048L) {
                    encodedOk = true
                    break
                }
                yield()
            }

            if (!encodedOk) {
                return@withContext ExportResult.Error(
                    "فشل تصدير الفيديو عبر محرك FFmpeg على هذا الجهاز. جرب تقليل الدقة إلى 720p أو الجودة إلى متوسطة.",
                    lastLog.takeLast(1200)
                )
            }

            onProgress(0.95f, "جاري حفظ الفيديو في المعرض...")
            val galleryUri = runCatching { saveToMediaStore(outputFile, "$safeBase.mp4") }.getOrNull()
            onProgress(1f, "تم التصدير بنجاح")
            ExportResult.Success(outputFile, galleryUri)
        } catch (e: Exception) {
            ExportResult.Error(
                "حدث خطأ غير متوقع أثناء التصدير: ${e.message ?: "خطأ غير معروف"}",
                e.stackTraceToString().take(1000)
            )
        } finally {
            runCatching { workDir.deleteRecursively() }
        }
    }

    private fun buildFfmpegCommand(
        videoConcatPath: String,
        audioConcatPath: String?,
        bgVideoPath: String?,
        outputPath: String,
        width: Int,
        height: Int,
        fps: Int,
        videoBitrate: String,
        encoder: String,
        totalDurationSec: Double
    ): String {
        val sb = StringBuilder("-y ")
        val durArg = "%.3f".format(totalDurationSec)

        if (bgVideoPath != null) {
            sb.append("-stream_loop -1 -i \"$bgVideoPath\" ")
            sb.append("-f concat -safe 0 -i \"$videoConcatPath\" ")
            if (audioConcatPath != null) {
                sb.append("-f concat -safe 0 -i \"$audioConcatPath\" ")
            }
            sb.append(
                "-filter_complex \"[0:v]scale=${width}:${height}:force_original_aspect_ratio=increase," +
                    "crop=${width}:${height},colorchannelmixer=aa=1.0,eq=brightness=-0.18[bg];" +
                    "[bg][1:v]overlay=0:0:shortest=0[v]\" "
            )
            sb.append("-map \"[v]\" ")
            if (audioConcatPath != null) sb.append("-map 2:a ")
        } else {
            sb.append("-f concat -safe 0 -i \"$videoConcatPath\" ")
            if (audioConcatPath != null) {
                sb.append("-f concat -safe 0 -i \"$audioConcatPath\" ")
            }
        }

        sb.append("-t $durArg -r $fps -c:v $encoder -b:v $videoBitrate -pix_fmt yuv420p ")

        if (audioConcatPath != null) {
            sb.append("-c:a aac -b:a 128k -ar 44100 -shortest ")
        } else {
            sb.append("-an ")
        }

        // Critical: moov atom before mdat for instant streaming on TikTok / Reels / Shorts
        sb.append("-movflags +faststart \"$outputPath\"")
        return sb.toString()
    }

    private fun copyUriToTemp(uri: Uri, target: File): File? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        if (target.exists() && target.length() > 0L) target else null
    }.getOrNull()

    private fun saveToMediaStore(sourceFile: File, displayName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Ayati")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            sourceFile.inputStream().use { input -> input.copyTo(out) }
        }
        values.clear()
        values.put(MediaStore.Video.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return uri
    }

    private fun escapeConcatPath(path: String): String =
        path.replace("'", "'\\''")
}
