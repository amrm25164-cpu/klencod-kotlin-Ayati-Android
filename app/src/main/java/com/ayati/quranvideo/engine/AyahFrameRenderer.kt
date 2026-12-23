package com.ayati.quranvideo.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.ayati.quranvideo.data.AyahItem
import com.ayati.quranvideo.data.AyahNumberStyle
import com.ayati.quranvideo.data.AyatiCatalogs
import com.ayati.quranvideo.data.AyatiSettings
import com.ayati.quranvideo.data.BackgroundType
import com.ayati.quranvideo.data.FontManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Renders high-resolution Quran frames with native Android HarfBuzz/Skia Arabic shaping.
 * Guarantees ZERO blank frames by drawing complete opaque text directly onto each frame buffer.
 */
class AyahFrameRenderer(
    private val context: Context,
    private val fontManager: FontManager
) {

    fun renderFrame(
        width: Int,
        height: Int,
        ayah: AyahItem,
        surahNameAr: String,
        settings: AyatiSettings,
        transparentBackground: Boolean = false
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (!transparentBackground) {
            drawBackground(canvas, width, height, settings)
        } else {
            canvas.drawColor(Color.TRANSPARENT)
        }

        val scale = min(width, height) / 360f
        val horizontalPadding = (width * 0.10f).toInt()
        val contentWidth = (width - horizontalPadding * 2).coerceAtLeast(100)

        // Subtle Surah header badge at top
        drawSurahHeader(canvas, width, height, surahNameAr, scale, settings.tafsirColorHex)

        // Prepare Arabic text with optional marker
        val ayahNumStr = toArabicIndicDigits(ayah.ayahNumber)
        val displayAyah = when (AyahNumberStyle.entries.firstOrNull { it.id == settings.numberStyleId }) {
            AyahNumberStyle.ORNATE_BRACKETS -> "${ayah.textUthmani}  ﴿$ayahNumStr﴾"
            AyahNumberStyle.OCTAGON_MUSHAF,
            AyahNumberStyle.SIMPLE_CIRCLE,
            AyahNumberStyle.NONE,
            null -> ayah.textUthmani
        }

        val typeface = fontManager.getTypeface(settings.fontId)
        val ayahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = settings.textColorHex.toInt()
            textSize = settings.fontSizeSp * scale * 0.62f
            this.typeface = typeface
            setShadowLayer(6f * scale, 0f, 2f * scale, Color.argb(140, 0, 0, 0))
        }

        val ayahLayout = StaticLayout.Builder
            .obtain(displayAyah, 0, displayAyah.length, ayahPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f * scale, 1.38f)
            .setIncludePad(true)
            .build()

        // Optional Tafsir layout
        val tafsirText = ayah.tafsirText?.takeIf { it.isNotBlank() && settings.tafsirSourceId != "none" }
        val tafsirLayout = tafsirText?.let {
            val tafsirPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = settings.tafsirColorHex.toInt()
                textSize = (settings.fontSizeSp * 0.34f * scale).coerceAtLeast(11f * scale)
                this.typeface = fontManager.getTypeface("noto_naskh")
                setShadowLayer(4f * scale, 0f, 1f * scale, Color.argb(160, 0, 0, 0))
            }
            StaticLayout.Builder
                .obtain(it, 0, it.length, tafsirPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(3f * scale, 1.25f)
                .setIncludePad(true)
                .build()
        }

        val numberStyle = AyahNumberStyle.entries.firstOrNull { it.id == settings.numberStyleId }
            ?: AyahNumberStyle.OCTAGON_MUSHAF
        val markerExtraH = when (numberStyle) {
            AyahNumberStyle.OCTAGON_MUSHAF, AyahNumberStyle.SIMPLE_CIRCLE -> 34f * scale
            else -> 0f
        }
        val tafsirGap = if (tafsirLayout != null) 18f * scale else 0f
        val tafsirH = tafsirLayout?.height?.toFloat() ?: 0f

        val totalBlockH = ayahLayout.height + markerExtraH + tafsirGap + tafsirH
        val anchorY = height * settings.verticalPosition.coerceIn(0.18f, 0.82f)
        var currentY = (anchorY - totalBlockH / 2f).coerceIn(height * 0.14f, height - totalBlockH - height * 0.08f)

        // Draw Ayah Text
        canvas.save()
        canvas.translate(horizontalPadding.toFloat(), currentY)
        ayahLayout.draw(canvas)
        canvas.restore()
        currentY += ayahLayout.height

        // Draw Ayah Number Marker (Octagonal Mushaf Rub-el-Hizb or Circle)
        when (numberStyle) {
            AyahNumberStyle.OCTAGON_MUSHAF -> {
                drawOctagonMushafMarker(
                    canvas = canvas,
                    cx = width / 2f,
                    cy = currentY + 18f * scale,
                    radius = 12f * scale,
                    numberText = ayahNumStr,
                    color = settings.tafsirColorHex.toInt(),
                    strokeWidth = 1.6f * scale
                )
                currentY += markerExtraH
            }
            AyahNumberStyle.SIMPLE_CIRCLE -> {
                drawCircleMarker(
                    canvas = canvas,
                    cx = width / 2f,
                    cy = currentY + 18f * scale,
                    radius = 11f * scale,
                    numberText = ayahNumStr,
                    color = settings.tafsirColorHex.toInt(),
                    strokeWidth = 1.4f * scale
                )
                currentY += markerExtraH
            }
            else -> Unit
        }

        // Draw Inline Tafsir
        if (tafsirLayout != null) {
            currentY += tafsirGap
            canvas.save()
            canvas.translate(horizontalPadding.toFloat(), currentY)
            tafsirLayout.draw(canvas)
            canvas.restore()
        }

        return bitmap
    }

    private fun drawBackground(canvas: Canvas, width: Int, height: Int, settings: AyatiSettings) {
        val bgType = BackgroundType.entries.firstOrNull { it.id == settings.backgroundTypeId }
            ?: BackgroundType.ARTWORK

        when (bgType) {
            BackgroundType.SOLID -> {
                canvas.drawColor(settings.backgroundColorHex.toInt())
            }
            BackgroundType.IMPORTED_IMAGE -> {
                val uriStr = settings.importedMediaUri
                val decoded = uriStr?.let { loadScaledBitmap(Uri.parse(it), width, height) }
                if (decoded != null) {
                    drawCenterCrop(canvas, decoded, width, height)
                    decoded.recycle()
                    // Dark scrim for high contrast Arabic readability
                    canvas.drawColor(Color.argb(125, 0, 0, 0))
                } else {
                    drawArtwork(canvas, width, height, settings.artworkId)
                }
            }
            BackgroundType.IMPORTED_VIDEO,
            BackgroundType.ARTWORK -> {
                drawArtwork(canvas, width, height, settings.artworkId)
            }
        }
    }

    private fun drawArtwork(canvas: Canvas, width: Int, height: Int, artworkId: String) {
        val preset = AyatiCatalogs.artworks.firstOrNull { it.id == artworkId }
            ?: AyatiCatalogs.artworks.first()

        val gradPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                preset.topColor.toInt(),
                preset.bottomColor.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), gradPaint)

        // Subtle Islamic octagonal frame border (clean procedural vector art)
        val margin = min(width, height) * 0.055f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.accentColor.toInt()
            alpha = 65
            style = Paint.Style.STROKE
            strokeWidth = (min(width, height) / 480f).coerceAtLeast(1.5f)
        }
        val rect = RectF(margin, margin, width - margin, height - margin)
        canvas.drawRoundRect(rect, margin * 0.45f, margin * 0.45f, borderPaint)

        // Subtle corner octagonal medallions
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.accentColor.toInt()
            alpha = 32
            style = Paint.Style.STROKE
            strokeWidth = borderPaint.strokeWidth
        }
        val r = min(width, height) * 0.14f
        drawEightPointStar(canvas, width / 2f, height * 0.08f, r * 0.35f, starPaint)
        drawEightPointStar(canvas, width / 2f, height * 0.92f, r * 0.35f, starPaint)
    }

    private fun drawSurahHeader(
        canvas: Canvas,
        width: Int,
        height: Int,
        surahNameAr: String,
        scale: Float,
        goldHex: Long
    ) {
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldHex.toInt()
            alpha = 215
            textAlign = Paint.Align.CENTER
            textSize = 14f * scale
            typeface = fontManager.getTypeface("reem_kufi")
        }
        canvas.drawText("سُورَةُ $surahNameAr", width / 2f, height * 0.115f, headerPaint)
    }

    private fun drawOctagonMushafMarker(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        numberText: String,
        color: Int,
        strokeWidth: Float
    ) {
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(60, Color.red(color), Color.green(color), Color.blue(color))
            style = Paint.Style.FILL
        }
        // Two overlapping rotated squares = classic 8-point octagonal mushaf marker
        val path1 = squarePath(cx, cy, radius * 0.92f, 0.0)
        val path2 = squarePath(cx, cy, radius * 0.92f, PI / 4.0)
        canvas.drawPath(path1, fillPaint)
        canvas.drawPath(path2, fillPaint)
        canvas.drawPath(path1, strokePaint)
        canvas.drawPath(path2, strokePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textAlign = Paint.Align.CENTER
            textSize = radius * 0.95f
            isFakeBoldText = true
        }
        val fm = textPaint.fontMetrics
        val textY = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText(numberText, cx, textY, textPaint)
    }

    private fun drawCircleMarker(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        numberText: String,
        color: Int,
        strokeWidth: Float
    ) {
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
        }
        canvas.drawCircle(cx, cy, radius, strokePaint)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textAlign = Paint.Align.CENTER
            textSize = radius * 0.95f
        }
        val fm = textPaint.fontMetrics
        canvas.drawText(numberText, cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    private fun drawEightPointStar(canvas: Canvas, cx: Float, cy: Float, radius: Float, paint: Paint) {
        canvas.drawPath(squarePath(cx, cy, radius, 0.0), paint)
        canvas.drawPath(squarePath(cx, cy, radius, PI / 4.0), paint)
    }

    private fun squarePath(cx: Float, cy: Float, radius: Float, angleRad: Double): Path {
        val p = Path()
        for (i in 0 until 4) {
            val a = angleRad + i * (PI / 2.0)
            val x = cx + (cos(a) * radius).toFloat()
            val y = cy + (sin(a) * radius).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        return p
    }

    private fun loadScaledBitmap(uri: Uri, targetW: Int, targetH: Int): Bitmap? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val original = BitmapFactory.decodeStream(input) ?: return null
            val scale = maxOf(targetW.toFloat() / original.width, targetH.toFloat() / original.height)
            val scaledW = (original.width * scale).toInt().coerceAtLeast(1)
            val scaledH = (original.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(original, scaledW, scaledH, true)
            if (scaled != original) original.recycle()
            scaled
        }
    }.getOrNull()

    private fun drawCenterCrop(canvas: Canvas, bmp: Bitmap, targetW: Int, targetH: Int) {
        val left = ((targetW - bmp.width) / 2f)
        val top = ((targetH - bmp.height) / 2f)
        canvas.drawBitmap(bmp, left, top, null)
    }

    companion object {
        private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

        fun toArabicIndicDigits(value: Int): String =
            value.toString().map { ch ->
                if (ch in '0'..'9') ARABIC_DIGITS[ch - '0'] else ch
            }.joinToString("")
    }
}
