package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FocusMint
import com.example.ui.theme.FocusMintBright
import com.example.ui.theme.FocusOnMint
import com.example.ui.theme.LocalFocusGlassColors
import com.example.ui.theme.YouTubeRed

@Composable
fun YouTubeInterceptArtwork(
    showLock: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalFocusGlassColors.current
    Box(
        modifier = modifier.size(168.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft teal halo + 3 small cyan burst lines top-right
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width * 0.48f, size.height * 0.52f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FocusMint.copy(alpha = if (glass.isDark) 0.25f else 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.52f
                ),
                radius = size.minDimension * 0.52f,
                center = center
            )

            // 3 burst rays at top-right
            val rayColor = FocusMintBright.copy(alpha = 0.85f)
            val stroke = 2.5.dp.toPx()
            drawLine(
                color = rayColor,
                start = Offset(size.width * 0.78f, size.height * 0.20f),
                end = Offset(size.width * 0.84f, size.height * 0.11f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = rayColor,
                start = Offset(size.width * 0.84f, size.height * 0.27f),
                end = Offset(size.width * 0.93f, size.height * 0.23f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = rayColor,
                start = Offset(size.width * 0.85f, size.height * 0.36f),
                end = Offset(size.width * 0.94f, size.height * 0.38f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        // Tilted dark glass card containing YouTube emblem
        Box(
            modifier = Modifier
                .size(width = 112.dp, height = 84.dp)
                .rotate(-8f)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            if (glass.isDark) Color(0xFF102A27) else Color(0xFFE7F5F2),
                            if (glass.isDark) Color(0xFF091716) else Color(0xFFD5ECE7)
                        )
                    )
                )
                .border(1.5.dp, glass.mintTintBorder, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(YouTubeRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Mint Padlock overlapping bottom-right on Block Screen
        if (showLock) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-18).dp, y = (-18).dp)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(FocusMintBright, FocusMint))
                    )
                    .border(2.dp, if (glass.isDark) Color(0xFF06100F) else Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = FocusOnMint,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
