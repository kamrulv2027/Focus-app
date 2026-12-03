package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFocusGlassColors

@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalFocusGlassColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(glass.bgTop, glass.bgBottom)
                )
            )
    ) {
        // Soft atmospheric radial glow behind cards for Liquid Glass depth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            glass.ambientGlow.copy(alpha = if (glass.isDark) 0.42f else 0.50f),
                            Color.Transparent
                        ),
                        center = Offset(x = 520f, y = 420f),
                        radius = 900f
                    )
                )
        )
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    tintColor: Color? = null,
    borderColor: Color? = null,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalFocusGlassColors.current
    val fill = tintColor ?: if (elevated) glass.glassFillElevated else glass.glassFill
    val borderBrush = if (borderColor != null) {
        Brush.verticalGradient(listOf(borderColor, borderColor.copy(alpha = 0.65f)))
    } else {
        Brush.verticalGradient(
            listOf(glass.glassHighlightTop, glass.glassBorder)
        )
    }

    val baseModifier = modifier
        .clip(shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else {
                Modifier
            }
        )
        .border(BorderStroke(1.dp, borderBrush), shape)

    Box(modifier = baseModifier) {
        // Frosted blur layer on Android 12+ (API 31+); clean translucent fill fallback on older devices
        val blurLayerModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier
                .matchParentSize()
                .background(fill, shape)
                .blur(radius = 20.dp)
        } else {
            Modifier
                .matchParentSize()
                .background(
                    fill.copy(alpha = (fill.alpha + 0.08f).coerceAtMost(0.95f)),
                    shape
                )
        }
        Box(modifier = blurLayerModifier)
        content()
    }
}
