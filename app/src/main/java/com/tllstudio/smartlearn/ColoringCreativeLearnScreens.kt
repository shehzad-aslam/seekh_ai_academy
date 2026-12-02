package com.tllstudio.smartlearn

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// =========================================================================================
// MODE 3: PIXEL ART STUDIO (10 Cute Pixel Templates + Free Grid + Color-by-Number Guide!)
// =========================================================================================
@Composable
fun PixelArtStudioScreen(
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTemplateIdx by remember { mutableIntStateOf(0) }
    val template = ColoringStudioCatalog.pixelTemplates[activeTemplateIdx]
    val gridN = template.gridSize

    val paintedCells = remember(template.id) {
        mutableStateListOf<Color?>().apply { repeat(gridN * gridN) { add(null) } }
    }
    var selectedPaletteIndex by remember(template.id) { mutableIntStateOf(0) }
    var showNumberHints by remember { mutableStateOf(true) }
    var isEraser by remember { mutableStateOf(false) }
    var gridPixelSize by remember { mutableStateOf(IntSize(1, 1)) }
    var completedCelebrated by remember(template.id) { mutableStateOf(false) }
    var toastMsg by remember { mutableStateOf<String?>(null) }

    val targetCellsCount = remember(template.id) {
        template.rows.sumOf { row -> row.count { it != '0' } }
    }
    val matchedCellsCount by remember {
        derivedStateOf {
            if (targetCellsCount == 0) 0
            else {
                var matched = 0
                for (r in 0 until gridN) {
                    for (c in 0 until gridN) {
                        val code = template.rows[r][c] - '0'
                        if (code > 0 && paintedCells[r * gridN + c] == template.palette[(code - 1).coerceIn(0, template.palette.lastIndex)]) {
                            matched++
                        }
                    }
                }
                matched
            }
        }
    }

    LaunchedEffect(matchedCellsCount, targetCellsCount) {
        if (targetCellsCount > 0 && matchedCellsCount == targetCellsCount && !completedCelebrated) {
            completedCelebrated = true
            voiceEngine.playClappingSound()
            voiceEngine.speak("Awesome! You completed the ${template.title} pixel art!")
            onAwardStars(20)
            toastMsg = "🎉 ${template.title} Complete! +20 ⭐"
            delay(2800)
            toastMsg = null
        }
    }

    fun paintAtOffset(offset: Offset) {
        val w = gridPixelSize.width.coerceAtLeast(1).toFloat()
        val h = gridPixelSize.height.coerceAtLeast(1).toFloat()
        val col = ((offset.x / w) * gridN).toInt().coerceIn(0, gridN - 1)
        val row = ((offset.y / h) * gridN).toInt().coerceIn(0, gridN - 1)
        val idx = row * gridN + col
        val targetColor = if (isEraser) null else template.palette[selectedPaletteIndex.coerceIn(0, template.palette.lastIndex)]
        if (paintedCells[idx] != targetColor) {
            paintedCells[idx] = targetColor
            voiceEngine.playTapSound()
        }
    }

    fun exportPixelArtBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(android.graphics.Color.WHITE)
        val cellPx = 600f / gridN
        val fillP = AndroidPaint()
        val gridP = AndroidPaint().apply {
            color = android.graphics.Color.rgb(226, 232, 240)
            style = AndroidPaint.Style.STROKE
            strokeWidth = 2f
        }
        for (r in 0 until gridN) {
            for (col in 0 until gridN) {
                val color = paintedCells[r * gridN + col]
                if (color != null) {
                    fillP.color = color.toArgb()
                    c.drawRect(col * cellPx, r * cellPx, (col + 1) * cellPx, (r + 1) * cellPx, fillP)
                }
                c.drawRect(col * cellPx, r * cellPx, (col + 1) * cellPx, (r + 1) * cellPx, gridP)
            }
        }
        return bmp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFBE123C))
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
                        text = "${template.emoji} Pixel Art: ${template.title}",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.5.sp,
                        color = Color.White
                    )
                    val progressText = if (targetCellsCount > 0) {
                        "${(matchedCellsCount * 100 / targetCellsCount)}% matched • Tap or drag cells"
                    } else {
                        "Free Pixel Canvas • Create anything!"
                    }
                    Text(
                        text = progressText,
                        fontFamily = GoogleSansFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFFFFE4E6)
                    )
                }
                if (targetCellsCount > 0) {
                    StudioCircleIconButton(
                        icon = if (showNumberHints) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        bgColor = Color(0xFF8B5CF6),
                        contentDesc = "Toggle Hint",
                        onClick = {
                            showNumberHints = !showNumberHints
                            voiceEngine.playTapSound()
                        }
                    )
                }
                StudioCircleIconButton(
                    icon = Icons.Default.DeleteOutline,
                    bgColor = Color(0xFFF97316),
                    contentDesc = "Clear Grid",
                    onClick = {
                        for (i in paintedCells.indices) paintedCells[i] = null
                        completedCelebrated = false
                        voiceEngine.playTapSound()
                    }
                )
                StudioCircleIconButton(
                    icon = Icons.Default.PhotoCamera,
                    bgColor = Color(0xFF22C55E),
                    contentDesc = "Save",
                    onClick = {
                        val bmp = exportPixelArtBitmap()
                        val ok = ColoringGalleryStorage.saveArtwork(context, bmp, "Pixel_${template.title}")
                        bmp.recycle()
                        if (ok) {
                            voiceEngine.playSuccessChime()
                            toastMsg = "Pixel Art Saved to Gallery! 🧩"
                            scope.launch {
                                delay(2200)
                                toastMsg = null
                            }
                        }
                    }
                )
            }

            // Template Carousel
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(ColoringStudioCatalog.pixelTemplates) { idx, tpl ->
                    val sel = idx == activeTemplateIdx
                    Surface(
                        modifier = Modifier.bouncyClick(scaleDown = 0.93f) {
                            activeTemplateIdx = idx
                            isEraser = false
                            voiceEngine.playTapSound()
                        },
                        shape = RoundedCornerShape(50),
                        color = if (sel) Color(0xFFFDE047) else Color(0xFF881337)
                    ) {
                        Text(
                            text = "${tpl.emoji} ${tpl.title}",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (sel) Color(0xFF1E293B) else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Progress Bar for Guided Pixel Art
            if (targetCellsCount > 0) {
                LinearProgressIndicator(
                    progress = { (matchedCellsCount.toFloat() / targetCellsCount).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = Color(0xFFFDE047),
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }

            // Interactive Square Pixel Grid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .onSizeChanged { gridPixelSize = it }
                        .pointerInput(template.id, selectedPaletteIndex, isEraser) {
                            detectTapGestures { offset -> paintAtOffset(offset) }
                        }
                        .pointerInput(template.id, selectedPaletteIndex, isEraser) {
                            detectDragGestures(
                                onDragStart = { paintAtOffset(it) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    paintAtOffset(change.position)
                                }
                            )
                        },
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 10.dp,
                    border = BorderStroke(3.dp, Color.White)
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                        for (r in 0 until gridN) {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                for (c in 0 until gridN) {
                                    val idx = r * gridN + c
                                    val code = template.rows[r][c] - '0'
                                    val painted = paintedCells[idx]
                                    val hintColor = if (code > 0 && showNumberHints && painted == null) {
                                        template.palette[(code - 1).coerceIn(0, template.palette.lastIndex)].copy(alpha = 0.22f)
                                    } else Color.White

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .padding(0.7.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(painted ?: hintColor)
                                            .border(0.6.dp, Color(0xFFE2E8F0), RoundedCornerShape(3.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (code > 0 && showNumberHints && painted == null) {
                                            Text(
                                                text = "$code",
                                                fontFamily = GoogleSansFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = Color(0xFF475569)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Numbered Color Palette Bar + Eraser
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White
            ) {
                LazyRow(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(template.palette) { idx, col ->
                        val sel = !isEraser && selectedPaletteIndex == idx
                        Box(
                            modifier = Modifier
                                .size(if (sel) 46.dp else 40.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(if (sel) 3.5.dp else 1.5.dp, if (sel) Color(0xFF0F172A) else Color(0xFFCBD5E1), CircleShape)
                                .clickable {
                                    isEraser = false
                                    selectedPaletteIndex = idx
                                    voiceEngine.playTapSound()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = if (col == Color(0xFFFACC15) || col == Color(0xFFFEF08A) || col == Color(0xFFE2E8F0) || col == Color(0xFFFDE68A)) Color.Black else Color.White
                            )
                        }
                    }
                    item {
                        Surface(
                            modifier = Modifier.bouncyClick(scaleDown = 0.92f) {
                                isEraser = !isEraser
                                voiceEngine.playTapSound()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isEraser) Color(0xFF0F172A) else Color(0xFFF1F5F9)
                        ) {
                            Text(
                                text = "🧽 Erase",
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isEraser) Color.White else SeekhTextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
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
            Surface(shape = RoundedCornerShape(50), color = Color(0xFF15803D), shadowElevation = 8.dp) {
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
// MODE 6: GLITTER LETTER & NUMBER TRACING STUDIO (0-10 & A-Z Guided Sparkle Fill!)
// =========================================================================================
@Composable
fun GlitterTracingStudioScreen(
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showNumbersTab by remember { mutableStateOf(true) }
    val filteredSpecs = remember(showNumbersTab) {
        ColoringStudioCatalog.tracingSpecs.filter { it.isNumber == showNumbersTab }
    }
    var activeSpecIdx by remember(showNumbersTab) { mutableIntStateOf(0) }
    val spec = filteredSpecs[activeSpecIdx.coerceIn(0, filteredSpecs.lastIndex)]

    // Flatten strokes into dense normalized guide waypoints for accurate smooth glitter fill!
    val denseCheckpoints = remember(spec.symbol) {
        buildList {
            spec.strokes.forEach { stroke ->
                for (i in 0 until stroke.lastIndex) {
                    val (x1, y1) = stroke[i]
                    val (x2, y2) = stroke[i + 1]
                    val steps = 8
                    for (s in 0..steps) {
                        val t = s.toFloat() / steps
                        add(Offset(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t))
                    }
                }
            }
        }
    }

    var completedCheckpointCount by remember(spec.symbol) { mutableIntStateOf(0) }
    var isSpecComplete by remember(spec.symbol) { mutableStateOf(false) }
    var glitterThemeIndex by remember { mutableIntStateOf(0) }
    var boardSize by remember { mutableStateOf(IntSize(1, 1)) }

    val glitterPalettes = remember {
        listOf(
            "Pink Glitter" to listOf(Color(0xFFEC4899), Color(0xFFF472B6), Color(0xFFFCE7F3)),
            "Gold Sparkle" to listOf(Color(0xFFF59E0B), Color(0xFFFACC15), Color(0xFFFEF9C3)),
            "Ocean Magic" to listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFFE0F2FE)),
            "Rainbow Star" to listOf(Color(0xFF9333EA), Color(0xFFEC4899), Color(0xFFFACC15))
        )
    }

    val pulseAnim = rememberInfiniteTransition(label = "guide_pulse")
    val guideBallScale by pulseAnim.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "ball_scale"
    )

    LaunchedEffect(spec.symbol) {
        voiceEngine.speak("Trace ${spec.spokenName}! Follow the glowing ball.")
    }

    fun handleTracePointer(pos: Offset) {
        if (isSpecComplete || denseCheckpoints.isEmpty()) return
        val w = boardSize.width.coerceAtLeast(1).toFloat()
        val h = boardSize.height.coerceAtLeast(1).toFloat()
        val nx = pos.x / w
        val ny = pos.y / h

        // Allow advancing smoothly up to 5 waypoints ahead if finger is near the path
        var advanced = false
        val lookAheadEnd = (completedCheckpointCount + 5).coerceAtMost(denseCheckpoints.size)
        for (i in completedCheckpointCount until lookAheadEnd) {
            val pt = denseCheckpoints[i]
            val dist = hypot((nx - pt.x).toDouble(), (ny - pt.y).toDouble())
            if (dist < 0.12) {
                completedCheckpointCount = i + 1
                advanced = true
            }
        }
        if (advanced && completedCheckpointCount % 6 == 0) {
            voiceEngine.playSparkleChime()
        }
        if (completedCheckpointCount >= denseCheckpoints.size && !isSpecComplete) {
            isSpecComplete = true
            voiceEngine.playClappingSound()
            voiceEngine.speak("Fantastic! You traced ${spec.spokenName}!")
            onAwardStars(15)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF5B21B6), Color(0xFF7C3AED), Color(0xFF9333EA))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        text = "✏️ Glitter Tracing Studio",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Follow the rolling ball to paint with glitter!",
                        fontFamily = GoogleSansFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFFE9D5FF)
                    )
                }
                StudioCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    bgColor = Color(0xFF38BDF8),
                    contentDesc = "Speak",
                    onClick = { voiceEngine.speak(spec.spokenName) }
                )
                StudioCircleIconButton(
                    icon = Icons.Default.Refresh,
                    bgColor = Color(0xFFF97316),
                    contentDesc = "Retry",
                    onClick = {
                        completedCheckpointCount = 0
                        isSpecComplete = false
                        voiceEngine.playTapSound()
                    }
                )
            }

            // Switch: Numbers 0–10 vs Alphabet A–Z
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .bouncyClick(scaleDown = 0.95f) {
                            showNumbersTab = true
                            voiceEngine.playTapSound()
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (showNumbersTab) Color(0xFFFDE047) else Color.White.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "🔢 Numbers (0–10)",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = if (showNumbersTab) Color(0xFF1E1B4B) else Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 9.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .bouncyClick(scaleDown = 0.95f) {
                            showNumbersTab = false
                            voiceEngine.playTapSound()
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (!showNumbersTab) Color(0xFFFDE047) else Color.White.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "🔤 Alphabet (A–Z)",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = if (!showNumbersTab) Color(0xFF1E1B4B) else Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 9.dp)
                    )
                }
            }

            // Character Picker Pill Strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                itemsIndexed(filteredSpecs) { idx, item ->
                    val sel = idx == activeSpecIdx
                    Surface(
                        modifier = Modifier
                            .size(42.dp)
                            .bouncyClick(scaleDown = 0.9f) {
                                activeSpecIdx = idx
                                voiceEngine.playTapSound()
                            },
                        shape = CircleShape,
                        color = if (sel) Color(0xFFEC4899) else Color.White.copy(alpha = 0.92f),
                        border = BorderStroke(2.dp, if (sel) Color(0xFFFDE047) else Color.Transparent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = item.symbol,
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = if (sel) Color.White else Color(0xFF1E1B4B)
                            )
                        }
                    }
                }
            }

            // Signature Gold-Framed Coral Tracing Board (inspired by playstore_07.png!)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(34.dp),
                color = Color(0xFFF87171),
                border = BorderStroke(6.dp, Color(0xFFFACC15)),
                shadowElevation = 12.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .onSizeChanged { boardSize = it }
                        .pointerInput(spec.symbol) {
                            detectTapGestures { handleTracePointer(it) }
                        }
                        .pointerInput(spec.symbol) {
                            detectDragGestures(
                                onDragStart = { handleTracePointer(it) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    handleTracePointer(change.position)
                                }
                            )
                        }
                ) {
                    val palette = glitterPalettes[glitterThemeIndex].second
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val trackThickness = minOf(w, h) * 0.165f

                        // 1. Thick White Outline Track with Dark Border for Each Stroke
                        spec.strokes.forEach { stroke ->
                            if (stroke.size >= 2) {
                                val path = Path().apply {
                                    moveTo(stroke.first().first * w, stroke.first().second * h)
                                    for (i in 1 until stroke.size) {
                                        lineTo(stroke[i].first * w, stroke[i].second * h)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = Color(0xFF451A03),
                                    style = Stroke(width = trackThickness + 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    path = path,
                                    color = Color.White,
                                    style = Stroke(width = trackThickness, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }

                        // 2. Dotted Green Guide Path Dots inside the White Track
                        for (i in denseCheckpoints.indices step 2) {
                            val pt = denseCheckpoints[i]
                            if (i >= completedCheckpointCount) {
                                drawCircle(
                                    color = Color(0xFF22C55E),
                                    radius = 9f,
                                    center = Offset(pt.x * w, pt.y * h)
                                )
                                drawCircle(
                                    color = Color(0xFF14532D),
                                    radius = 9f,
                                    center = Offset(pt.x * w, pt.y * h),
                                    style = Stroke(width = 2.5f)
                                )
                            }
                        }

                        // 3. Sparkling Glitter Fill Trail along Completed Checkpoints!
                        if (completedCheckpointCount > 0) {
                            val rng = Random(spec.symbol.hashCode())
                            for (i in 0 until completedCheckpointCount) {
                                val pt = denseCheckpoints[i]
                                val cx = pt.x * w
                                val cy = pt.y * h
                                drawCircle(
                                    color = palette[0],
                                    radius = trackThickness * 0.48f,
                                    center = Offset(cx, cy)
                                )
                                // Glitter sparkle grains
                                for (g in 0 until 6) {
                                    val ang = rng.nextFloat() * 2f * PI.toFloat()
                                    val rad = rng.nextFloat() * trackThickness * 0.42f
                                    drawCircle(
                                        color = if (g % 2 == 0) palette[2] else palette[1],
                                        radius = rng.nextFloat() * 4.5f + 2f,
                                        center = Offset(cx + cos(ang) * rad, cy + sin(ang) * rad)
                                    )
                                }
                            }
                        }

                        // 4. Animated Rolling Rainbow Guide Ball at Current Next Checkpoint
                        if (!isSpecComplete && completedCheckpointCount < denseCheckpoints.size) {
                            val nextPt = denseCheckpoints[completedCheckpointCount]
                            val bx = nextPt.x * w
                            val by = nextPt.y * h
                            val r = 28f * guideBallScale
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0xFFFDE047), Color(0xFFEC4899), Color(0xFF3B82F6)),
                                    center = Offset(bx, by),
                                    radius = r
                                ),
                                radius = r,
                                center = Offset(bx, by)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = r,
                                center = Offset(bx, by),
                                style = Stroke(width = 4f)
                            )
                        }
                    }

                    // Completion Overlay + Next Button
                    if (isSpecComplete) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                                .bouncyClick(scaleDown = 0.94f) {
                                    activeSpecIdx = (activeSpecIdx + 1) % filteredSpecs.size
                                    voiceEngine.playTapSound()
                                },
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF16A34A),
                            border = BorderStroke(3.dp, Color.White),
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "🌟 Awesome! Next",
                                    fontFamily = GoogleSansFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Next",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Glitter Color Theme Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                glitterPalettes.forEachIndexed { idx, (label, cols) ->
                    val sel = idx == glitterThemeIndex
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bouncyClick(scaleDown = 0.93f) {
                                glitterThemeIndex = idx
                                voiceEngine.playSparkleChime()
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = cols[0],
                        border = BorderStroke(if (sel) 3.dp else 1.dp, Color.White)
                    ) {
                        Text(
                            text = label.substringBefore(" "),
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================================
// MODE 7: MUSICAL ISLAND (Singing Starfish Xylophone, Rainbow Bird Piano + Songs, Drum Kit!)
// =========================================================================================
@Composable
fun MusicalIslandStudioScreen(
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var activeInstrument by remember { mutableIntStateOf(0) } // 0=Starfish, 1=Piano, 2=Drums
    var lastPressedKey by remember { mutableIntStateOf(-1) }
    var crabBounceToggle by remember { mutableStateOf(false) }
    var notesPlayedCount by remember { mutableIntStateOf(0) }
    var awardedMusicStars by remember { mutableStateOf(false) }
    var activeSongName by remember { mutableStateOf<String?>(null) }
    var guidedNoteIndex by remember { mutableIntStateOf(-1) }

    val scaleNotes = remember {
        listOf(
            Triple("Do", 523.25, Color(0xFFEF4444)),
            Triple("Re", 587.33, Color(0xFFF97316)),
            Triple("Mi", 659.25, Color(0xFFFACC15)),
            Triple("Fa", 698.46, Color(0xFF22C55E)),
            Triple("Sol", 783.99, Color(0xFF06B6D4)),
            Triple("La", 880.00, Color(0xFF3B82F6)),
            Triple("Ti", 987.77, Color(0xFF9333EA)),
            Triple("Do+", 1046.50, Color(0xFFEC4899))
        )
    }

    val nurserySongs = remember {
        mapOf(
            "Twinkle Star" to listOf(0, 0, 4, 4, 5, 5, 4, 3, 3, 2, 2, 1, 1, 0),
            "Mary's Lamb" to listOf(2, 1, 0, 1, 2, 2, 2, 1, 1, 1, 2, 4, 4),
            "Happy Birthday" to listOf(0, 0, 1, 0, 3, 2, 0, 0, 1, 0, 4, 3)
        )
    }

    fun registerMusicPlay() {
        notesPlayedCount++
        crabBounceToggle = !crabBounceToggle
        if (notesPlayedCount == 12 && !awardedMusicStars) {
            awardedMusicStars = true
            onAwardStars(15)
        }
    }

    fun playDemoSong(name: String) {
        val melody = nurserySongs[name] ?: return
        activeSongName = name
        scope.launch {
            for (noteIdx in melody) {
                if (activeSongName != name) break
                guidedNoteIndex = noteIdx
                lastPressedKey = noteIdx
                val freq = scaleNotes[noteIdx].second
                if (activeInstrument == 0) voiceEngine.playXylophoneNote(freq) else voiceEngine.playPianoNote(freq)
                crabBounceToggle = !crabBounceToggle
                delay(380)
            }
            guidedNoteIndex = -1
            activeSongName = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFFFDE68A), Color(0xFF0284C7))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    onClick = {
                        activeSongName = null
                        onBack()
                    }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🎵 Musical Island",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Tap starfish, piano keys or drums to make music!",
                        fontFamily = GoogleSansFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFFE0F2FE)
                    )
                }
            }

            // 3 Switchable Instrument Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("⭐ Starfish", "🎹 Piano", "🥁 Drums").forEachIndexed { idx, label ->
                    val sel = activeInstrument == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bouncyClick(scaleDown = 0.94f) {
                                activeSongName = null
                                activeInstrument = idx
                                voiceEngine.playTapSound()
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (sel) Color(0xFFFDE047) else Color.White.copy(alpha = 0.25f),
                        border = BorderStroke(1.5.dp, Color.White)
                    ) {
                        Text(
                            text = label,
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = if (sel) Color(0xFF1E293B) else Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            }

            // Play Demo Nursery Songs Row (for Starfish & Piano)
            if (activeInstrument != 2) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(nurserySongs.keys.toList()) { song ->
                        val playing = activeSongName == song
                        Surface(
                            modifier = Modifier.bouncyClick(scaleDown = 0.93f) {
                                if (playing) activeSongName = null else playDemoSong(song)
                            },
                            shape = RoundedCornerShape(50),
                            color = if (playing) Color(0xFFEC4899) else Color.White
                        ) {
                            Text(
                                text = if (playing) "⏹ Stop $song" else "🎶 Play $song",
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (playing) Color.White else Color(0xFF0369A1),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Animated Mascot Stage (Dancing Crab / Singing Bird!)
            val mascotScale by animateFloatAsState(
                targetValue = if (crabBounceToggle) 1.15f else 0.96f,
                animationSpec = spring(dampingRatio = 0.45f),
                label = "mascot_bounce"
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.24f),
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "🌴", fontSize = 42.sp)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when (activeInstrument) {
                                0 -> "🦀"
                                1 -> "🐦"
                                else -> "🐊"
                            },
                            fontSize = 46.sp,
                            modifier = Modifier.scale(mascotScale)
                        )
                        Text(
                            text = if (lastPressedKey in scaleNotes.indices && activeInstrument != 2) {
                                "♪ ${scaleNotes[lastPressedKey].first} ♪"
                            } else "Tap & Groove!",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                    Text(text = "🌴", fontSize = 42.sp)
                }
            }

            // Active Playable Instrument Surface
            when (activeInstrument) {
                0 -> {
                    // SINGING STARFISH XYLOPHONE (Inspired by playstore_06.png!)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFFFEF3C7),
                        border = BorderStroke(3.dp, Color.White),
                        shadowElevation = 8.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            // Top Row: 3 Musical Seashells
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                listOf(
                                    Triple("🐚", 523.25, Color(0xFF84CC16)),
                                    Triple("🐚", 659.25, Color(0xFFEC4899)),
                                    Triple("🐚", 783.99, Color(0xFF9333EA))
                                ).forEach { (emoji, freq, col) ->
                                    Surface(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .bouncyClick(scaleDown = 0.86f) {
                                                voiceEngine.playXylophoneNote(freq)
                                                registerMusicPlay()
                                            },
                                        shape = CircleShape,
                                        color = col,
                                        border = BorderStroke(3.dp, Color.White),
                                        shadowElevation = 5.dp
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = emoji, fontSize = 30.sp)
                                        }
                                    }
                                }
                            }

                            // 2x4 Colorful Singing Starfish Grid
                            for (rowStart in listOf(0, 4)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (i in rowStart until rowStart + 4) {
                                        val (noteName, freq, col) = scaleNotes[i]
                                        val glowing = guidedNoteIndex == i
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(104.dp)
                                                .bouncyClick(scaleDown = 0.85f) {
                                                    lastPressedKey = i
                                                    voiceEngine.playXylophoneNote(freq)
                                                    registerMusicPlay()
                                                },
                                            shape = RoundedCornerShape(22.dp),
                                            color = col,
                                            border = BorderStroke(if (glowing) 4.dp else 2.5.dp, if (glowing) Color(0xFFFDE047) else Color.White),
                                            shadowElevation = 6.dp
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(text = "⭐", fontSize = 32.sp)
                                                Text(
                                                    text = noteName,
                                                    fontFamily = GoogleSansFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.sp,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // RAINBOW BIRD PIANO
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFF1E293B),
                        border = BorderStroke(3.dp, Color.White),
                        shadowElevation = 8.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            scaleNotes.forEachIndexed { idx, (noteName, freq, col) ->
                                val highlighted = guidedNoteIndex == idx
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .bouncyClick(scaleDown = 0.96f) {
                                            lastPressedKey = idx
                                            voiceEngine.playPianoNote(freq)
                                            registerMusicPlay()
                                        },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (highlighted) Color(0xFFFDE047) else col,
                                    border = BorderStroke(2.dp, Color.White)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "🎹  $noteName",
                                            fontFamily = GoogleSansFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp,
                                            color = if (highlighted) Color.Black else Color.White
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.85f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // FULL KIDS DRUM KIT (6 Real Synthesized Drums!)
                    val drums = remember {
                        listOf(
                            Triple("CRASH", "Crash Cymbal", Color(0xFFFACC15)),
                            Triple("HIHAT", "Hi-Hat", Color(0xFF38BDF8)),
                            Triple("TOM_HIGH", "High Tom", Color(0xFF22C55E)),
                            Triple("TOM_LOW", "Low Tom", Color(0xFF9333EA)),
                            Triple("SNARE", "Snare Drum", Color(0xFFEC4899)),
                            Triple("KICK", "Bass Kick", Color(0xFFEF4444))
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(3.dp, Color(0xFF38BDF8)),
                        shadowElevation = 8.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            drums.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { (type, label, col) ->
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .bouncyClick(scaleDown = 0.86f) {
                                                    voiceEngine.playDrumSound(type)
                                                    registerMusicPlay()
                                                },
                                            shape = CircleShape,
                                            color = col,
                                            border = BorderStroke(5.dp, Color.White),
                                            shadowElevation = 8.dp
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = if (type == "CRASH" || type == "HIHAT") "✨" else "🥁",
                                                    fontSize = 34.sp
                                                )
                                                Text(
                                                    text = label,
                                                    fontFamily = GoogleSansFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.sp,
                                                    color = if (col == Color(0xFFFACC15)) Color(0xFF1E293B) else Color.White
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
        }
    }
}

// =========================================================================================
// MODE 8: CREATIVE MATH FUN (1+2, 9-3, 8>2) & PICTURE MEMORY FLIP GAME
// =========================================================================================
@Composable
fun CreativeMathAndMemoryStudioScreen(
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    onBack: () -> Unit
) {
    var activeSubGame by remember { mutableIntStateOf(0) } // 0 = Visual Math Fun, 1 = Picture Memory Flip

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF15803D), Color(0xFF16A34A), Color(0xFFDCFCE7))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        text = "🧠 Math & Memory Fun",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Count, compare & match adorable cards!",
                        fontFamily = GoogleSansFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFFDCFCE7)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .bouncyClick(scaleDown = 0.94f) {
                            activeSubGame = 0
                            voiceEngine.playTapSound()
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (activeSubGame == 0) Color(0xFFFDE047) else Color.White.copy(alpha = 0.25f)
                ) {
                    Text(
                        text = "➕ Visual Math",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = if (activeSubGame == 0) Color(0xFF1E293B) else Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .bouncyClick(scaleDown = 0.94f) {
                            activeSubGame = 1
                            voiceEngine.playTapSound()
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (activeSubGame == 1) Color(0xFFFDE047) else Color.White.copy(alpha = 0.25f)
                ) {
                    Text(
                        text = "🃏 Memory Flip",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = if (activeSubGame == 1) Color(0xFF1E293B) else Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }

            if (activeSubGame == 0) {
                VisualKidsMathPanel(
                    voiceEngine = voiceEngine,
                    onAwardStars = onAwardStars,
                    modifier = Modifier.weight(1f)
                )
            } else {
                PictureMemoryFlipPanel(
                    voiceEngine = voiceEngine,
                    onAwardStars = onAwardStars,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private data class MathQuestionData(
    val mode: String, // "ADD", "SUB", "COMPARE"
    val left: Int,
    val right: Int,
    val emoji: String,
    val correctAnswer: String,
    val options: List<String>
)

@Composable
private fun VisualKidsMathPanel(
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val emojis = remember { listOf("🍎", "⭐", "🍓", "🧁", "🦋", "🎈") }
    var score by remember { mutableIntStateOf(0) }
    var feedbackText by remember { mutableStateOf<String?>(null) }

    fun generateQuestion(): MathQuestionData {
        val kind = Random.nextInt(3)
        val em = emojis.random()
        return when (kind) {
            0 -> { // Addition
                val a = Random.nextInt(1, 6)
                val b = Random.nextInt(1, 6)
                val ans = a + b
                val opts = mutableSetOf(ans)
                while (opts.size < 4) opts.add((ans + Random.nextInt(-3, 4)).coerceIn(1, 12))
                MathQuestionData("ADD", a, b, em, "$ans", opts.map { "$it" }.shuffled())
            }
            1 -> { // Subtraction
                val a = Random.nextInt(4, 10)
                val b = Random.nextInt(1, a)
                val ans = a - b
                val opts = mutableSetOf(ans)
                while (opts.size < 4) opts.add((ans + Random.nextInt(-2, 4)).coerceIn(0, 9))
                MathQuestionData("SUB", a, b, em, "$ans", opts.map { "$it" }.shuffled())
            }
            else -> { // Compare > < =
                val a = Random.nextInt(1, 9)
                val b = Random.nextInt(1, 9)
                val ans = when {
                    a > b -> ">"
                    a < b -> "<"
                    else -> "="
                }
                MathQuestionData("COMPARE", a, b, em, ans, listOf(">", "=", "<"))
            }
        }
    }

    var question by remember { mutableStateOf(generateQuestion()) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(50), color = Color(0xFFDCFCE7)) {
                    Text(
                        text = when (question.mode) {
                            "ADD" -> "Addition (+)"
                            "SUB" -> "Subtraction (−)"
                            else -> "Compare (> = <)"
                        },
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color(0xFF15803D),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = "⭐ Score: $score",
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = Color(0xFFD97706)
                )
            }

            // Equation & Visual Countable Emojis
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val opSymbol = when (question.mode) {
                    "ADD" -> "+"
                    "SUB" -> "−"
                    else -> "?"
                }
                Text(
                    text = if (question.mode == "COMPARE") {
                        "${question.left}   [ ? ]   ${question.right}"
                    } else {
                        "${question.left}  $opSymbol  ${question.right}  =  ?"
                    },
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 36.sp,
                    color = Color(0xFF1E1B4B)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFFF7ED),
                        border = BorderStroke(1.5.dp, Color(0xFFFDBA74))
                    ) {
                        Text(
                            text = question.emoji.repeat(question.left),
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .widthIn(min = 90.dp, max = 140.dp)
                                .padding(10.dp)
                        )
                    }
                    Text(
                        text = opSymbol,
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        color = Color(0xFFEA580C)
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFF0F9FF),
                        border = BorderStroke(1.5.dp, Color(0xFF7DD3FC))
                    ) {
                        Text(
                            text = question.emoji.repeat(question.right),
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .widthIn(min = 90.dp, max = 140.dp)
                                .padding(10.dp)
                        )
                    }
                }

                if (feedbackText != null) {
                    Text(
                        text = feedbackText!!,
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = if (feedbackText!!.startsWith("🎉")) Color(0xFF16A34A) else Color(0xFFDC2626)
                    )
                }
            }

            // Big Colorful Answer Choices
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val btnColors = listOf(Color(0xFF2563EB), Color(0xFF9333EA), Color(0xFFEA580C), Color(0xFF16A34A))
                question.options.forEachIndexed { idx, opt ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .bouncyClick(scaleDown = 0.9f) {
                                if (opt == question.correctAnswer) {
                                    score++
                                    voiceEngine.playSuccessChime()
                                    feedbackText = "🎉 Correct! Great job!"
                                    if (score % 3 == 0) onAwardStars(15)
                                    scope.launch {
                                        delay(850)
                                        feedbackText = null
                                        question = generateQuestion()
                                    }
                                } else {
                                    voiceEngine.playErrorTone()
                                    feedbackText = "Try counting again!"
                                }
                            },
                        shape = RoundedCornerShape(20.dp),
                        color = btnColors[idx % btnColors.size],
                        shadowElevation = 5.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = opt,
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 28.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class MemoryCardData(
    val id: Int,
    val emoji: String,
    val label: String,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

@Composable
private fun PictureMemoryFlipPanel(
    voiceEngine: SeekhVoiceAndAudioEngine,
    onAwardStars: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val pairsPool = remember {
        listOf("🐶" to "Dog", "🐱" to "Cat", "🦁" to "Lion", "🚀" to "Rocket", "🧁" to "Cupcake", "🦋" to "Butterfly")
    }

    fun buildShuffledDeck(): List<MemoryCardData> {
        var nextId = 0
        return (pairsPool + pairsPool).shuffled().map { (em, lbl) ->
            MemoryCardData(id = nextId++, emoji = em, label = lbl)
        }
    }

    var cards by remember { mutableStateOf(buildShuffledDeck()) }
    var firstFlippedIdx by remember { mutableStateOf<Int?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var moves by remember { mutableIntStateOf(0) }
    val allMatched = cards.all { it.isMatched }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Match all 6 pairs! • Moves: $moves",
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = SeekhTextPrimary
                )
                TextButton(onClick = {
                    cards = buildShuffledDeck()
                    firstFlippedIdx = null
                    moves = 0
                    voiceEngine.playTapSound()
                }) {
                    Text("🔄 New Game", fontFamily = GoogleSansFamily, fontWeight = FontWeight.ExtraBold)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(cards, key = { _, c -> c.id }) { idx, card ->
                    val showFront = card.isFaceUp || card.isMatched
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.95f)
                            .bouncyClick(scaleDown = 0.92f) {
                                if (isBusy || showFront) return@bouncyClick
                                voiceEngine.playTapSound()
                                val updated = cards.toMutableList()
                                updated[idx] = card.copy(isFaceUp = true)
                                cards = updated

                                val prevIdx = firstFlippedIdx
                                if (prevIdx == null) {
                                    firstFlippedIdx = idx
                                } else {
                                    moves++
                                    val prevCard = cards[prevIdx]
                                    if (prevCard.emoji == card.emoji) {
                                        voiceEngine.playSuccessChime()
                                        voiceEngine.speak(card.label)
                                        val matched = cards.toMutableList()
                                        matched[prevIdx] = prevCard.copy(isMatched = true)
                                        matched[idx] = card.copy(isFaceUp = true, isMatched = true)
                                        cards = matched
                                        firstFlippedIdx = null
                                        if (matched.all { it.isMatched }) {
                                            voiceEngine.playClappingSound()
                                            onAwardStars(20)
                                        }
                                    } else {
                                        isBusy = true
                                        scope.launch {
                                            delay(650)
                                            val reset = cards.toMutableList()
                                            reset[prevIdx] = reset[prevIdx].copy(isFaceUp = false)
                                            reset[idx] = reset[idx].copy(isFaceUp = false)
                                            cards = reset
                                            firstFlippedIdx = null
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                        shape = RoundedCornerShape(20.dp),
                        color = when {
                            card.isMatched -> Color(0xFFDCFCE7)
                            showFront -> Color(0xFFFEF9C3)
                            else -> Color(0xFF7C3AED)
                        },
                        border = BorderStroke(
                            2.dp,
                            when {
                                card.isMatched -> Color(0xFF22C55E)
                                showFront -> Color(0xFFFACC15)
                                else -> Color(0xFFA855F7)
                            }
                        ),
                        shadowElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (showFront) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(text = card.emoji, fontSize = 36.sp)
                                    Text(
                                        text = card.label,
                                        fontFamily = GoogleSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = SeekhTextPrimary
                                    )
                                }
                            } else {
                                Text(
                                    text = "?",
                                    fontFamily = GoogleSansFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 34.sp,
                                    color = Color(0xFFFDE047)
                                )
                            }
                        }
                    }
                }
            }

            if (allMatched) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF16A34A)
                ) {
                    Text(
                        text = "🎉 All Pairs Matched in $moves moves! +20 ⭐",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
