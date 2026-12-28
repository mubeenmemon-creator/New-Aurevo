package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ColorSwatchHexMap
import com.example.data.ProductImageCatalog
import com.example.data.StudioTemplate
import com.example.ui.theme.EditorialSerifFamily
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AurevoProductImage(
    imageKeyOrUri: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    colorFilter: ColorFilter? = null
) {
    val resId = ProductImageCatalog.resolveDrawable(imageKeyOrUri)
    val model: Any = resId ?: imageKeyOrUri
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId ?: R.drawable.img_collection_atelier)
    } else {
        null
    }

    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter ?: painterResource(R.drawable.img_collection_atelier),
        contentScale = contentScale,
        colorFilter = colorFilter,
        modifier = modifier
    )
}

@Composable
fun AurevoTopBar(
    isDark: Boolean,
    unreadNotifications: Int,
    cartCount: Int,
    onToggleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AUREVO",
                        fontFamily = EditorialSerifFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 5.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "ATELIER • AW26",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 2.4.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (unreadNotifications > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                }

                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onOpenCart,
                        modifier = Modifier.testTag("cart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingBag,
                            contentDescription = "Shopping bag",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (cartCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cartCount.coerceAtMost(99).toString(),
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}

private data class CampaignChapter(
    val title: String,
    val subtitle: String,
    val eyebrow: String,
    val imageKey: String,
    val targetCategory: String
)

private val CampaignChapters = listOf(
    CampaignChapter(
        title = "Silence in Motion",
        subtitle = "Draped cashmere & architectural wool tailored for quiet permanence.",
        eyebrow = "AW26 CAMPAIGN FILM • 01",
        imageKey = ProductImageCatalog.KEY_HERO,
        targetCategory = "Outerwear"
    ),
    CampaignChapter(
        title = "Monolith Overcoats",
        subtitle = "Brushed Italian virgin wool sculpted with clean peak lapels.",
        eyebrow = "ATELIER REEL • 02",
        imageKey = ProductImageCatalog.KEY_ATELIER,
        targetCategory = "Outerwear"
    ),
    CampaignChapter(
        title = "Noir Tailoring",
        subtitle = "Super 120s gabardine trousers paired with espresso calfskin.",
        eyebrow = "LOOKBOOK STUDY • 03",
        imageKey = ProductImageCatalog.KEY_TAILORED,
        targetCategory = "Tailoring"
    )
)

@Composable
fun VideoCampaignBanner(
    onExploreCategory: (String) -> Unit,
    onOpen3DStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeChapter by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var chapterProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, activeChapter) {
        if (!isPlaying) return@LaunchedEffect
        val steps = 80
        val stepDelay = 75L
        var current = (chapterProgress * steps).toInt()
        while (current < steps && isPlaying) {
            delay(stepDelay)
            current++
            chapterProgress = current / steps.toFloat()
        }
        if (isPlaying && current >= steps) {
            chapterProgress = 0f
            activeChapter = (activeChapter + 1) % CampaignChapters.size
        }
    }

    val motion = rememberInfiniteTransition(label = "ken_burns")
    val zoom by motion.animateFloat(
        initialValue = 1.03f,
        targetValue = 1.13f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "banner_zoom"
    )
    val panX by motion.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "banner_pan"
    )

    val chapter = CampaignChapters[activeChapter]

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 11f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0E0E10))
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        AnimatedContent(
            targetState = chapter,
            transitionSpec = {
                fadeIn(tween(700)) togetherWith fadeOut(tween(500))
            },
            label = "chapter_crossfade"
        ) { item ->
            AurevoProductImage(
                imageKeyOrUri = item.imageKey,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = if (isPlaying) zoom else 1.04f
                        scaleY = if (isPlaying) zoom else 1.04f
                        translationX = if (isPlaying) panX else 0f
                    }
            )
        }

        // Cinematic vignette scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.42f),
                        0.45f to Color.Black.copy(alpha = 0.12f),
                        1.0f to Color.Black.copy(alpha = 0.86f)
                    )
                )
        )

        // Top chapter scrubber bars + controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CampaignChapters.forEachIndexed { index, _ ->
                    val fill = when {
                        index < activeChapter -> 1f
                        index == activeChapter -> chapterProgress
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.30f))
                            .clickable {
                                activeChapter = index
                                chapterProgress = 0f
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fill)
                                .height(2.5.dp)
                                .background(Color(0xFFE5D3B3))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isPlaying) Color(0xFFE5D3B3) else Color.White.copy(alpha = 0.5f))
                        )
                        Text(
                            text = if (isPlaying) "LOOKBOOK FILM" else "PAUSED",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp
                        )
                    }
                }

                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier.testTag("banner_play_pause_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (isPlaying) "Pause campaign reel" else "Play campaign reel",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Editorial Overlay
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Text(
                text = chapter.eyebrow,
                color = Color(0xFFE5D3B3),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = chapter.title,
                color = Color.White,
                fontFamily = EditorialSerifFamily,
                fontSize = 31.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = chapter.subtitle,
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onExploreCategory(chapter.targetCategory) },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE5D3B3),
                        contentColor = Color(0xFF111113)
                    ),
                    modifier = Modifier.testTag("banner_shop_cta")
                ) {
                    Text(
                        text = "SHOP EDIT",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.ArrowOutward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Surface(
                    onClick = onOpen3DStudio,
                    color = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("banner_3d_cta")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewInAr,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "3D VIEW",
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Garment3DStage(
    imageKeyOrUri: String,
    productTitle: String,
    selectedColorName: String,
    template: StudioTemplate,
    autoSpin: Boolean,
    onToggleSpin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    var dragRotX by remember(template) { mutableFloatStateOf(template.defaultRotX) }
    var dragRotY by remember(template) { mutableFloatStateOf(template.defaultRotY) }

    val spinTransition = rememberInfiniteTransition(label = "turntable_spin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = -26f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spin_y"
    )

    val effectiveRotY by animateFloatAsState(
        targetValue = if (autoSpin) spinAngle else dragRotY,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "smooth_rot_y"
    )
    val effectiveRotX by animateFloatAsState(
        targetValue = dragRotX,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "smooth_rot_x"
    )
    val effectiveZoom by animateFloatAsState(
        targetValue = template.defaultZoom,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
        label = "smooth_zoom"
    )

    val accentColor = MaterialTheme.colorScheme.secondary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val stageBg = MaterialTheme.colorScheme.surfaceContainerLow

    val tintHex = ColorSwatchHexMap[selectedColorName]
    val garmentColorFilter = remember(selectedColorName) {
        if (tintHex == null) null
        else ColorFilter.tint(Color(tintHex).copy(alpha = 0.14f), BlendMode.SrcAtop)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceContainerHighest,
                        stageBg
                    )
                )
            )
            .border(0.75.dp, outlineColor, RoundedCornerShape(18.dp))
            .pointerInput(template, autoSpin) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    if (autoSpin) onToggleSpin()
                    dragRotY = (dragRotY + dragAmount.x * 0.28f).coerceIn(-38f, 38f)
                    dragRotX = (dragRotX - dragAmount.y * 0.22f).coerceIn(-24f, 24f)
                }
            }
    ) {
        // Architectural 3D Pedestal + Perspective Wireframe
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.84f
            val rx = size.width * 0.36f
            val ry = size.height * 0.085f

            if (template.showGrid) {
                val cols = 8
                for (i in 0..cols) {
                    val x = (size.width / cols) * i
                    drawLine(
                        color = outlineColor.copy(alpha = 0.45f),
                        start = Offset(x, 0f),
                        end = Offset(cx + (x - cx) * 1.18f, size.height),
                        strokeWidth = 1f
                    )
                }
                val rows = 6
                for (i in 1 until rows) {
                    val y = (size.height / rows) * i
                    drawLine(
                        color = outlineColor.copy(alpha = 0.35f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                }
            }

            // Turntable shadow oval
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.32f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rx
                ),
                topLeft = Offset(cx - rx * 0.85f, cy - ry * 0.7f),
                size = Size(rx * 1.7f, ry * 1.4f)
            )

            // Outer & inner orbital rings
            drawOval(
                color = accentColor.copy(alpha = 0.5f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 1.6f)
            )
            drawOval(
                color = accentColor.copy(alpha = 0.22f),
                topLeft = Offset(cx - rx * 1.18f, cy - ry * 1.25f),
                size = Size(rx * 2.36f, ry * 2.5f),
                style = Stroke(width = 1f)
            )

            // Orbit marker dot synced with Y angle
            val rad = Math.toRadians((effectiveRotY * 2.4).toDouble())
            val dotX = cx + (cos(rad) * rx).toFloat()
            val dotY = cy + (sin(rad) * ry).toFloat()
            drawCircle(color = accentColor, radius = 4.5f, center = Offset(dotX, dotY))
        }

        // 3D Perspective Garment Card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 36.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(3f / 4f)
                    .graphicsLayer {
                        cameraDistance = 12f * density
                        rotationX = effectiveRotX
                        rotationY = effectiveRotY
                        scaleX = effectiveZoom
                        scaleY = effectiveZoom
                        shadowElevation = 28f
                        shape = RoundedCornerShape(14.dp)
                        clip = true
                    }
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.45f),
                                accentColor.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.2f)
                            )
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                AurevoProductImage(
                    imageKeyOrUri = imageKeyOrUri,
                    contentDescription = "$productTitle 3D view",
                    contentScale = ContentScale.Crop,
                    colorFilter = garmentColorFilter,
                    modifier = Modifier.fillMaxSize()
                )

                // Specular lighting sheen synced with tilt angle
                val sheenOffset = (effectiveRotY / 38f) * 240f
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                start = Offset(120f + sheenOffset, 0f),
                                end = Offset(420f + sheenOffset, 600f)
                            )
                        )
                )
            }
        }

        // Top template badge & angle readout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.5.dp, outlineColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${template.title.uppercase()} • ${effectiveRotY.toInt()}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onToggleSpin,
                    modifier = Modifier.testTag("studio_toggle_spin_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(0.5.dp, outlineColor),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (autoSpin) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (autoSpin) "Pause rotation" else "Auto rotate 3D",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        dragRotX = template.defaultRotX
                        dragRotY = template.defaultRotY
                    },
                    modifier = Modifier.testTag("studio_reset_angle_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(0.5.dp, outlineColor),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Reset 3D angle",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom hint pill
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(0.5.dp, outlineColor),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = "DRAG TO ORBIT • $selectedColorName",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.3.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}
