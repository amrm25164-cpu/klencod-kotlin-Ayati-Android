package com.ayati.quranvideo

import android.app.Application
import com.ayati.quranvideo.data.AyatiSettingsStore

class AyatiApp : Application() {
    lateinit var settingsStore: AyatiSettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        settingsStore = AyatiSettingsStore(this)
    }
}
