package com.ayati.quranvideo.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

sealed class QuranLoadResult<out T> {
    data class Success<T>(val data: T, val fromOfflineBundle: Boolean) : QuranLoadResult<T>()
    data class Error(val messageAr: String) : QuranLoadResult<Nothing>()
}

/**
 * Loads ONLY verified KFGQPC Uthmani Hafs text and published Tafsir (Muyassar / Jalalayn).
 * Priority:
 *  1. Bundled offline Juz Amma (surahs 78..114) in assets/quran/
 *  2. On-device cache in filesDir/quran_cache/
 *  3. api.alquran.cloud with strict timeout (never blocks startup)
 * Never invents, types, or paraphrases an ayah.
 */
class QuranRepository(private val context: Context) {

    private val cacheDir = File(context.filesDir, "quran_cache").apply { mkdirs() }
    private var bundledJuzAmma: JSONObject? = null
    private var bundledMuyassar: JSONObject? = null
    private var bundledJalalayn: JSONObject? = null

    suspend fun loadAyahRange(
        surahNumber: Int,
        fromAyah: Int,
        toAyah: Int,
        tafsirSource: TafsirSource
    ): QuranLoadResult<List<AyahItem>> = withContext(Dispatchers.IO) {
        val uthmaniRes = loadSurahEdition(surahNumber, "quran-uthmani", isTafsir = false)
        if (uthmaniRes is QuranLoadResult.Error) {
            return@withContext uthmaniRes
        }
        val uthmaniSuccess = uthmaniRes as QuranLoadResult.Success
        val tafsirMap: Map<Int, String> = if (tafsirSource.apiEdition != null) {
            when (val tRes = loadSurahEdition(surahNumber, tafsirSource.apiEdition, isTafsir = true)) {
                is QuranLoadResult.Success -> tRes.data
                is QuranLoadResult.Error -> emptyMap()
            }
        } else {
            emptyMap()
        }

        val items = (fromAyah..toAyah).mapNotNull { num ->
            val text = uthmaniSuccess.data[num] ?: return@mapNotNull null
            AyahItem(
                surahNumber = surahNumber,
                ayahNumber = num,
                textUthmani = text,
                tafsirText = tafsirMap[num]
            )
        }

        if (items.isEmpty()) {
            QuranLoadResult.Error("تعذّر العثور على الآيات المطلوبة. تأكد من الاتصال بالإنترنت أو من وجود ملفات جزء عم المدمجة.")
        } else {
            QuranLoadResult.Success(items, uthmaniSuccess.fromOfflineBundle)
        }
    }

    private fun loadSurahEdition(
        surahNumber: Int,
        edition: String,
        isTafsir: Boolean
    ): QuranLoadResult<Map<Int, String>> {
        // 1. Check bundled Juz Amma offline JSON (surahs 78..114)
        if (surahNumber in 78..114) {
            val bundled = readFromBundled(surahNumber, edition)
            if (bundled.isNotEmpty()) {
                return QuranLoadResult.Success(bundled, fromOfflineBundle = true)
            }
        }

        // 2. Check local cache file
        val cacheFile = File(cacheDir, "${edition}_$surahNumber.json")
        if (cacheFile.exists()) {
            val cached = runCatching { parseSimpleMap(JSONObject(cacheFile.readText())) }.getOrNull()
            if (!cached.isNullOrEmpty()) {
                return QuranLoadResult.Success(cached, fromOfflineBundle = true)
            }
        }

        // 3. Fetch from verified API (api.alquran.cloud)
        val url = "https://api.alquran.cloud/v1/surah/$surahNumber/$edition"
        val fetched = runCatching { fetchJsonWithTimeout(url, timeoutMs = 12_000) }.getOrNull()
        if (fetched != null) {
            val map = parseAlQuranCloudSurah(fetched)
            if (map.isNotEmpty()) {
                runCatching {
                    val obj = JSONObject()
                    map.forEach { (k, v) -> obj.put(k.toString(), v) }
                    cacheFile.writeText(obj.toString())
                }
                return QuranLoadResult.Success(map, fromOfflineBundle = false)
            }
        }

        val kind = if (isTafsir) "التفسير" else "نص السورة العثماني"
        return QuranLoadResult.Error(
            "تعذّر تحميل $kind حالياً. إذا كنت بدون إنترنت، اختر سورة من جزء عم (٧٨–١١٤) أو شغّل scripts/fetch_assets.py قبل بناء التطبيق."
        )
    }

    private fun readFromBundled(surahNumber: Int, edition: String): Map<Int, String> {
        val assetName = when (edition) {
            "quran-uthmani" -> {
                if (bundledJuzAmma == null) bundledJuzAmma = loadAssetJson("quran/juz_amma_uthmani.json")
                bundledJuzAmma
            }
            "ar.muyassar" -> {
                if (bundledMuyassar == null) bundledMuyassar = loadAssetJson("quran/juz_amma_muyassar.json")
                bundledMuyassar
            }
            "ar.jalalayn" -> {
                if (bundledJalalayn == null) bundledJalalayn = loadAssetJson("quran/juz_amma_jalalayn.json")
                bundledJalalayn
            }
            else -> null
        } ?: return emptyMap()

        val surahObj = assetName.optJSONObject(surahNumber.toString()) ?: return emptyMap()
        return parseSimpleMap(surahObj)
    }

    private fun loadAssetJson(path: String): JSONObject? = runCatching {
        context.assets.open(path).bufferedReader().use { JSONObject(it.readText()) }
    }.getOrNull()

    private fun parseSimpleMap(obj: JSONObject): Map<Int, String> {
        val out = linkedMapOf<Int, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val num = k.toIntOrNull() ?: continue
            val text = obj.optString(k, "").trim()
            if (text.isNotEmpty()) out[num] = text
        }
        return out
    }

    private fun parseAlQuranCloudSurah(root: JSONObject): Map<Int, String> {
        val data = root.optJSONObject("data") ?: return emptyMap()
        val ayahs: JSONArray = data.optJSONArray("ayahs") ?: return emptyMap()
        val out = linkedMapOf<Int, String>()
        for (i in 0 until ayahs.length()) {
            val item = ayahs.optJSONObject(i) ?: continue
            val num = item.optInt("numberInSurah", 0)
            val text = item.optString("text", "").trim()
            if (num > 0 && text.isNotEmpty()) {
                out[num] = text
            }
        }
        return out
    }

    private fun fetchJsonWithTimeout(urlStr: String, timeoutMs: Int): JSONObject? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(body)
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}
