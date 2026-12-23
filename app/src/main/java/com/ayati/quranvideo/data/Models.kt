package com.ayati.quranvideo.data

enum class TafsirSource(val id: String, val labelAr: String, val apiEdition: String?) {
    NONE("none", "بدون تفسير", null),
    MUYASSAR("muyassar", "التفسير الميسر", "ar.muyassar"),
    JALALAYN("jalalayn", "تفسير الجلالين", "ar.jalalayn")
}

enum class AyahNumberStyle(val id: String, val labelAr: String) {
    OCTAGON_MUSHAF("octagon", "علامة المصحف المثمنة"),
    ORNATE_BRACKETS("brackets", "أقواس مزخرفة ﴿١﴾"),
    SIMPLE_CIRCLE("circle", "دائرة بسيطة"),
    NONE("none", "بدون رقم")
}

enum class BackgroundType(val id: String) {
    SOLID("solid"),
    ARTWORK("artwork"),
    IMPORTED_IMAGE("imported_image"),
    IMPORTED_VIDEO("imported_video")
}

enum class AspectRatioOption(
    val id: String,
    val labelAr: String,
    val widthRatio: Int,
    val heightRatio: Int
) {
    RATIO_9_16("9:16", "٩:١٦ (ريلز / تيك توك)", 9, 16),
    RATIO_16_9("16:9", "١٦:٩ (يوتيوب)", 16, 9),
    RATIO_1_1("1:1", "١:١ (مربع)", 1, 1),
    RATIO_4_5("4:5", "٤:٥ (بوست)", 4, 5),
    CUSTOM("custom", "مخصص", 9, 16)
}

enum class ResolutionOption(val id: String, val labelAr: String, val shortSidePx: Int) {
    RES_720("720", "720p (سريع)", 720),
    RES_1080("1080", "1080p (موصى به)", 1080),
    RES_1440("1440", "1440p (فائق)", 1440)
}

enum class QualityOption(val id: String, val labelAr: String, val videoBitrateKbps: Int) {
    HIGH("high", "عالية", 6500),
    MEDIUM("medium", "متوسطة", 4000),
    LIGHT("light", "خفيفة", 2200)
}

data class SurahMeta(
    val number: Int,
    val nameArabic: String,
    val ayahCount: Int,
    val revelationType: String // "مكية" أو "مدنية"
)

data class AyahItem(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textUthmani: String,
    val tafsirText: String? = null,
    val audioPath: String? = null,
    val durationMs: Long = 0L
)

data class ReciterInfo(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val everyAyahFolder: String,
    val bitrateKbps: Int
)

data class FontOption(
    val id: String,
    val displayNameAr: String,
    val assetPath: String, // e.g. fonts/amiri_quran.ttf
    val license: String
)

data class StylePreset(
    val id: String,
    val nameAr: String,
    val fontId: String,
    val fontSizeSp: Float,
    val textColorHex: Long,
    val verticalPosition: Float, // 0.15f (top) .. 0.85f (bottom)
    val numberStyleId: String,
    val backgroundTypeId: String,
    val backgroundColorHex: Long,
    val artworkId: String,
    val tafsirSourceId: String,
    val aspectRatioId: String
)

data class AyatiSettings(
    val lastSurahNumber: Int = 112,
    val fromAyah: Int = 1,
    val toAyah: Int = 4,
    val reciterId: String = "alafasy",
    val fontId: String = "amiri_quran",
    val fontSizeSp: Float = 42f,
    val textColorHex: Long = 0xFFF4F7F5L,
    val tafsirColorHex: Long = 0xFFD4AF37L,
    val verticalPosition: Float = 0.48f,
    val numberStyleId: String = AyahNumberStyle.OCTAGON_MUSHAF.id,
    val backgroundTypeId: String = BackgroundType.ARTWORK.id,
    val backgroundColorHex: Long = 0xFF06130EL,
    val artworkId: String = "emerald_arch",
    val importedMediaUri: String? = null,
    val tafsirSourceId: String = TafsirSource.MUYASSAR.id,
    val aspectRatioId: String = AspectRatioOption.RATIO_9_16.id,
    val customWidthPx: Int = 1080,
    val customHeightPx: Int = 1920,
    val resolutionId: String = ResolutionOption.RES_1080.id,
    val fps: Int = 30,
    val qualityId: String = QualityOption.MEDIUM.id,
    val exportWithoutAudio: Boolean = false,
    val lastFileName: String = "ayati_video",
    val presets: List<StylePreset> = emptyList()
)

data class LibraryVideo(
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val createdAtMs: Long,
    val durationMs: Long
)

data class ExportDimensions(val width: Int, val height: Int) {
    val evenWidth: Int get() = if (width % 2 == 0) width else width + 1
    val evenHeight: Int get() = if (height % 2 == 0) height else height + 1
}

fun AyatiSettings.computeExportDimensions(): ExportDimensions {
    val ratio = AspectRatioOption.entries.firstOrNull { it.id == aspectRatioId }
        ?: AspectRatioOption.RATIO_9_16
    if (ratio == AspectRatioOption.CUSTOM) {
        return ExportDimensions(
            width = customWidthPx.coerceIn(360, 2160),
            height = customHeightPx.coerceIn(360, 2160)
        )
    }
    val res = ResolutionOption.entries.firstOrNull { it.id == resolutionId }
        ?: ResolutionOption.RES_1080
    val shortSide = res.shortSidePx
    return if (ratio.widthRatio <= ratio.heightRatio) {
        val h = (shortSide.toFloat() * ratio.heightRatio / ratio.widthRatio).toInt()
        ExportDimensions(shortSide, h)
    } else {
        val w = (shortSide.toFloat() * ratio.widthRatio / ratio.heightRatio).toInt()
        ExportDimensions(w, shortSide)
    }
}

fun AyatiSettings.estimateFileSizeBytes(totalDurationMs: Long): Long {
    if (totalDurationMs <= 0L) return 0L
    val quality = QualityOption.entries.firstOrNull { it.id == qualityId } ?: QualityOption.MEDIUM
    val res = ResolutionOption.entries.firstOrNull { it.id == resolutionId } ?: ResolutionOption.RES_1080
    val resScale = when (res) {
        ResolutionOption.RES_720 -> 0.55
        ResolutionOption.RES_1080 -> 1.0
        ResolutionOption.RES_1440 -> 1.65
    }
    val fpsScale = if (fps >= 60) 1.35 else 1.0
    val videoKbps = quality.videoBitrateKbps * resScale * fpsScale
    val audioKbps = if (exportWithoutAudio) 0.0 else 128.0
    val totalBytesPerSec = ((videoKbps + audioKbps) * 1000.0) / 8.0
    return (totalBytesPerSec * (totalDurationMs / 1000.0)).toLong()
}
