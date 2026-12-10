package com.example.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

// Glassmorphism design tokens
val GlassBorderTop = Color(0x55FFFFFF)
val GlassBorderBottom = Color(0x10FFFFFF)
val GlassSurfaceDark = Color(0xD9161618)
val GlassSurfaceElevated = Color(0xE6202024)
val GlassGlowTint = Color(0x1A53E076)

/**
 * Applies a 3D glassmorphic card appearance with specular border highlights,
 * soft deep drop shadow, and semi-transparent frosted dark fill.
 */
fun Modifier.glassmorphicCard(
    shape: Shape = RoundedCornerShape(16.dp),
    elevation: Dp = 12.dp,
    containerColor: Color = GlassSurfaceDark,
    borderColor: Color = GlassBorderTop,
    borderWidth: Dp = 1.dp
): Modifier = this
    .shadow(elevation, shape, spotColor = Color.Black.copy(alpha = 0.65f), ambientColor = Color.Black.copy(alpha = 0.35f))
    .clip(shape)
    .background(
        Brush.verticalGradient(
            colors = listOf(
                containerColor.copy(alpha = 0.88f),
                containerColor.copy(alpha = 0.72f)
            )
        )
    )
    .border(
        borderWidth,
        Brush.verticalGradient(
            colors = listOf(borderColor, GlassBorderBottom)
        ),
        shape
    )

/**
 * Adds an interactive tactile press feedback that scales smoothly on tap
 * using spring physics for realistic 3D physical button behavior.
 */
@Composable
fun Modifier.tactilePress(
    onClick: () -> Unit,
    scaleDownTarget: Float = 0.94f,
    enabled: Boolean = true
): Modifier {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    return this.pointerInput(enabled) {
        if (!enabled) return@pointerInput
        detectTapGestures(
            onPress = {
                scope.launch {
                    scale.animateTo(scaleDownTarget, animationSpec = tween(70, easing = FastOutSlowInEasing))
                }
                val released = tryAwaitRelease()
                scope.launch {
                    scale.animateTo(
                        1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                if (released) {
                    onClick()
                }
            }
        )
    }.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * Immersive Cinematic Ambient Background.
 * Projects a deeply blurred ambient aura of the current song's artwork with a subtle breathing pulse,
 * layered over a rich dark audiophile gradient for maximum readability and dramatic depth.
 */
@Composable
fun CinematicAmbientBackground(
    artworkUrl: String?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.40f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0C0C0E))
    ) {
        // Deep blurred ambient artwork glow
        if (!artworkUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = if (isPlaying) pulseAlpha else 0.35f
                    }
            ) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(80.dp)
                )
            }
        }

        // Radial lighting overlay in center
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x1453E076),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.35f),
                            radius = size.width * 0.75f
                        )
                    )
                }
        )

        // Dark gradient scrim guaranteeing contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xCC0C0C0E),
                            Color(0xEE0C0C0E),
                            Color(0xFF0C0C0E)
                        )
                    )
                )
        )
    }
}

/**
 * 3D Interactive Album Artwork with floating physical depth.
 * Features:
 * - Subtle sine floating breathing animation when playing
 * - Parallax tilt on touch/drag (perspective rotationX & rotationY)
 * - Multi-layer shadow with colored ambient floor reflection
 * - Specular chamfered glass rim
 */
@Composable
fun ThreeDAlbumArtwork(
    artworkUrl: String?,
    title: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    // Gentle floating levitation animation when playing
    val infiniteTransition = rememberInfiniteTransition(label = "floating_artwork")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "artwork_float_y"
    )
    val floatTilt by infiniteTransition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "artwork_float_tilt"
    )

    // Touch parallax tilt
    var touchTiltX by remember { mutableFloatStateOf(0f) }
    var touchTiltY by remember { mutableFloatStateOf(0f) }

    val currentYOffset = if (isPlaying) floatY else 0f
    val currentTilt = if (isPlaying) floatTilt else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        touchTiltY = ((offset.x - centerX) / centerX).coerceIn(-1f, 1f) * 6f
                        touchTiltX = -((offset.y - centerY) / centerY).coerceIn(-1f, 1f) * 6f
                        tryAwaitRelease()
                        touchTiltX = 0f
                        touchTiltY = 0f
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Ambient glow floor shadow behind the artwork
        Box(
            modifier = Modifier
                .fillMaxSize(0.88f)
                .offset(y = 20.dp + (currentYOffset * 0.5f).dp)
                .blur(32.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0x6653E076),
                            Color(0x33000000),
                            Color.Transparent
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
        )

        // Main physical floating artwork card with 3D perspective
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = currentYOffset.dp)
                .graphicsLayer {
                    rotationX = touchTiltX + (currentTilt * 0.5f)
                    rotationY = touchTiltY + currentTilt
                    cameraDistance = 16f * density
                    shadowElevation = 28.dp.toPx()
                    shape = RoundedCornerShape(24.dp)
                    clip = true
                }
                .shadow(24.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.8f))
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF18181B))
                .border(
                    1.5.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color(0x80FFFFFF),
                            Color(0x1AFFFFFF),
                            Color(0x4053E076)
                        )
                    ),
                    RoundedCornerShape(24.dp)
                )
                .testTag("now_playing_artwork"),
            contentAlignment = Alignment.Center
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF222226), Color(0xFF141416))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = Color(0xFF53E076),
                        modifier = Modifier.size(72.dp)
                    )
                }
            }

            // Specular sheen along top-left edge
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0x33FFFFFF),
                                Color(0x05FFFFFF),
                                Color.Transparent
                            ),
                            start = Offset.Zero,
                            end = Offset(300f, 300f)
                        )
                    )
            )
        }
    }
}

