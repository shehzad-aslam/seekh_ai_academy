package com.tllstudio.smartlearn

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// =========================================================================================
// MODE 1: COLORING BOOK STUDIO (Collections -> Drawing Picker -> Interactive Spiral Canvas)
// =========================================================================================
@Composable
fun ColoringBookStudioScreen(
    selectedLanguageCode: String,
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    onBack: () -> Unit
) {
    var selectedCollection by remember { mutableStateOf<ColoringCollectionPack?>(null) }
    var activePage by remember { mutableStateOf<ColoringPageItem?>(null) }

    BackHandler {
        when {
            activePage != null -> {
                voiceEngine.playTapSound()
                activePage = null
            }
            selectedCollection != null -> {
                voiceEngine.playTapSound()
                selectedCollection = null
            }
            else -> onBack()
        }
    }

    when {
        activePage != null -> {
            InteractiveColoringCanvasScreen(
                page = activePage!!,
                selectedLanguageCode = selectedLanguageCode,
                voiceEngine = voiceEngine,
                onAwardStars = onAwardStars,
                onBack = {
                    voiceEngine.playTapSound()
                    activePage = null
                }
            )
        }

        selectedCollection != null -> {
            val pack = selectedCollection!!
            val packPages = remember(pack.id) {
                ColoringStudioCatalog.pages.filter { it.collectionId == pack.id }
            }
            ColoringPagePickerScreen(
                pack = pack,
                pages = packPages,
                selectedLanguageCode = selectedLanguageCode,
                onSelectPage = { page ->
                    voiceEngine.playTapSound()
                    voiceEngine.speak(page.englishName)
                    activePage = page
                },
                onBack = {
                    voiceEngine.playTapSound()
                    selectedCollection = null
                }
            )
        }

        else -> {
            ColoringCollectionPickerScreen(
                onSelectPack = { pack ->
                    voiceEngine.playTapSound()
                    if (pack.id == "freedraw") {
                        val blank = ColoringStudioCatalog.pages.first { it.id == "free_blank_notebook" }
                        voiceEngine.speak("Free draw sketchbook!")
                        activePage = blank
                    } else {
                        voiceEngine.speak(pack.title)
                        selectedCollection = pack
                    }
                },
                onBack = onBack
            )
        }
    }
}

