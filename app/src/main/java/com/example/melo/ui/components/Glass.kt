package com.example.melo.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.melo.ui.theme.LocalMeloGlass

/**
 * Liquid-glass floating surface inspired by translucent layered glass.
 * On Android 12+ (API 31+) uses lighter opacity with specular rim highlight;
 * on older devices gracefully falls back to a higher-opacity tinted fill.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    elevation: Dp = 10.dp,
    tintOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalMeloGlass.current
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val baseFill = tintOverride ?: tokens.glassFill.let {
        if (supportsBlur) it else it.copy(alpha = (it.alpha + 0.16f).coerceAtMost(0.94f))
    }

    val specularBrush = Brush.linearGradient(
        colors = listOf(
            tokens.glassHighlight,
            Color.Transparent,
            tokens.glassHighlight.copy(alpha = tokens.glassHighlight.alpha * 0.4f)
        ),
        start = Offset(0f, 0f),
        end = Offset(400f, 300f)
    )

    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            tokens.glassBorder,
            tokens.glassBorder.copy(alpha = tokens.glassBorder.alpha * 0.35f)
        )
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (tokens.isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.18f),
                spotColor = if (tokens.isDark) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.14f)
            )
            .clip(shape)
            .background(baseFill)
            .drawBehind {
                drawRect(brush = specularBrush)
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}
