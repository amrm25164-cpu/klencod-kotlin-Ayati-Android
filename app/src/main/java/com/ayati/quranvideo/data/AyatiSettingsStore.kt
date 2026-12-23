package com.ayati.quranvideo.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single persistent storage key that survives every future APK upgrade.
 * Includes automatic migration from any legacy key without blocking startup.
 */
class AyatiSettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

    fun load(): AyatiSettings {
        val raw = prefs.getString(PRIMARY_KEY, null) ?: migrateLegacyKey()
        if (raw.isNullOrBlank()) {
            return AyatiSettings(presets = AyatiCatalogs.defaultPresets)
        }
        return runCatching { fromJson(JSONObject(raw)) }
            .getOrElse { AyatiSettings(presets = AyatiCatalogs.defaultPresets) }
    }

    fun save(settings: AyatiSettings) {
        val json = toJson(settings).toString()
        prefs.edit().putString(PRIMARY_KEY, json).apply()
    }

    private fun migrateLegacyKey(): String? {
        for (legacyKey in LEGACY_KEYS) {
            val found = prefs.getString(legacyKey, null)
            if (!found.isNullOrBlank()) {
                prefs.edit().putString(PRIMARY_KEY, found).apply()
                return found
            }
        }
        return null
    }

    private fun toJson(s: AyatiSettings): JSONObject = JSONObject().apply {
        put("schemaVersion", SCHEMA_VERSION)
        put("lastSurahNumber", s.lastSurahNumber)
        put("fromAyah", s.fromAyah)
        put("toAyah", s.toAyah)
        put("reciterId", s.reciterId)
        put("fontId", s.fontId)
        put("fontSizeSp", s.fontSizeSp.toDouble())
        put("textColorHex", s.textColorHex)
        put("tafsirColorHex", s.tafsirColorHex)
        put("verticalPosition", s.verticalPosition.toDouble())
        put("numberStyleId", s.numberStyleId)
        put("backgroundTypeId", s.backgroundTypeId)
        put("backgroundColorHex", s.backgroundColorHex)
        put("artworkId", s.artworkId)
        put("importedMediaUri", s.importedMediaUri ?: JSONObject.NULL)
        put("tafsirSourceId", s.tafsirSourceId)
        put("aspectRatioId", s.aspectRatioId)
        put("customWidthPx", s.customWidthPx)
        put("customHeightPx", s.customHeightPx)
        put("resolutionId", s.resolutionId)
        put("fps", s.fps)
        put("qualityId", s.qualityId)
        put("exportWithoutAudio", s.exportWithoutAudio)
        put("lastFileName", s.lastFileName)
        put("presets", JSONArray().apply {
            s.presets.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("nameAr", p.nameAr)
                    put("fontId", p.fontId)
                    put("fontSizeSp", p.fontSizeSp.toDouble())
                    put("textColorHex", p.textColorHex)
                    put("verticalPosition", p.verticalPosition.toDouble())
                    put("numberStyleId", p.numberStyleId)
                    put("backgroundTypeId", p.backgroundTypeId)
                    put("backgroundColorHex", p.backgroundColorHex)
                    put("artworkId", p.artworkId)
                    put("tafsirSourceId", p.tafsirSourceId)
                    put("aspectRatioId", p.aspectRatioId)
                })
            }
        })
    }

    private fun fromJson(o: JSONObject): AyatiSettings {
        val presetsArr = o.optJSONArray("presets")
        val presets = if (presetsArr != null) {
            buildList {
                for (i in 0 until presetsArr.length()) {
                    val p = presetsArr.optJSONObject(i) ?: continue
                    add(
                        StylePreset(
                            id = p.optString("id", "preset_$i"),
                            nameAr = p.optString("nameAr", "قالب"),
                            fontId = p.optString("fontId", "amiri_quran"),
                            fontSizeSp = p.optDouble("fontSizeSp", 42.0).toFloat(),
                            textColorHex = p.optLong("textColorHex", 0xFFF4F7F5L),
                            verticalPosition = p.optDouble("verticalPosition", 0.48).toFloat(),
                            numberStyleId = p.optString("numberStyleId", AyahNumberStyle.OCTAGON_MUSHAF.id),
                            backgroundTypeId = p.optString("backgroundTypeId", BackgroundType.ARTWORK.id),
                            backgroundColorHex = p.optLong("backgroundColorHex", 0xFF06130EL),
                            artworkId = p.optString("artworkId", "emerald_arch"),
                            tafsirSourceId = p.optString("tafsirSourceId", TafsirSource.MUYASSAR.id),
                            aspectRatioId = p.optString("aspectRatioId", AspectRatioOption.RATIO_9_16.id)
                        )
                    )
                }
            }
        } else {
            AyatiCatalogs.defaultPresets
        }

        return AyatiSettings(
            lastSurahNumber = o.optInt("lastSurahNumber", 112).coerceIn(1, 114),
            fromAyah = o.optInt("fromAyah", 1).coerceAtLeast(1),
            toAyah = o.optInt("toAyah", 4).coerceAtLeast(1),
            reciterId = o.optString("reciterId", "alafasy"),
            fontId = o.optString("fontId", "amiri_quran"),
            fontSizeSp = o.optDouble("fontSizeSp", 42.0).toFloat().coerceIn(24f, 76f),
            textColorHex = o.optLong("textColorHex", 0xFFF4F7F5L),
            tafsirColorHex = o.optLong("tafsirColorHex", 0xFFD4AF37L),
            verticalPosition = o.optDouble("verticalPosition", 0.48).toFloat().coerceIn(0.18f, 0.82f),
            numberStyleId = o.optString("numberStyleId", AyahNumberStyle.OCTAGON_MUSHAF.id),
            backgroundTypeId = o.optString("backgroundTypeId", BackgroundType.ARTWORK.id),
            backgroundColorHex = o.optLong("backgroundColorHex", 0xFF06130EL),
            artworkId = o.optString("artworkId", "emerald_arch"),
            importedMediaUri = if (o.isNull("importedMediaUri")) null else o.optString("importedMediaUri"),
            tafsirSourceId = o.optString("tafsirSourceId", TafsirSource.MUYASSAR.id),
            aspectRatioId = o.optString("aspectRatioId", AspectRatioOption.RATIO_9_16.id),
            customWidthPx = o.optInt("customWidthPx", 1080),
            customHeightPx = o.optInt("customHeightPx", 1920),
            resolutionId = o.optString("resolutionId", ResolutionOption.RES_1080.id),
            fps = if (o.optInt("fps", 30) >= 60) 60 else 30,
            qualityId = o.optString("qualityId", QualityOption.MEDIUM.id),
            exportWithoutAudio = o.optBoolean("exportWithoutAudio", false),
            lastFileName = o.optString("lastFileName", "ayati_video"),
            presets = presets.ifEmpty { AyatiCatalogs.defaultPresets }
        )
    }

    companion object {
        private const val PREFS_FILE = "ayati_storage"
        const val PRIMARY_KEY = "ayati_settings_v1"
        private const val SCHEMA_VERSION = 1
        private val LEGACY_KEYS = listOf("ayati_settings", "ayati_prefs_json", "settings")
    }
}
