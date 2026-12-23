package com.ayati.quranvideo.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.ayati.quranvideo.AyatiApp
import com.ayati.quranvideo.data.AudioRepository
import com.ayati.quranvideo.data.AyahItem
import com.ayati.quranvideo.data.AyatiCatalogs
import com.ayati.quranvideo.data.AyatiSettings
import com.ayati.quranvideo.data.FontManager
import com.ayati.quranvideo.data.LibraryVideo
import com.ayati.quranvideo.data.QuranLoadResult
import com.ayati.quranvideo.data.QuranRepository
import com.ayati.quranvideo.data.StylePreset
import com.ayati.quranvideo.data.TafsirSource
import com.ayati.quranvideo.engine.AyahFrameRenderer
import com.ayati.quranvideo.engine.ExportResult
import com.ayati.quranvideo.engine.LibraryRepository
import com.ayati.quranvideo.engine.VideoExporter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AyatiUiState(
    val showSplash: Boolean = true,
    val settings: AyatiSettings = AyatiSettings(presets = AyatiCatalogs.defaultPresets),
    val ayahs: List<AyahItem> = emptyList(),
    val activeAyahIndex: Int = 0,
    val isLoadingAyahs: Boolean = false,
    val isLoadingAudio: Boolean = false,
    val isPlaying: Boolean = false,
    val isOfflineData: Boolean = false,
    val errorMessageAr: String? = null,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    val exportStatusAr: String = "",
    val exportErrorAr: String? = null,
    val lastExportedPath: String? = null,
    val libraryVideos: List<LibraryVideo> = emptyList(),
    val selectedTab: Int = 0 // 0=Editor, 1=Style, 2=Export, 3=Library, 4=About
) {
    val currentSurah get() = AyatiCatalogs.surahByNumber(settings.lastSurahNumber)
    val currentReciter get() = AyatiCatalogs.reciterById(settings.reciterId)
    val totalDurationMs: Long get() = ayahs.sumOf { it.durationMs }
}

class AyatiViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = (application as AyatiApp).settingsStore
    private val quranRepo = QuranRepository(application)
    private val audioRepo = AudioRepository(application)
    val fontManager = FontManager(application)
    val frameRenderer = AyahFrameRenderer(application, fontManager)
    private val exporter = VideoExporter(application, frameRenderer)
    private val libraryRepo = LibraryRepository(application)

    private val _uiState = MutableStateFlow(
        AyatiUiState(settings = settingsStore.load())
    )
    val uiState: StateFlow<AyatiUiState> = _uiState.asStateFlow()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(application).build()
    private var loadJob: Job? = null

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = exoPlayer.currentMediaItemIndex
                if (idx >= 0) {
                    _uiState.update { state ->
                        if (idx < state.ayahs.size) state.copy(activeAyahIndex = idx) else state
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
            }
        })

        // Never block splash or first render; load asynchronously
        refreshLibrary()
    }

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
        if (_uiState.value.ayahs.isEmpty()) {
            loadCurrentSelection()
        }
    }

    fun selectTab(tabIndex: Int) {
        _uiState.update { it.copy(selectedTab = tabIndex) }
        if (tabIndex == 3) refreshLibrary()
    }

    fun updateSettings(transform: (AyatiSettings) -> AyatiSettings) {
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        settingsStore.save(updated)
    }

    fun selectSurah(surahNumber: Int) {
        val meta = AyatiCatalogs.surahByNumber(surahNumber)
        val defaultTo = minOf(meta.ayahCount, 5)
        updateSettings {
            it.copy(
                lastSurahNumber = meta.number,
                fromAyah = 1,
                toAyah = defaultTo,
                lastFileName = "ayati_${meta.number}_1_$defaultTo"
            )
        }
        loadCurrentSelection()
    }

    fun updateAyahRange(from: Int, to: Int) {
        val meta = _uiState.value.currentSurah
        val clampedFrom = from.coerceIn(1, meta.ayahCount)
        val clampedTo = to.coerceIn(clampedFrom, meta.ayahCount)
        updateSettings {
            it.copy(
                fromAyah = clampedFrom,
                toAyah = clampedTo,
                lastFileName = "ayati_${meta.number}_${clampedFrom}_$clampedTo"
            )
        }
        loadCurrentSelection()
    }

    fun selectReciter(reciterId: String) {
        updateSettings { it.copy(reciterId = reciterId) }
        loadAudioForCurrentAyahs()
    }

    fun selectTafsir(sourceId: String) {
        updateSettings { it.copy(tafsirSourceId = sourceId) }
        loadCurrentSelection()
    }

    fun savePreset(nameAr: String) {
        val s = _uiState.value.settings
        val preset = StylePreset(
            id = "preset_${System.currentTimeMillis()}",
            nameAr = nameAr.trim().ifBlank { "قالب محفوظ" },
            fontId = s.fontId,
            fontSizeSp = s.fontSizeSp,
            textColorHex = s.textColorHex,
            verticalPosition = s.verticalPosition,
            numberStyleId = s.numberStyleId,
            backgroundTypeId = s.backgroundTypeId,
            backgroundColorHex = s.backgroundColorHex,
            artworkId = s.artworkId,
            tafsirSourceId = s.tafsirSourceId,
            aspectRatioId = s.aspectRatioId
        )
        updateSettings { it.copy(presets = listOf(preset) + it.presets) }
    }

    fun applyPreset(preset: StylePreset) {
        updateSettings {
            it.copy(
                fontId = preset.fontId,
                fontSizeSp = preset.fontSizeSp,
                textColorHex = preset.textColorHex,
                verticalPosition = preset.verticalPosition,
                numberStyleId = preset.numberStyleId,
                backgroundTypeId = preset.backgroundTypeId,
                backgroundColorHex = preset.backgroundColorHex,
                artworkId = preset.artworkId,
                tafsirSourceId = preset.tafsirSourceId,
                aspectRatioId = preset.aspectRatioId
            )
        }
        loadCurrentSelection()
    }

    fun loadCurrentSelection() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val s = _uiState.value.settings
            val tafsir = TafsirSource.entries.firstOrNull { it.id == s.tafsirSourceId }
                ?: TafsirSource.NONE

            _uiState.update {
                it.copy(isLoadingAyahs = true, errorMessageAr = null, activeAyahIndex = 0)
            }

            when (val res = quranRepo.loadAyahRange(s.lastSurahNumber, s.fromAyah, s.toAyah, tafsir)) {
                is QuranLoadResult.Success -> {
                    _uiState.update {
                        it.copy(
                            ayahs = res.data,
                            isLoadingAyahs = false,
                            isOfflineData = res.fromOfflineBundle,
                            errorMessageAr = null
                        )
                    }
                    loadAudioForCurrentAyahs()
                }
                is QuranLoadResult.Error -> {
                    _uiState.update {
                        it.copy(
                            ayahs = emptyList(),
                            isLoadingAyahs = false,
                            errorMessageAr = res.messageAr
                        )
                    }
                }
            }
        }
    }

    private fun loadAudioForCurrentAyahs() {
        viewModelScope.launch {
            val currentAyahs = _uiState.value.ayahs
            if (currentAyahs.isEmpty()) return@launch
            val reciter = _uiState.value.currentReciter

            _uiState.update { it.copy(isLoadingAudio = true) }

            val updated = currentAyahs.map { ayah ->
                val resolved = audioRepo.resolveAyahAudio(reciter, ayah.surahNumber, ayah.ayahNumber)
                if (resolved != null) {
                    ayah.copy(audioPath = resolved.first, durationMs = resolved.second)
                } else {
                    ayah.copy(audioPath = null, durationMs = 0L)
                }
            }

            _uiState.update { it.copy(ayahs = updated, isLoadingAudio = false) }
            prepareExoPlayerPlaylist(updated)
        }
    }

    private fun prepareExoPlayerPlaylist(ayahs: List<AyahItem>) {
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        val playable = ayahs.mapNotNull { it.audioPath }
        if (playable.isNotEmpty()) {
            val mediaItems = playable.map { MediaItem.fromUri(Uri.parse("file://$it")) }
            exoPlayer.setMediaItems(mediaItems)
            exoPlayer.prepare()
        }
    }

    fun togglePlayback() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.mediaItemCount == 0) {
                loadAudioForCurrentAyahs()
            } else {
                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                    exoPlayer.seekTo(0, 0L)
                }
                exoPlayer.play()
            }
        }
    }

    fun seekToAyah(index: Int) {
        val list = _uiState.value.ayahs
        if (index !in list.indices) return
        _uiState.update { it.copy(activeAyahIndex = index) }
        if (index < exoPlayer.mediaItemCount) {
            exoPlayer.seekTo(index, 0L)
        }
    }

    fun startExport() {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExporting = true,
                    exportProgress = 0.02f,
                    exportStatusAr = "جاري بدء التصدير...",
                    exportErrorAr = null,
                    lastExportedPath = null
                )
            }

            val result = exporter.exportVideo(
                ayahs = _uiState.value.ayahs,
                surahNameAr = _uiState.value.currentSurah.nameArabic,
                settings = _uiState.value.settings
            ) { progress, status ->
                _uiState.update {
                    it.copy(exportProgress = progress, exportStatusAr = status)
                }
            }

            when (result) {
                is ExportResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            exportProgress = 1f,
                            exportStatusAr = "تم التصدير وحفظ الفيديو في المعرض",
                            lastExportedPath = result.outputFile.absolutePath
                        )
                    }
                    refreshLibrary()
                }
                is ExportResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            exportProgress = 0f,
                            exportStatusAr = "",
                            exportErrorAr = result.messageAr
                        )
                    }
                }
            }
        }
    }

    fun refreshLibrary() {
        _uiState.update { it.copy(libraryVideos = libraryRepo.listVideos()) }
    }

    fun shareVideo(path: String) {
        libraryRepo.shareVideo(path)
    }

    fun deleteVideo(path: String) {
        libraryRepo.deleteVideo(path)
        refreshLibrary()
    }

    override fun onCleared() {
        exoPlayer.release()
        super.onCleared()
    }
}
