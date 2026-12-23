package com.ayati.quranvideo.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ayati.quranvideo.R
import com.ayati.quranvideo.data.AspectRatioOption
import com.ayati.quranvideo.data.AyahNumberStyle
import com.ayati.quranvideo.data.AyatiCatalogs
import com.ayati.quranvideo.data.BackgroundType
import com.ayati.quranvideo.data.QualityOption
import com.ayati.quranvideo.data.ResolutionOption
import com.ayati.quranvideo.data.TafsirSource
import com.ayati.quranvideo.data.computeExportDimensions
import com.ayati.quranvideo.data.estimateFileSizeBytes
import com.ayati.quranvideo.ui.AyatiUiState
import com.ayati.quranvideo.ui.AyatiViewModel
import com.ayati.quranvideo.ui.theme.AyatiColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(onEnter: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B291C), AyatiColors.BgDark, Color(0xFF030906))
                )
            )
            .clickable { onEnter() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 28.dp)
        ) {
            // Geometric 8-point octagonal emblem
            Canvas(modifier = Modifier.size(116.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.44f
                for (angle in listOf(0.0, PI / 4.0)) {
                    val p = Path()
                    for (i in 0 until 4) {
                        val a = angle + i * (PI / 2.0)
                        val x = c.x + (cos(a) * r).toFloat()
                        val y = c.y + (sin(a) * r).toFloat()
                        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                    }
                    p.close()
                    drawPath(p, color = AyatiColors.Gold, style = Stroke(width = 4f))
                }
                drawCircle(
                    color = AyatiColors.GreenBright.copy(alpha = 0.25f),
                    radius = r * 0.52f,
                    center = c
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.app_name),
                color = AyatiColors.Gold,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.dedication_splash),
                color = AyatiColors.TextPrimary,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                lineHeight = 28.sp
            )
            Spacer(modifier = Modifier.height(44.dp))
            Button(
                onClick = onEnter,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AyatiColors.Gold,
                    contentColor = Color(0xFF07130D)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(50.dp)
            ) {
                Text(
                    text = stringResource(R.string.tap_to_enter),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AyatiMainScaffold(viewModel: AyatiViewModel, state: AyatiUiState) {
    Scaffold(
        containerColor = AyatiColors.BgDark,
        bottomBar = {
            NavigationBar(containerColor = AyatiColors.SurfaceDark) {
                val tabs = listOf(
                    Triple(0, "إنشاء", Icons.Default.LibraryBooks),
                    Triple(1, "التصميم", Icons.Default.Palette),
                    Triple(2, "تصدير", Icons.Default.Videocam),
                    Triple(3, "المكتبة", Icons.Default.VideoLibrary),
                    Triple(4, "عن التطبيق", Icons.Default.Info)
                )
                tabs.forEach { (idx, label, icon) ->
                    NavigationBarItem(
                        selected = state.selectedTab == idx,
                        onClick = { viewModel.selectTab(idx) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AyatiColors.Gold,
                            selectedTextColor = AyatiColors.Gold,
                            unselectedIconColor = AyatiColors.TextSecondary,
                            unselectedTextColor = AyatiColors.TextSecondary,
                            indicatorColor = AyatiColors.GreenPrimary.copy(alpha = 0.45f)
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(AyatiColors.BgDark)
        ) {
            when (state.selectedTab) {
                0 -> EditorTab(viewModel, state)
                1 -> StyleTab(viewModel, state)
                2 -> ExportTab(viewModel, state)
                3 -> LibraryTab(viewModel, state)
                4 -> AboutTab(state)
            }
        }
    }
}

@Composable
private fun EditorTab(viewModel: AyatiViewModel, state: AyatiUiState) {
    var surahMenuOpen by remember { mutableStateOf(false) }
    var reciterMenuOpen by remember { mutableStateOf(false) }

    // Zero-blank-frame guarantee: hold last rendered bitmap until the new one completes
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val activeAyah = state.ayahs.getOrNull(state.activeAyahIndex)

    LaunchedEffect(
        activeAyah,
        state.settings.fontId,
        state.settings.fontSizeSp,
        state.settings.textColorHex,
        state.settings.verticalPosition,
        state.settings.numberStyleId,
        state.settings.backgroundTypeId,
        state.settings.backgroundColorHex,
        state.settings.artworkId,
        state.settings.importedMediaUri,
        state.settings.tafsirSourceId,
        state.settings.aspectRatioId
    ) {
        if (activeAyah != null) {
            val ratio = AspectRatioOption.entries.firstOrNull { it.id == state.settings.aspectRatioId }
                ?: AspectRatioOption.RATIO_9_16
            val pw = 360
            val ph = ((pw.toFloat() * ratio.heightRatio / ratio.widthRatio).toInt()).coerceIn(220, 640)
            previewBitmap = viewModel.frameRenderer.renderFrame(
                width = pw,
                height = ph,
                ayah = activeAyah,
                surahNameAr = state.currentSurah.nameArabic,
                settings = state.settings
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("آياتي", color = AyatiColors.Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (state.isOfflineData) {
                Text(
                    text = "وضع أوفلاين",
                    color = AyatiColors.GreenBright,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .background(AyatiColors.SurfaceElevated, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Live Preview (flat surface — zero nested cards)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(AyatiColors.SurfaceDark),
            contentAlignment = Alignment.Center
        ) {
            val bmp = previewBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "معاينة الفيديو",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (state.errorMessageAr != null) {
                Text(
                    text = state.errorMessageAr,
                    color = AyatiColors.Error,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                Text(
                    text = "جاري تجهيز المعاينة...",
                    color = AyatiColors.TextSecondary,
                    fontSize = 13.sp
                )
            }

            // Playback overlay button
            IconButton(
                onClick = { viewModel.togglePlayback() },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .size(44.dp)
                    .background(AyatiColors.Gold.copy(alpha = 0.92f), CircleShape)
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (state.isPlaying) "إيقاف" else "تشغيل",
                    tint = Color(0xFF07130D)
                )
            }
        }

        // Surah Picker (All 114)
        Box {
            OutlinedButton(
                onClick = { surahMenuOpen = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                val s = state.currentSurah
                Text(
                    text = "السورة: ${s.number}. ${s.nameArabic} (${s.ayahCount} آية - ${s.revelationType})",
                    color = AyatiColors.TextPrimary,
                    fontSize = 14.sp
                )
            }
            DropdownMenu(
                expanded = surahMenuOpen,
                onDismissRequest = { surahMenuOpen = false },
                modifier = Modifier
                    .background(AyatiColors.SurfaceElevated)
                    .height(320.dp)
            ) {
                AyatiCatalogs.allSurahs.forEach { surah ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                "${surah.number}. ${surah.nameArabic} (${surah.ayahCount})",
                                color = AyatiColors.TextPrimary
                            )
                        },
                        onClick = {
                            surahMenuOpen = false
                            viewModel.selectSurah(surah.number)
                        }
                    )
                }
            }
        }

        // Ayah Range X -> Y
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StepperControl(
                label = "من آية",
                value = state.settings.fromAyah,
                onDecrement = { viewModel.updateAyahRange(state.settings.fromAyah - 1, state.settings.toAyah) },
                onIncrement = { viewModel.updateAyahRange(state.settings.fromAyah + 1, state.settings.toAyah) },
                modifier = Modifier.weight(1f)
            )
            StepperControl(
                label = "إلى آية",
                value = state.settings.toAyah,
                onDecrement = { viewModel.updateAyahRange(state.settings.fromAyah, state.settings.toAyah - 1) },
                onIncrement = { viewModel.updateAyahRange(state.settings.fromAyah, state.settings.toAyah + 1) },
                modifier = Modifier.weight(1f)
            )
        }

        // Reciter Picker
        Box {
            OutlinedButton(
                onClick = { reciterMenuOpen = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                val r = state.currentReciter
                Text(
                    text = "القارئ: ${r.nameAr} (${r.styleAr})",
                    color = AyatiColors.TextPrimary,
                    fontSize = 14.sp
                )
            }
            DropdownMenu(
                expanded = reciterMenuOpen,
                onDismissRequest = { reciterMenuOpen = false },
                modifier = Modifier.background(AyatiColors.SurfaceElevated)
            ) {
                AyatiCatalogs.reciters.forEach { reciter ->
                    DropdownMenuItem(
                        text = {
                            Text("${reciter.nameAr} — ${reciter.styleAr}", color = AyatiColors.TextPrimary)
                        },
                        onClick = {
                            reciterMenuOpen = false
                            viewModel.selectReciter(reciter.id)
                        }
                    )
                }
            }
        }

        // Inline Tafsir Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TafsirSource.entries.forEach { src ->
                val selected = state.settings.tafsirSourceId == src.id
                ChipButton(
                    label = src.labelAr,
                    selected = selected,
                    onClick = { viewModel.selectTafsir(src.id) }
                )
            }
        }

        // Synced Ayah Selector Strip
        if (state.ayahs.isNotEmpty()) {
            HorizontalDivider(color = AyatiColors.Divider)
            Text(
                text = "الآيات (${state.ayahs.size}) — المدة الفعلية: ${formatDurationMs(state.totalDurationMs)}",
                color = AyatiColors.TextSecondary,
                fontSize = 12.sp
            )
            state.ayahs.forEachIndexed { idx, ayah ->
                val active = idx == state.activeAyahIndex
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) AyatiColors.GreenPrimary.copy(alpha = 0.35f) else Color.Transparent)
                        .clickable { viewModel.seekToAyah(idx) }
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${ayah.textUthmani}  ﴿${ayah.ayahNumber}﴾",
                        color = if (active) AyatiColors.GoldSoft else AyatiColors.TextPrimary,
                        fontSize = 15.sp,
                        lineHeight = 25.sp
                    )
                    if (!ayah.tafsirText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ayah.tafsirText,
                            color = AyatiColors.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // One-tap shortcut to Export
        Button(
            onClick = { viewModel.selectTab(2) },
            colors = ButtonDefaults.buttonColors(containerColor = AyatiColors.Gold, contentColor = Color(0xFF07130D)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("الانتقال للتصدير", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StyleTab(viewModel: AyatiViewModel, state: AyatiUiState) {
    val s = state.settings
    var newPresetName by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updateSettings {
                it.copy(
                    backgroundTypeId = BackgroundType.IMPORTED_IMAGE.id,
                    importedMediaUri = uri.toString()
                )
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updateSettings {
                it.copy(
                    backgroundTypeId = BackgroundType.IMPORTED_VIDEO.id,
                    importedMediaUri = uri.toString()
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("التصميم والخطوط", color = AyatiColors.Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        // 11 Arabic Fonts
        SectionLabel("الخط العربي (١١ خطاً مفتوح الترخيص)")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AyatiCatalogs.fonts.forEach { font ->
                ChipButton(
                    label = font.displayNameAr,
                    selected = s.fontId == font.id,
                    onClick = { viewModel.updateSettings { it.copy(fontId = font.id) } }
                )
            }
        }

        // Size & Position sliders
        SectionLabel("حجم الخط: ${s.fontSizeSp.toInt()}")
        Slider(
            value = s.fontSizeSp,
            onValueChange = { v -> viewModel.updateSettings { it.copy(fontSizeSp = v) } },
            valueRange = 26f..72f,
            colors = SliderDefaults.colors(thumbColor = AyatiColors.Gold, activeTrackColor = AyatiColors.GreenBright)
        )

        SectionLabel("موضع النص الرأسي: ${(s.verticalPosition * 100).toInt()}%")
        Slider(
            value = s.verticalPosition,
            onValueChange = { v -> viewModel.updateSettings { it.copy(verticalPosition = v) } },
            valueRange = 0.22f..0.78f,
            colors = SliderDefaults.colors(thumbColor = AyatiColors.Gold, activeTrackColor = AyatiColors.GreenBright)
        )

        // Text Color
        SectionLabel("لون النص")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AyatiCatalogs.textColors.forEach { hex ->
                val selected = s.textColorHex == hex
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) AyatiColors.Gold else AyatiColors.Divider, CircleShape)
                        .clickable { viewModel.updateSettings { it.copy(textColorHex = hex) } }
                )
            }
        }

        // Ayah Number Style
        SectionLabel("شكل رقم الآية")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AyahNumberStyle.entries.forEach { style ->
                ChipButton(
                    label = style.labelAr,
                    selected = s.numberStyleId == style.id,
                    onClick = { viewModel.updateSettings { it.copy(numberStyleId = style.id) } }
                )
            }
        }

        HorizontalDivider(color = AyatiColors.Divider)

        // Backgrounds
        SectionLabel("الخلفية")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AyatiCatalogs.artworks.forEach { art ->
                ChipButton(
                    label = art.labelAr,
                    selected = s.backgroundTypeId == BackgroundType.ARTWORK.id && s.artworkId == art.id,
                    onClick = {
                        viewModel.updateSettings {
                            it.copy(backgroundTypeId = BackgroundType.ARTWORK.id, artworkId = art.id)
                        }
                    }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AyatiCatalogs.solidColors.forEach { hex ->
                val selected = s.backgroundTypeId == BackgroundType.SOLID.id && s.backgroundColorHex == hex
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(hex))
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) AyatiColors.Gold else AyatiColors.Divider, RoundedCornerShape(8.dp))
                        .clickable {
                            viewModel.updateSettings {
                                it.copy(backgroundTypeId = BackgroundType.SOLID.id, backgroundColorHex = hex)
                            }
                        }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("استيراد صورة", fontSize = 13.sp, color = AyatiColors.TextPrimary)
            }
            OutlinedButton(
                onClick = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("استيراد فيديو", fontSize = 13.sp, color = AyatiColors.TextPrimary)
            }
        }

        HorizontalDivider(color = AyatiColors.Divider)

        // Presets
        SectionLabel("القوالب المحفوظة")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newPresetName,
                onValueChange = { newPresetName = it },
                placeholder = { Text("اسم القالب الجديد", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    viewModel.savePreset(newPresetName)
                    newPresetName = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = AyatiColors.GreenPrimary)
            ) {
                Text("حفظ", color = AyatiColors.TextPrimary)
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            s.presets.forEach { preset ->
                ChipButton(
                    label = preset.nameAr,
                    selected = false,
                    onClick = { viewModel.applyPreset(preset) }
                )
            }
        }
    }
}

@Composable
private fun ExportTab(viewModel: AyatiViewModel, state: AyatiUiState) {
    val s = state.settings
    val dims = s.computeExportDimensions()
    val estimatedBytes = s.estimateFileSizeBytes(state.totalDurationMs.coerceAtLeast(10_000L))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("إعدادات التصدير", color = AyatiColors.Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        // Aspect Ratios
        SectionLabel("أبعاد الفيديو (${dims.evenWidth}×${dims.evenHeight})")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AspectRatioOption.entries.forEach { ratio ->
                ChipButton(
                    label = ratio.labelAr,
                    selected = s.aspectRatioId == ratio.id,
                    onClick = { viewModel.updateSettings { it.copy(aspectRatioId = ratio.id) } }
                )
            }
        }

        // Resolution
        SectionLabel("الدقة")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResolutionOption.entries.forEach { res ->
                ChipButton(
                    label = res.labelAr,
                    selected = s.resolutionId == res.id,
                    onClick = { viewModel.updateSettings { it.copy(resolutionId = res.id) } }
                )
            }
        }

        // FPS
        SectionLabel("معدل الإطارات")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 60).forEach { fps ->
                ChipButton(
                    label = "$fps fps",
                    selected = s.fps == fps,
                    onClick = { viewModel.updateSettings { it.copy(fps = fps) } }
                )
            }
        }

        // Quality
        SectionLabel("الجودة")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QualityOption.entries.forEach { q ->
                ChipButton(
                    label = q.labelAr,
                    selected = s.qualityId == q.id,
                    onClick = { viewModel.updateSettings { it.copy(qualityId = q.id) } }
                )
            }
        }

        // File name
        OutlinedTextField(
            value = s.lastFileName,
            onValueChange = { name -> viewModel.updateSettings { it.copy(lastFileName = name) } },
            label = { Text("اسم الملف") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Export without audio switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("تصدير بدون صوت", color = AyatiColors.TextPrimary, fontSize = 14.sp)
            Switch(
                checked = s.exportWithoutAudio,
                onCheckedChange = { checked -> viewModel.updateSettings { it.copy(exportWithoutAudio = checked) } }
            )
        }

        // Estimated size summary
        Text(
            text = "الحجم المتوقع: ~${formatBytes(estimatedBytes)} • MP4 (H.264 + AAC + faststart)",
            color = AyatiColors.TextSecondary,
            fontSize = 13.sp
        )

        if (state.isExporting) {
            LinearProgressIndicator(
                progress = { state.exportProgress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = AyatiColors.Gold,
                trackColor = AyatiColors.SurfaceElevated
            )
            Text(state.exportStatusAr, color = AyatiColors.GoldSoft, fontSize = 13.sp)
        }

        state.exportErrorAr?.let { err ->
            Text(err, color = AyatiColors.Error, fontSize = 13.sp)
        }

        state.lastExportedPath?.let { path ->
            Text(
                text = "تم حفظ الفيديو بنجاح! يمكنك مشاركته أو مشاهدته من المكتبة.",
                color = AyatiColors.GreenBright,
                fontSize = 13.sp
            )
            OutlinedButton(
                onClick = { viewModel.shareVideo(path) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = AyatiColors.Gold)
                Spacer(modifier = Modifier.width(6.dp))
                Text("مشاركة الفيديو", color = AyatiColors.Gold)
            }
        }

        Button(
            onClick = { viewModel.startExport() },
            enabled = !state.isExporting && state.ayahs.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(
                containerColor = AyatiColors.Gold,
                contentColor = Color(0xFF07130D)
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = if (state.isExporting) "جاري التصدير..." else "تصدير الفيديو الآن",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LibraryTab(viewModel: AyatiViewModel, state: AyatiUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Text("مكتبة الفيديوهات", color = AyatiColors.Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(10.dp))

        if (state.libraryVideos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "لا توجد فيديوهات مصدّرة بعد.",
                    color = AyatiColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.libraryVideos, key = { it.filePath }) { video ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AyatiColors.SurfaceDark)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                video.fileName,
                                color = AyatiColors.TextPrimary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${formatDurationMs(video.durationMs)} • ${formatBytes(video.sizeBytes)}",
                                color = AyatiColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Row {
                            IconButton(onClick = { viewModel.shareVideo(video.filePath) }) {
                                Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = AyatiColors.Gold)
                            }
                            IconButton(onClick = { viewModel.deleteVideo(video.filePath) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = AyatiColors.Error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutTab(state: AyatiUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("آياتي", color = AyatiColors.Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        HorizontalDivider(color = AyatiColors.Divider)
        Text(
            text = stringResource(R.string.dedication_about),
            color = AyatiColors.TextPrimary,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            lineHeight = 28.sp
        )
        HorizontalDivider(color = AyatiColors.Divider)
        Text(
            text = "مصادر البيانات الموثقة:\n" +
                "• نص القرآن العثماني: KFGQPC Uthmani Hafs (عبر api.alquran.cloud)\n" +
                "• التفسير: التفسير الميسر وتفسير الجلالين\n" +
                "• التلاوة (ملف مستقل لكل آية): EveryAyah.com\n" +
                "• المحرك: FFmpegKit (LGPL v3) + Media3 ExoPlayer\n" +
                "• الخطوط: خطوط عربية مفتوحة الترخيص (SIL OFL 1.1)\n\n" +
                "حالة البيانات: ${if (state.isOfflineData) "جزء عم مدمج ويعمل بدون إنترنت" else "متصل بالشبكة"}",
            color = AyatiColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 22.sp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StepperControl(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AyatiColors.SurfaceDark)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onDecrement, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.Remove, contentDescription = "إنقاص", tint = AyatiColors.Gold)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = AyatiColors.TextSecondary, fontSize = 10.sp)
            Text(value.toString(), color = AyatiColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onIncrement, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.Add, contentDescription = "زيادة", tint = AyatiColors.Gold)
        }
    }
}

@Composable
private fun ChipButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AyatiColors.GreenPrimary else AyatiColors.SurfaceDark)
            .border(
                width = 1.dp,
                color = if (selected) AyatiColors.Gold else AyatiColors.Divider,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (selected) AyatiColors.GoldSoft else AyatiColors.TextPrimary,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = AyatiColors.GoldSoft, fontSize = 13.sp, fontWeight = FontWeight.Medium)
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

private fun formatBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) "%.1f MB".format(mb) else "${(bytes / 1024L).coerceAtLeast(1)} KB"
}
