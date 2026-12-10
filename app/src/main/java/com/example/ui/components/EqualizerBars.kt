package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PrimaryGreen

@Composable
fun EqualizerBars(
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    barColor: Color = PrimaryGreen,
    maxHeight: Dp = 16.dp,
    barWidth: Dp = 3.dp
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")

    val h1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h1"
    )

    val h2 by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h2"
    )

    val h3 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 580, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h3"
    )

    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        val factor1 = if (isPlaying) h1 else 0.3f
        val factor2 = if (isPlaying) h2 else 0.5f
        val factor3 = if (isPlaying) h3 else 0.2f

        Box(
            modifier = Modifier
                .width(barWidth)
                .height(maxHeight * factor1)
                .background(barColor, RoundedCornerShape(topStart = 1.dp, topEnd = 1.dp))
        )
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(maxHeight * factor2)
                .background(barColor, RoundedCornerShape(topStart = 1.dp, topEnd = 1.dp))
        )
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(maxHeight * factor3)
                .background(barColor, RoundedCornerShape(topStart = 1.dp, topEnd = 1.dp))
        )
    }
}