@Composable
private fun ColoringCollectionPickerScreen(
    onSelectPack: (ColoringCollectionPack) -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF7C3AED), Color(0xFF9333EA), Color(0xFFF5F3FF))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            StudioTopBar(
                title = "Choose a Collection",
                subtitle = "24 Coloring Pages + Blank Sketchbook",
                onBack = onBack
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(ColoringStudioCatalog.collections) { pack ->
                    val pageCount = ColoringStudioCatalog.pages.count { it.collectionId == pack.id }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(198.dp)
                            .bouncyClick(scaleDown = 0.94f) { onSelectPack(pack) },
                        shape = RoundedCornerShape(24.dp),
                        color = pack.coverColor,
                        shadowElevation = 8.dp,
                        border = BorderStroke(2.5.dp, Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Spiral rings along the top of each sketchbook cover
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                repeat(6) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 8.dp, height = 12.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF334155))
                                            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                if (pack.previewAssetPath.isNotBlank()) {
                                    AssetWebpImage(
                                        assetPath = pack.previewAssetPath,
                                        contentDescription = pack.title,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(text = "📓", fontSize = 44.sp)
                                        Text(
                                            text = "Blank Canvas",
                                            fontFamily = GoogleSansFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = SeekhTextSecondary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(text = pack.emoji, fontSize = 16.sp)
                                Text(
                                    text = pack.title,
                                    fontFamily = GoogleSansFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (pack.id == "freedraw") "Unlimited" else "$pageCount drawings",
                                fontFamily = GoogleSansFamily,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColoringPagePickerScreen(
    pack: ColoringCollectionPack,
    pages: List<ColoringPageItem>,
    selectedLanguageCode: String,
    onSelectPage: (ColoringPageItem) -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(pack.coverColor, pack.coverColor.copy(alpha = 0.85f), Color(0xFFF8FAFC))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            StudioTopBar(
                title = "${pack.emoji} ${pack.title}",
                subtitle = "Choose a drawing to color!",
                onBack = onBack
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(pages) { page ->
                    val nativeSub = page.getLocalizedSubtitle(selectedLanguageCode)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(208.dp)
                            .bouncyClick(scaleDown = 0.94f) { onSelectPage(page) },
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        shadowElevation = 6.dp,
                        border = BorderStroke(2.dp, pack.coverColor.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Spiral binder holes
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                repeat(6) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF9333EA).copy(alpha = 0.45f))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                AssetWebpImage(
                                    assetPath = page.assetPath,
                                    contentDescription = page.englishName,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = page.englishName,
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = SeekhTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (nativeSub.isNotBlank()) {
                                Text(
                                    text = nativeSub,
                                    fontFamily = GoogleSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = pack.coverColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveColoringCanvasScreen(
    page: ColoringPageItem,
    selectedLanguageCode: String,
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(page.id) {
        ColoringCanvasEngine(760, 1040).apply {
            loadAssetLineArt(context, page.assetPath)
        }
    }
    var renderVersion by remember { mutableIntStateOf(0) }
    var activeTool by remember { mutableStateOf(if (page.assetPath.isBlank()) ArtBrushTool.CRAYON else ArtBrushTool.BUCKET) }
    var selectedColor by remember { mutableStateOf(ColoringStudioCatalog.studioColors[0].second) }
    var isRainbowColor by remember { mutableStateOf(false) }
    var brushSizeIndex by remember { mutableIntStateOf(1) } // 0=S, 1=M, 2=L
    var activeSticker by remember { mutableStateOf<StickerStampItem?>(null) }
    var showStickerSheet by remember { mutableStateOf(false) }
    var savedBannerText by remember { mutableStateOf<String?>(null) }
    var hasAwardedSaveStars by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var lastDragNorm by remember { mutableStateOf<Offset?>(null) }

    val brushRadiusPx = when (brushSizeIndex) {
        0 -> 12f
        1 -> 22f
        else -> 36f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF8B5CF6))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Action Bar: Back, Bilingual Name + Speak, Stickers, Undo, Trash, Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    bgColor = Color(0xFFEC4899),
                    contentDesc = "Back",
                    onClick = onBack
                )

                // Bilingual Word Badge (Tap to Hear Voice Tutor!)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .bouncyClick(scaleDown = 0.96f) {
                            voiceEngine.speak(page.englishName)
                        },
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Speak",
                            tint = Color(0xFF7C3AED),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = page.getBilingualHeader(selectedLanguageCode),
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = SeekhTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Sticker Stamp Button (Signature Blue Flower-Star Action)
                StudioCircleIconButton(
                    icon = Icons.Default.AutoAwesome,
                    bgColor = if (activeSticker != null) Color(0xFF0EA5E9) else Color(0xFF38BDF8),
                    contentDesc = "Stickers",
                    onClick = {
                        voiceEngine.playTapSound()
                        showStickerSheet = true
                    }
                )

                // Undo Button
                StudioCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    bgColor = Color(0xFFF472B6),
                    contentDesc = "Undo",
                    onClick = {
                        if (engine.undo()) {
                            voiceEngine.playTapSound()
                            renderVersion++
                        }
                    }
                )

                // Clear / Trash Button
                StudioCircleIconButton(
                    icon = Icons.Default.DeleteOutline,
                    bgColor = Color(0xFFF97316),
                    contentDesc = "Clear",
                    onClick = {
                        voiceEngine.playTapSound()
                        engine.clearPaint(pushUndo = true)
                        renderVersion++
                    }
                )

                // Camera / Save to Gallery Button
                StudioCircleIconButton(
                    icon = Icons.Default.PhotoCamera,
                    bgColor = Color(0xFF22C55E),
                    contentDesc = "Save Artwork",
                    onClick = {
                        val composite = engine.exportFinalComposite()
                        val ok = ColoringGalleryStorage.saveArtwork(context, composite, page.englishName)
                        composite.recycle()
                        if (ok) {
                            voiceEngine.playClappingSound()
                            if (!hasAwardedSaveStars) {
                                hasAwardedSaveStars = true
                                onAwardStars(15)
                                savedBannerText = "Saved to Gallery! +15 ⭐"
                                voiceEngine.speak("Amazing artwork! Saved to your gallery and you earned fifteen stars!")
                            } else {
                                savedBannerText = "Saved to My Art Gallery! 📸"
                                voiceEngine.speak("Artwork saved to your gallery!")
                            }
                            scope.launch {
                                delay(2600)
                                savedBannerText = null
                            }
                        }
                    }
                )
            }

            // Active Sticker Banner (if user picked a sticker to stamp)
            AnimatedVisibility(visible = activeSticker != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFE0F2FE),
                    border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${activeSticker?.emoji ?: ""} Tap anywhere on the drawing to stamp ${activeSticker?.label ?: ""}!",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = Color(0xFF0369A1)
                        )
                        TextButton(
                            onClick = { activeSticker = null },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Done", fontFamily = GoogleSansFamily, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Spiral Notebook Drawing Paper Canvas
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .shadow(12.dp, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(3.dp, Color.White)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Signature Spiral Notebook Holes at Top of Paper
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        repeat(12) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF8B5CF6))
                                    .border(1.5.dp, Color(0xFF6D28D9), CircleShape)
                            )
                        }
                    }

                    // Interactive Touch + Flood-Fill + Stroke Canvas Area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(activeTool, selectedColor, isRainbowColor, brushSizeIndex, activeSticker) {
                                detectTapGestures { offset ->
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    val nx = (offset.x / w).coerceIn(0f, 1f)
                                    val ny = (offset.y / h).coerceIn(0f, 1f)

                                    if (activeSticker != null) {
                                        engine.stampEmojiSticker(nx, ny, activeSticker!!.emoji)
                                        voiceEngine.playPaintSplashSound()
                                        renderVersion++
                                    } else if (activeTool == ArtBrushTool.BUCKET) {
                                        val fillColor = if (isRainbowColor) {
                                            ColoringStudioCatalog.studioColors.random().second.toArgb()
                                        } else {
                                            selectedColor.toArgb()
                                        }
                                        if (engine.floodFillAt(nx, ny, fillColor)) {
                                            voiceEngine.playPaintSplashSound()
                                            renderVersion++
                                        }
                                    } else {
                                        engine.pushUndoSnapshot()
                                        engine.drawStrokeSegment(
                                            nx, ny, nx + 0.001f, ny + 0.001f,
                                            activeTool, selectedColor.toArgb(), isRainbowColor, brushRadiusPx
                                        )
                                        renderVersion++
                                    }
                                }
                            }
                            .pointerInput(activeTool, selectedColor, isRainbowColor, brushSizeIndex, activeSticker) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        if (activeSticker != null || activeTool == ArtBrushTool.BUCKET) return@detectDragGestures
                                        engine.pushUndoSnapshot()
                                        val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                        val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                        val nx = (start.x / w).coerceIn(0f, 1f)
                                        val ny = (start.y / h).coerceIn(0f, 1f)
                                        lastDragNorm = Offset(nx, ny)
                                        engine.drawStrokeSegment(
                                            nx, ny, nx + 0.001f, ny + 0.001f,
                                            activeTool, selectedColor.toArgb(), isRainbowColor, brushRadiusPx
                                        )
                                        renderVersion++
                                    },
                                    onDrag = { change, _ ->
                                        if (activeSticker != null || activeTool == ArtBrushTool.BUCKET) return@detectDragGestures
                                        change.consume()
                                        val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                        val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                        val nx = (change.position.x / w).coerceIn(0f, 1f)
                                        val ny = (change.position.y / h).coerceIn(0f, 1f)
                                        val prev = lastDragNorm ?: Offset(nx, ny)
                                        engine.drawStrokeSegment(
                                            prev.x, prev.y, nx, ny,
                                            activeTool, selectedColor.toArgb(), isRainbowColor, brushRadiusPx
                                        )
                                        lastDragNorm = Offset(nx, ny)
                                        renderVersion++
                                    },
                                    onDragEnd = { lastDragNorm = null },
                                    onDragCancel = { lastDragNorm = null }
                                )
                            }
                    ) {
                        // Force recomposition on renderVersion increments and render paintBitmap + crisp lineArtOverlay
                        val tick = renderVersion
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            @Suppress("UNUSED_EXPRESSION")
                            tick
                            val dstW = size.width.toInt().coerceAtLeast(1)
                            val dstH = size.height.toInt().coerceAtLeast(1)
                            drawImage(
                                image = engine.paintBitmap.asImageBitmap(),
                                dstSize = androidx.compose.ui.unit.IntSize(dstW, dstH)
                            )
                            if (page.assetPath.isNotBlank()) {
                                drawImage(
                                    image = engine.lineArtOverlay.asImageBitmap(),
                                    dstSize = androidx.compose.ui.unit.IntSize(dstW, dstH)
                                )
                            }
                        }
                    }
                }
            }

            // Wooden Art Desk Tool Dock (Tool Selector + Brush Sizes + 20-Color & Rainbow Crayons/Pencils!)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFFFEF3C7),
                border = BorderStroke(2.dp, Color(0xFFD97706)),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Row 1: 6 Art Tools + 3 Brush Size Dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(ArtBrushTool.entries) { tool ->
                                val isSelected = activeSticker == null && activeTool == tool
                                Surface(
                                    modifier = Modifier.bouncyClick(scaleDown = 0.92f) {
                                        activeSticker = null
                                        activeTool = tool
                                        voiceEngine.playTapSound()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) Color(0xFF7C3AED) else Color.White,
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (isSelected) Color(0xFF5B21B6) else Color(0xFFE5E7EB)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(text = tool.emoji, fontSize = 15.sp)
                                        Text(
                                            text = tool.label,
                                            fontFamily = GoogleSansFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = if (isSelected) Color.White else SeekhTextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (activeTool != ArtBrushTool.BUCKET && activeSticker == null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(8.dp, 13.dp, 18.dp).forEachIndexed { idx, dotSize ->
                                    val sel = brushSizeIndex == idx
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (sel) Color(0xFF7C3AED) else Color.White)
                                            .border(1.5.dp, Color(0xFFD97706), CircleShape)
                                            .clickable {
                                                brushSizeIndex = idx
                                                voiceEngine.playTapSound()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(dotSize)
                                                .clip(CircleShape)
                                                .background(if (sel) Color.White else SeekhTextPrimary)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Row 2: Rainbow Pencil + 20 Vibrant Colors Strip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rainbow Magic Color Swatch
                        item {
                            val sel = isRainbowColor && activeTool != ArtBrushTool.ERASER
                            Box(
                                modifier = Modifier
                                    .size(if (sel) 42.dp else 36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.sweepGradient(
                                            listOf(
                                                Color.Red, Color.Yellow, Color.Green,
                                                Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                            )
                                        )
                                    )
                                    .border(
                                        width = if (sel) 3.5.dp else 2.dp,
                                        color = if (sel) Color(0xFF1E1B4B) else Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        isRainbowColor = true
                                        activeSticker = null
                                        if (activeTool == ArtBrushTool.ERASER) activeTool = ArtBrushTool.MAGIC_GLITTER
                                        voiceEngine.playSparkleChime()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "🌈", fontSize = 16.sp)
                            }
                        }

                        items(ColoringStudioCatalog.studioColors) { (colorName, col) ->
                            val sel = !isRainbowColor && selectedColor == col && activeTool != ArtBrushTool.ERASER
                            val swSize by animateFloatAsState(
                                targetValue = if (sel) 42f else 36f,
                                animationSpec = spring(dampingRatio = 0.6f),
                                label = "swatch_$colorName"
                            )
                            Box(
                                modifier = Modifier
                                    .size(swSize.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(
                                        width = if (sel) 3.5.dp else 2.dp,
                                        color = if (sel) Color(0xFF1E1B4B) else Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        isRainbowColor = false
                                        selectedColor = col
                                        activeSticker = null
                                        if (activeTool == ArtBrushTool.ERASER) activeTool = ArtBrushTool.CRAYON
                                        voiceEngine.playTapSound()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (sel) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = colorName,
                                        tint = if (col == Color(0xFFFACC15) || col == Color(0xFFFDBA74)) Color.Black else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Toast Banner on Save
        AnimatedVisibility(
            visible = savedBannerText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF15803D),
                shadowElevation = 10.dp
            ) {
                Text(
                    text = savedBannerText.orEmpty(),
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }

    // Sticker Picker Dialog
    if (showStickerSheet) {
        AlertDialog(
            onDismissRequest = { showStickerSheet = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "✨ Pick a Sticker Stamp",
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
            },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier.height(270.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ColoringStudioCatalog.stickerStamps) { stamp ->
                        Surface(
                            modifier = Modifier
                                .size(52.dp)
                                .bouncyClick(scaleDown = 0.9f) {
                                    activeSticker = stamp
                                    showStickerSheet = false
                                    voiceEngine.playSparkleChime()
                                    voiceEngine.speak(stamp.label)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = stamp.emoji, fontSize = 26.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStickerSheet = false }) {
                    Text("Close", fontFamily = GoogleSansFamily, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// =========================================================================================
// MODE 2: NEON GLOW & KALEIDOSCOPE STUDIO
// =========================================================================================
@Composable
fun NeonGlowStudioScreen(
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { NeonGlowCanvasEngine(760, 1040) }
    var renderVersion by remember { mutableIntStateOf(0) }
    var selectedColor by remember { mutableStateOf(ColoringStudioCatalog.neonColors[0].second) }
    var isRainbow by remember { mutableStateOf(true) }
    var symmetryFolds by remember { mutableIntStateOf(1) } // 1, 2, 4, 6
    var isStarStampMode by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var lastNorm by remember { mutableStateOf<Offset?>(null) }
    var toastMsg by remember { mutableStateOf<String?>(null) }
    var rewarded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070814))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    bgColor = Color(0xFFEC4899),
                    contentDesc = "Back",
                    onClick = onBack
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "✨ Neon Glow Studio",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Text(
                        text = if (symmetryFolds == 1) "Draw luminous neon art!" else "${symmetryFolds}× Kaleidoscope Magic!",
                        fontFamily = GoogleSansFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFFC084FC)
                    )
                }
                StudioCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    bgColor = Color(0xFF9333EA),
                    contentDesc = "Undo",
                    onClick = {
                        if (engine.undo()) {
                            voiceEngine.playTapSound()
                            renderVersion++
                        }
                    }
                )
                StudioCircleIconButton(
                    icon = Icons.Default.DeleteOutline,
                    bgColor = Color(0xFFF97316),
                    contentDesc = "Clear",
                    onClick = {
                        engine.clear(pushUndo = true)
                        voiceEngine.playTapSound()
                        renderVersion++
                    }
                )
                StudioCircleIconButton(
                    icon = Icons.Default.PhotoCamera,
                    bgColor = Color(0xFF22C55E),
                    contentDesc = "Save",
                    onClick = {
                        if (ColoringGalleryStorage.saveArtwork(context, engine.bitmap, "Neon_Glow")) {
                            voiceEngine.playSparkleChime()
                            if (!rewarded) {
                                rewarded = true
                                onAwardStars(15)
                                toastMsg = "Neon Art Saved! +15 ⭐"
                            } else {
                                toastMsg = "Saved to My Art Gallery! ✨"
                            }
                            scope.launch {
                                delay(2400)
                                toastMsg = null
                            }
                        }
                    }
                )
            }

            // Symmetry & Star Stamp Mode Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(1 to "Free", 2 to "Mirror 2×", 4 to "4× Star", 6 to "6× Magic").forEach { (folds, label) ->
                    val active = !isStarStampMode && symmetryFolds == folds
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bouncyClick(scaleDown = 0.93f) {
                                isStarStampMode = false
                                symmetryFolds = folds
                                voiceEngine.playTapSound()
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) Color(0xFF9333EA) else Color(0xFF1E1B4B),
                        border = BorderStroke(1.2.dp, if (active) Color(0xFFE879F9) else Color(0xFF4C1D95))
                    ) {
                        Text(
                            text = label,
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.bouncyClick(scaleDown = 0.93f) {
                        isStarStampMode = !isStarStampMode
                        voiceEngine.playSparkleChime()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isStarStampMode) Color(0xFFEAB308) else Color(0xFF1E1B4B),
                    border = BorderStroke(1.2.dp, Color(0xFFFDE047))
                ) {
                    Text(
                        text = "⭐ Stamp",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = if (isStarStampMode) Color.Black else Color(0xFFFDE047),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Luminous Jet-Black Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.dp, Color(0xFF7C3AED), RoundedCornerShape(24.dp))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(selectedColor, isRainbow, symmetryFolds, isStarStampMode) {
                        detectTapGestures { pos ->
                            val nx = (pos.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (pos.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            if (isStarStampMode) {
                                val c = if (isRainbow) ColoringStudioCatalog.neonColors.random().second.toArgb() else selectedColor.toArgb()
                                engine.drawNeonStarStamp(nx, ny, c)
                                voiceEngine.playSparkleChime()
                            } else {
                                engine.pushUndo()
                                engine.drawNeonSegment(nx, ny, nx + 0.001f, ny + 0.001f, selectedColor.toArgb(), isRainbow, 13f, symmetryFolds)
                            }
                            renderVersion++
                        }
                    }
                    .pointerInput(selectedColor, isRainbow, symmetryFolds, isStarStampMode) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                if (isStarStampMode) return@detectDragGestures
                                engine.pushUndo()
                                val nx = (pos.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (pos.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                lastNorm = Offset(nx, ny)
                                engine.drawNeonSegment(nx, ny, nx + 0.001f, ny + 0.001f, selectedColor.toArgb(), isRainbow, 13f, symmetryFolds)
                                renderVersion++
                            },
                            onDrag = { change, _ ->
                                if (isStarStampMode) return@detectDragGestures
                                change.consume()
                                val nx = (change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val prev = lastNorm ?: Offset(nx, ny)
                                engine.drawNeonSegment(prev.x, prev.y, nx, ny, selectedColor.toArgb(), isRainbow, 13f, symmetryFolds)
                                lastNorm = Offset(nx, ny)
                                renderVersion++
                            },
                            onDragEnd = { lastNorm = null },
                            onDragCancel = { lastNorm = null }
                        )
                    }
            ) {
                val tick = renderVersion
                Canvas(modifier = Modifier.fillMaxSize()) {
                    @Suppress("UNUSED_EXPRESSION")
                    tick
                    drawImage(
                        image = engine.bitmap.asImageBitmap(),
                        dstSize = androidx.compose.ui.unit.IntSize(
                            size.width.toInt().coerceAtLeast(1),
                            size.height.toInt().coerceAtLeast(1)
                        )
                    )
                }
            }

            // Glowing Neon Color Palette Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF15172E),
                border = BorderStroke(1.5.dp, Color(0xFF4C1D95))
            ) {
                LazyRow(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .size(if (isRainbow) 42.dp else 36.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.sweepGradient(
                                        listOf(Color(0xFFFF2E93), Color(0xFFFFEA00), Color(0xFF39FF14), Color(0xFF00F0FF), Color(0xFFBC13FE), Color(0xFFFF2E93))
                                    )
                                )
                                .border(if (isRainbow) 3.dp else 1.5.dp, Color.White, CircleShape)
                                .clickable {
                                    isRainbow = true
                                    voiceEngine.playSparkleChime()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🌈", fontSize = 16.sp)
                        }
                    }
                    items(ColoringStudioCatalog.neonColors) { (_, col) ->
                        val sel = !isRainbow && selectedColor == col
                        Box(
                            modifier = Modifier
                                .size(if (sel) 42.dp else 36.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(if (sel) 3.dp else 1.5.dp, Color.White, CircleShape)
                                .clickable {
                                    isRainbow = false
                                    selectedColor = col
                                    voiceEngine.playTapSound()
                                }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = toastMsg != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            Surface(shape = RoundedCornerShape(50), color = Color(0xFF9333EA)) {
                Text(
                    text = toastMsg.orEmpty(),
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

// =========================================================================================
// MODE 4: BEACH SAND DRAWING + ANIMATED OCEAN WAVE WASH-AWAY
// =========================================================================================
@Composable
fun BeachSandStudioScreen(
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { BeachSandCanvasEngine(760, 1040) }
    var renderVersion by remember { mutableIntStateOf(0) }
    var activeBeachStamp by remember { mutableStateOf<String?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var lastNorm by remember { mutableStateOf<Offset?>(null) }
    val waveProgress = remember { Animatable(0f) } // 0 -> 1 (rolls up and washes sand!) -> 0
    var toastMsg by remember { mutableStateOf<String?>(null) }
    var rewarded by remember { mutableStateOf(false) }

    val beachStamps = remember {
        listOf("🐚" to "Shell", "⭐" to "Starfish", "🦀" to "Crab", "🌴" to "Palm", "⚓" to "Anchor", "🐢" to "Turtle")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0284C7))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    bgColor = Color(0xFFEC4899),
                    contentDesc = "Back",
                    onClick = onBack
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🏖️ Beach Sand Studio",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Draw with your finger & wash with ocean waves!",
                        fontFamily = GoogleSansFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFFE0F2FE)
                    )
                }

                // Animated Ocean Wave Wash Button
                Surface(
                    modifier = Modifier.bouncyClick(scaleDown = 0.92f) {
                        scope.launch {
                            voiceEngine.playOceanWaveSound()
                            waveProgress.snapTo(0f)
                            waveProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                            engine.resetSand()
                            renderVersion++
                            waveProgress.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
                        }
                    },
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF38BDF8),
                    border = BorderStroke(2.dp, Color.White)
                ) {
                    Text(
                        text = "🌊 Wave",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                StudioCircleIconButton(
                    icon = Icons.Default.PhotoCamera,
                    bgColor = Color(0xFF22C55E),
                    contentDesc = "Save Sand Art",
                    onClick = {
                        if (ColoringGalleryStorage.saveArtwork(context, engine.bitmap, "Beach_Sand")) {
                            voiceEngine.playSuccessChime()
                            if (!rewarded) {
                                rewarded = true
                                onAwardStars(15)
                                toastMsg = "Sand Art Saved! +15 ⭐"
                            } else {
                                toastMsg = "Saved to My Art Gallery! 🏖️"
                            }
                            scope.launch {
                                delay(2400)
                                toastMsg = null
                            }
                        }
                    }
                )
            }

            // Sand Canvas with Animated Translucent Sea Wave Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .border(3.dp, Color(0xFFFDE68A), RoundedCornerShape(24.dp))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(activeBeachStamp) {
                        detectTapGestures { pos ->
                            val nx = (pos.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (pos.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            if (activeBeachStamp != null) {
                                engine.stampBeachItem(nx, ny, activeBeachStamp!!)
                                voiceEngine.playPaintSplashSound()
                            } else {
                                engine.carveSandStroke(nx, ny, nx + 0.002f, ny + 0.002f)
                            }
                            renderVersion++
                        }
                    }
                    .pointerInput(activeBeachStamp) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                if (activeBeachStamp != null) return@detectDragGestures
                                val nx = (pos.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (pos.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                lastNorm = Offset(nx, ny)
                                engine.carveSandStroke(nx, ny, nx + 0.002f, ny + 0.002f)
                                renderVersion++
                            },
                            onDrag = { change, _ ->
                                if (activeBeachStamp != null) return@detectDragGestures
                                change.consume()
                                val nx = (change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val prev = lastNorm ?: Offset(nx, ny)
                                engine.carveSandStroke(prev.x, prev.y, nx, ny)
                                lastNorm = Offset(nx, ny)
                                renderVersion++
                            },
                            onDragEnd = { lastNorm = null },
                            onDragCancel = { lastNorm = null }
                        )
                    }
            ) {
                val tick = renderVersion
                Canvas(modifier = Modifier.fillMaxSize()) {
                    @Suppress("UNUSED_EXPRESSION")
                    tick
                    drawImage(
                        image = engine.bitmap.asImageBitmap(),
                        dstSize = androidx.compose.ui.unit.IntSize(
                            size.width.toInt().coerceAtLeast(1),
                            size.height.toInt().coerceAtLeast(1)
                        )
                    )
                    // Ocean Wave Wash-Away Overlay
                    val wp = waveProgress.value
                    if (wp > 0.01f) {
                        val waveTop = size.height * (1f - wp * 1.12f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    Color(0xFF38BDF8).copy(alpha = 0.85f),
                                    Color(0xFF0284C7).copy(alpha = 0.92f)
                                ),
                                startY = waveTop,
                                endY = size.height
                            ),
                            topLeft = Offset(0f, waveTop),
                            size = androidx.compose.ui.geometry.Size(size.width, (size.height - waveTop).coerceAtLeast(0f))
                        )
                    }
                }
            }

            // Bottom Sand Finger / Beach Stamps Selector
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFEF3C7),
                border = BorderStroke(2.dp, Color(0xFFF59E0B))
            ) {
                LazyRow(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        val sel = activeBeachStamp == null
                        Surface(
                            modifier = Modifier.bouncyClick(scaleDown = 0.93f) {
                                activeBeachStamp = null
                                voiceEngine.playTapSound()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (sel) Color(0xFFD97706) else Color.White
                        ) {
                            Text(
                                text = "👆 Draw",
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (sel) Color.White else SeekhTextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    items(beachStamps) { (emoji, label) ->
                        val sel = activeBeachStamp == emoji
                        Surface(
                            modifier = Modifier.bouncyClick(scaleDown = 0.93f) {
                                activeBeachStamp = emoji
                                voiceEngine.playTapSound()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (sel) Color(0xFF0284C7) else Color.White
                        ) {
                            Text(
                                text = "$emoji $label",
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (sel) Color.White else SeekhTextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = toastMsg != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            Surface(shape = RoundedCornerShape(50), color = Color(0xFF0369A1)) {
                Text(
                    text = toastMsg.orEmpty(),
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

// =========================================================================================
// MODE 5: MANDALA TAP-TO-FILL STUDIO (6 Procedural High-Res Geometric Mandalas)
// =========================================================================================
@Composable
fun MandalaColoringStudioScreen(
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeMandalaIdx by remember { mutableIntStateOf(0) }
    val activeMandala = ColoringStudioCatalog.mandalaNames[activeMandalaIdx]
    val engine = remember(activeMandala.first) {
        ColoringCanvasEngine(760, 1040).apply {
            loadProceduralMandala(activeMandala.first)
        }
    }
    var renderVersion by remember { mutableIntStateOf(0) }
    var selectedColor by remember { mutableStateOf(ColoringStudioCatalog.studioColors[0].second) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var toastMsg by remember { mutableStateOf<String?>(null) }
    var rewarded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F766E))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    bgColor = Color(0xFFEC4899),
                    contentDesc = "Back",
                    onClick = onBack
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🌸 ${activeMandala.second}",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Tap any petal or gem to fill with color!",
                        fontFamily = GoogleSansFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFFCCFBF1)
                    )
                }
                StudioCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    bgColor = Color(0xFFF472B6),
                    contentDesc = "Undo",
                    onClick = {
                        if (engine.undo()) {
                            voiceEngine.playTapSound()
                            renderVersion++
                        }
                    }
                )
                StudioCircleIconButton(
                    icon = Icons.Default.DeleteOutline,
                    bgColor = Color(0xFFF97316),
                    contentDesc = "Reset",
                    onClick = {
                        engine.clearPaint(pushUndo = true)
                        voiceEngine.playTapSound()
                        renderVersion++
                    }
                )
                StudioCircleIconButton(
                    icon = Icons.Default.PhotoCamera,
                    bgColor = Color(0xFF22C55E),
                    contentDesc = "Save",
                    onClick = {
                        val out = engine.exportFinalComposite()
                        val ok = ColoringGalleryStorage.saveArtwork(context, out, "Mandala_${activeMandala.second}")
                        out.recycle()
                        if (ok) {
                            voiceEngine.playClappingSound()
                            if (!rewarded) {
                                rewarded = true
                                onAwardStars(15)
                                toastMsg = "Mandala Saved! +15 ⭐"
                            } else {
                                toastMsg = "Saved to My Art Gallery! 🌸"
                            }
                            scope.launch {
                                delay(2400)
                                toastMsg = null
                            }
                        }
                    }
                )
            }

            // Mandala Pattern Selector Pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ColoringStudioCatalog.mandalaNames.indices.toList()) { idx ->
                    val item = ColoringStudioCatalog.mandalaNames[idx]
                    val sel = idx == activeMandalaIdx
                    Surface(
                        modifier = Modifier.bouncyClick(scaleDown = 0.93f) {
                            activeMandalaIdx = idx
                            voiceEngine.playTapSound()
                        },
                        shape = RoundedCornerShape(50),
                        color = if (sel) Color(0xFFFDE047) else Color(0xFF115E59)
                    ) {
                        Text(
                            text = item.second,
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (sel) Color(0xFF1E293B) else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Tap-to-Fill Mandala Canvas
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(selectedColor, activeMandalaIdx) {
                            detectTapGestures { pos ->
                                val nx = (pos.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (pos.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                if (engine.floodFillAt(nx, ny, selectedColor.toArgb())) {
                                    voiceEngine.playPaintSplashSound()
                                    renderVersion++
                                }
                            }
                        }
                ) {
                    val tick = renderVersion
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        @Suppress("UNUSED_EXPRESSION")
                        tick
                        val dstSize = androidx.compose.ui.unit.IntSize(
                            size.width.toInt().coerceAtLeast(1),
                            size.height.toInt().coerceAtLeast(1)
                        )
                        drawImage(image = engine.paintBitmap.asImageBitmap(), dstSize = dstSize)
                        drawImage(image = engine.lineArtOverlay.asImageBitmap(), dstSize = dstSize)
                    }
                }
            }

            // Vibrant Color Palette Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White
            ) {
                LazyRow(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ColoringStudioCatalog.studioColors) { (_, col) ->
                        val sel = selectedColor == col
                        Box(
                            modifier = Modifier
                                .size(if (sel) 42.dp else 36.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(if (sel) 3.5.dp else 1.5.dp, if (sel) Color(0xFF0F172A) else Color(0xFFE2E8F0), CircleShape)
                                .clickable {
                                    selectedColor = col
                                    voiceEngine.playTapSound()
                                }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = toastMsg != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            Surface(shape = RoundedCornerShape(50), color = Color(0xFF15803D)) {
                Text(
                    text = toastMsg.orEmpty(),
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

// =========================================================================================
// MY ART GALLERY SCREEN
// =========================================================================================
@Composable
fun MyArtGalleryStudioScreen(
    voiceEngine: SeekhVoiceAndAudioEngine,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(ColoringGalleryStorage.loadSavedArtworks(context)) }
    var selectedArtwork by remember { mutableStateOf<SavedArtworkEntry?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F3FF))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF7C3AED))
            ) {
                StudioTopBar(
                    title = "🖼️ My Art Gallery",
                    subtitle = "${items.size} saved masterpiece${if (items.size == 1) "" else "s"}",
                    onBack = onBack
                )
            }

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        shadowElevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "🎨", fontSize = 56.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Your Gallery is Waiting!",
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = SeekhTextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Color a drawing, paint neon glow art, or build pixel art — then tap the green Camera button to save it here!",
                                fontFamily = GoogleSansFamily,
                                fontSize = 13.5.sp,
                                color = SeekhTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items, key = { it.file.absolutePath }) { art ->
                        val bmp = remember(art.file.absolutePath) {
                            ColoringGalleryStorage.decodeThumbnail(art.file)
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClick(scaleDown = 0.95f) { selectedArtwork = art },
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            shadowElevation = 4.dp
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = art.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(126.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = art.title,
                                        fontFamily = GoogleSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = SeekhTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            ColoringGalleryStorage.deleteArtwork(art)
                                            items = ColoringGalleryStorage.loadSavedArtworks(context)
                                            voiceEngine.playTapSound()
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = SeekhCoralRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedArtwork?.let { art ->
        val fullBmp = remember(art.file.absolutePath) { ColoringGalleryStorage.decodeThumbnail(art.file) }
        AlertDialog(
            onDismissRequest = { selectedArtwork = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = art.title,
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                if (fullBmp != null) {
                    Image(
                        bitmap = fullBmp.asImageBitmap(),
                        contentDescription = art.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedArtwork = null },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                ) {
                    Text("Done", fontFamily = GoogleSansFamily, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// Shared Studio UI Helpers
@Composable
fun StudioTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudioCircleIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            bgColor = Color.White.copy(alpha = 0.25f),
            contentDesc = "Back",
            onClick = onBack
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = GoogleSansFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = Color.White
            )
            Text(
                text = subtitle,
                fontFamily = GoogleSansFamily,
                fontSize = 12.5.sp,
                color = Color.White.copy(alpha = 0.90f)
            )
        }
    }
}

@Composable
fun StudioCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bgColor: Color,
    contentDesc: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(42.dp)
            .bouncyClick(scaleDown = 0.9f, onClick = onClick),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
        shadowElevation = 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = Color.White,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}
