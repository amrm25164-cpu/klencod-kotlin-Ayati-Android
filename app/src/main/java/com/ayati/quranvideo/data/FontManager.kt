package com.ayati.quranvideo.data

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads open-license Arabic fonts bundled in assets/fonts/.
 * Falls back safely to system serif if a font file has not been fetched yet.
 * Native Android Typeface uses HarfBuzz shaping for accurate Uthmani diacritics.
 */
class FontManager(private val context: Context) {

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()

    fun getTypeface(fontId: String): Typeface {
        typefaceCache[fontId]?.let { return it }
        val option = AyatiCatalogs.fontById(fontId)
        val loaded = runCatching {
            Typeface.createFromAsset(context.assets, option.assetPath)
        }.getOrElse {
            Typeface.SERIF
        }
        typefaceCache[fontId] = loaded
        return loaded
    }

    fun getFontFamily(fontId: String): FontFamily =
        FontFamily(getTypeface(fontId))

    fun isBundled(fontId: String): Boolean {
        val option = AyatiCatalogs.fontById(fontId)
        return runCatching {
            context.assets.open(option.assetPath).use { true }
        }.getOrDefault(false)
    }
}
