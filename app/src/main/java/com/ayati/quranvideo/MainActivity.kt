package com.ayati.quranvideo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.ayati.quranvideo.ui.AyatiViewModel
import com.ayati.quranvideo.ui.screens.AyatiMainScaffold
import com.ayati.quranvideo.ui.screens.SplashScreen
import com.ayati.quranvideo.ui.theme.AyatiTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AyatiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AyatiTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val state by viewModel.uiState.collectAsState()
                    if (state.showSplash) {
                        SplashScreen(onEnter = { viewModel.dismissSplash() })
                    } else {
                        AyatiMainScaffold(viewModel = viewModel, state = state)
                    }
                }
            }
        }
    }
}