package com.tllstudio.smartlearn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ColoringLearnHubScreen(
    profile: LearnerProfile,
    selectedLanguage: LearningLanguageOption,
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit,
    onStarClick: () -> Unit,
    onOpenMode: (ColoringStudioMode) -> Unit,
    onOpenGallery: () -> Unit,
    onSpeakText: (String) -> Unit
) {
    val context = LocalContext.current
    val savedArtworks = remember { ColoringGalleryStorage.loadSavedArtworks(context) }
    val allModes = remember { ColoringStudioMode.entries }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SeekhSurfaceGray)
    ) {
        // Creative Lavender-Violet Curved Header with Playful Doodle Motifs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF6D28D9),
                            Color(0xFF9333EA),
                            Color(0xFFA855F7)
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val doodleColor = Color.White.copy(alpha = 0.11f)
                val centers = listOf(
                    Offset(size.width * 0.12f, size.height * 0.30f),
                    Offset(size.width * 0.86f, size.height * 0.25f),
                    Offset(size.width * 0.28f, size.height * 0.78f),
                    Offset(size.width * 0.76f, size.height * 0.72f),
                    Offset(size.width * 0.54f, size.height * 0.18f)
                )
                centers.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = doodleColor,
                        radius = if (idx % 2 == 0) 34f else 22f,
                        center = pt,
                        style = Stroke(width = 4f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            SeekhMainTopBar(
                stars = profile.stars,
                avatarIndex = profile.avatarIndex,
                onMenuClick = onMenuClick,
                onStarClick = onStarClick,
                onProfileClick = onProfileClick,
                onSearchClick = null
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 132.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Studio Banner Card
                item {
                    val heroShape = RoundedCornerShape(26.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .softCardShadow(
                                elevation = 14.dp,
                                shape = heroShape,
                                spotColor = Color(0x4D6D28D9)
                            )
                            .bouncyClick(scaleDown = 0.97f) {
                                onSpeakText("Welcome to Coloring and Learn Studio! Pick a coloring book, neon glow, pixel art, tracing, or music island!")
                                onOpenMode(ColoringStudioMode.COLORING_BOOK)
                            },
                        shape = heroShape,
                        color = Color.White,
                        border = BorderStroke(1.5.dp, Color(0xFFE9D5FF))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFFFFFFFF),
                                            Color(0xFFFAF5FF),
                                            Color(0xFFFDF2F8)
                                        )
                                    )
                                )
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFF3E8FF)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color(0xFF7C3AED),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "COLORING & LEARN STUDIO",
                                            fontFamily = GoogleSansFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            color = Color(0xFF6D28D9),
                                            letterSpacing = 0.6.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Draw, Paint & Play!",
                                    fontFamily = GoogleSansFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 21.sp,
                                    color = SeekhTextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "24 coloring pages, neon glow, pixel art, sand draw, glitter tracing & musical island.",
                                    fontFamily = GoogleSansFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    color = SeekhTextSecondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF7C3AED)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Brush,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Start Coloring",
                                            fontFamily = GoogleSansFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            // Playful Spiral Sketchbook Mini Emblem
                            Box(
                                modifier = Modifier
                                    .size(90.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFFFDE047), Color(0xFFFB923C), Color(0xFFEC4899))
                                        )
                                    )
                                    .border(2.5.dp, Color.White, RoundedCornerShape(22.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(text = "🎨", fontSize = 36.sp)
                                    Text(
                                        text = "+15 ⭐",
                                        fontFamily = GoogleSansFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Section Title: Choose an Activity
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Choose an Activity",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = SeekhTextPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFF3E8FF)
                        ) {
                            Text(
                                text = "8 Modes • All Free",
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF7C3AED),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // 2-Column Stitched Activity Cards Grid (clean spacious layout)
                items(allModes.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { mode ->
                            ColoringActivityCard(
                                mode = mode,
                                onClick = { onOpenMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Quick Preview: Coloring Book Packs Strip
                item {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Coloring Collections",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = SeekhTextPrimary
                        )
                        Text(
                            text = "See all →",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF7C3AED),
                            modifier = Modifier.clickable { onOpenMode(ColoringStudioMode.COLORING_BOOK) }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(ColoringStudioCatalog.collections) { pack ->
                            Surface(
                                modifier = Modifier
                                    .width(126.dp)
                                    .bouncyClick(scaleDown = 0.94f) {
                                        onOpenMode(ColoringStudioMode.COLORING_BOOK)
                                    },
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                shadowElevation = 3.dp,
                                border = BorderStroke(1.5.dp, pack.coverColor.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(pack.secondaryColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (pack.previewAssetPath.isNotBlank()) {
                                            AssetWebpImage(
                                                assetPath = pack.previewAssetPath,
                                                contentDescription = pack.title,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(4.dp),
                                                contentScale = ContentScale.Fit
                                            )
                                        } else {
                                            Text(text = pack.emoji, fontSize = 34.sp)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${pack.emoji} ${pack.title}",
                                        fontFamily = GoogleSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = SeekhTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // My Art Gallery Banner Card
                item {
                    val galleryShape = RoundedCornerShape(22.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClick(scaleDown = 0.96f, onClick = onOpenGallery),
                        shape = galleryShape,
                        color = Color.White,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.2.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFEDE9FE)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Collections,
                                            contentDescription = "My Art Gallery",
                                            tint = Color(0xFF7C3AED),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "My Art Gallery",
                                            fontFamily = GoogleSansFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.5.sp,
                                            color = SeekhTextPrimary
                                        )
                                        Text(
                                            text = if (savedArtworks.isEmpty()) {
                                                "Tap the Camera button to save your drawings!"
                                            } else {
                                                "${savedArtworks.size} saved masterpiece${if (savedArtworks.size == 1) "" else "s"}"
                                            },
                                            fontFamily = GoogleSansFamily,
                                            fontSize = 12.sp,
                                            color = SeekhTextSecondary
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open Gallery",
                                    tint = Color(0xFF7C3AED)
                                )
                            }

                            if (savedArtworks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(savedArtworks.take(6)) { art ->
                                        val bmp = remember(art.file.absolutePath) {
                                            ColoringGalleryStorage.decodeThumbnail(art.file)
                                        }
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = art.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(width = 86.dp, height = 64.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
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

@Composable
private fun ColoringActivityCard(
    mode: ColoringStudioMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkCard = mode == ColoringStudioMode.NEON_GLOW
    val titleColor = if (isDarkCard) Color.White else SeekhTextPrimary
    val subColor = if (isDarkCard) Color(0xFFD8B4FE) else SeekhTextSecondary
    val shape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .height(164.dp)
            .softCardShadow(
                elevation = 8.dp,
                shape = shape,
                spotColor = mode.accentColor.copy(alpha = 0.25f)
            )
            .bouncyClick(scaleDown = 0.94f, onClick = onClick),
        shape = shape,
        color = mode.cardBgColor,
        border = BorderStroke(2.dp, mode.borderColor)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Signature playful dashed inner stitch border (inspired by Coloring & Learn)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                drawRoundRect(
                    color = mode.accentColor.copy(alpha = if (isDarkCard) 0.45f else 0.28f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()),
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isDarkCard) Color(0xFF312E81) else Color.White
                            )
                            .border(1.5.dp, mode.accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = mode.emoji, fontSize = 26.sp)
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = mode.accentColor.copy(alpha = if (isDarkCard) 0.35f else 0.14f)
                    ) {
                        Text(
                            text = mode.badge,
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (isDarkCard) Color.White else mode.accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = mode.title,
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = mode.subtitle,
                        fontFamily = GoogleSansFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        color = subColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(mode.accentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Open",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = "Play Now",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = if (isDarkCard) Color(0xFFE9D5FF) else mode.accentColor
                    )
                }
            }
        }
    }
}