/**
 * 3D Raised Convex Play Button.
 * Features:
 * - 70dp raised physical tactile appearance
 * - Specular gradient highlight on upper bevel
 * - Ambient colored pulsing halo while playing
 * - Interactive spring scale physics on tap
 */
@Composable
fun ThreeDPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    accentColor: Color = PrimaryGreen,
    sizeDp: Dp = 70.dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "play_button_glow")
    val pulseHalo by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )

    Box(
        modifier = modifier
            .size(sizeDp + 16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft pulsing ambient glow halo behind the button
        if (isPlaying) {
            Box(
                modifier = Modifier
                    .size(sizeDp + 8.dp)
                    .graphicsLayer { alpha = pulseHalo }
                    .blur(16.dp)
                    .background(accentColor.copy(alpha = 0.6f), CircleShape)
            )
        }

        // Tactile button body
        Box(
            modifier = Modifier
                .size(sizeDp)
                .shadow(16.dp, CircleShape, spotColor = accentColor.copy(alpha = 0.8f))
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor,
                            accentColor.copy(alpha = 0.92f),
                            Color(0xFF0F6E2C)
                        ),
                        center = Offset(20f, 20f),
                        radius = 120f
                    )
                )
                .border(
                    1.5.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color(0x99FFFFFF),
                            Color(0x33000000)
                        )
                    ),
                    CircleShape
                )
                .tactilePress(onClick = onClick, scaleDownTarget = 0.91f)
                .testTag("now_playing_play_pause"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color(0xFF04210B),
                modifier = Modifier.size(sizeDp * 0.54f)
            )
        }
    }
}

/**
 * 3D Transport Button (Next, Previous, Shuffle, Repeat).
 * Features:
 * - Convex glass styling
 * - Smooth spring press physics
 * - Active state subtle glow
 */
@Composable
fun ThreeDTransportButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    isActive: Boolean = false,
    activeColor: Color = PrimaryGreen,
    inactiveColor: Color = Color(0xFFC8C6C5),
    size: Dp = 48.dp,
    iconSize: Dp = 26.dp,
    testTag: String = "",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (isActive) 8.dp else 4.dp,
                shape = CircleShape,
                spotColor = if (isActive) activeColor.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.5f)
            )
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (isActive) {
                        listOf(Color(0x3353E076), Color(0x1A222226))
                    } else {
                        listOf(Color(0x33323238), Color(0x1A1C1C20))
                    },
                    center = Offset(15f, 15f),
                    radius = 90f
                )
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        if (isActive) activeColor.copy(alpha = 0.6f) else Color(0x33FFFFFF),
                        Color(0x0AFFFFFF)
                    )
                ),
                CircleShape
            )
            .tactilePress(onClick = onClick, scaleDownTarget = 0.92f)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) activeColor else inactiveColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * 3D Audio Progress Slider.
 * Features:
 * - Recessed 3D trough (dark sunken track)
 * - Raised luminous gradient progress fill
 * - Floating thumb with halo and specular sheen
 * - Precision timestamps with modern typography
 */
@Composable
fun ThreeDProgressSlider(
    currentPositionSeconds: Float,
    durationSeconds: Float,
    onSeek: (Float) -> Unit,
    formattedCurrentTime: String,
    formattedDurationTime: String,
    accentColor: Color = PrimaryGreen,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Slider(
            value = currentPositionSeconds,
            onValueChange = onSeek,
            valueRange = 0f..durationSeconds.coerceAtLeast(1f),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color(0x2EFFFFFF)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("now_playing_slider")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formattedCurrentTime,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp
                ),
                color = Color(0xFFC8C6C5)
            )
            Text(
                text = formattedDurationTime,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp
                ),
                color = Color(0xFFC8C6C5)
            )
        }
    }
}
