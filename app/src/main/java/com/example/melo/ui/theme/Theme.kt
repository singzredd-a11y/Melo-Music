package com.example.melo.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.melo.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

val MeloTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

val MeloShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Immutable
data class MeloGlassTokens(
    val isDark: Boolean,
    val glassFill: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val pillIndicator: Color,
    val ambientGlowA: Color,
    val ambientGlowB: Color,
    val subtleText: Color
)

val LocalMeloGlass = staticCompositionLocalOf {
    MeloGlassTokens(
        isDark = true,
        glassFill = Color(0xCC181822),
        glassBorder = Color(0x38FFFFFF),
        glassHighlight = Color(0x26FFFFFF),
        pillIndicator = Color(0x33FFFFFF),
        ambientGlowA = Color(0x55FF5E7E),
        ambientGlowB = Color(0x446E5EFF),
        subtleText = Color(0xB3FFFFFF)
    )
}

@Composable
fun MeloTheme(
    darkTheme: Boolean,
    palette: ExtractedPalette,
    content: @Composable () -> Unit
) {
    val animSpec = spring<Color>(stiffness = Spring.StiffnessVeryLow, dampingRatio = 0.9f)

    val primary = animateColorAsState(
        if (darkTheme) palette.darkPrimary else palette.lightPrimary,
        animSpec, label = "primary"
    ).value
    val onPrimary = animateColorAsState(
        if (darkTheme) palette.darkOnPrimary else palette.lightOnPrimary,
        animSpec, label = "onPrimary"
    ).value
    val primaryContainer = animateColorAsState(
        if (darkTheme) palette.darkPrimaryContainer else palette.lightPrimaryContainer,
        animSpec, label = "primaryContainer"
    ).value
    val onPrimaryContainer = animateColorAsState(
        if (darkTheme) palette.darkOnPrimaryContainer else palette.lightOnPrimaryContainer,
        animSpec, label = "onPrimaryContainer"
    ).value
    val secondary = animateColorAsState(
        if (darkTheme) palette.darkSecondary else palette.lightSecondary,
        animSpec, label = "secondary"
    ).value
    val tertiary = animateColorAsState(
        if (darkTheme) palette.darkTertiary else palette.lightTertiary,
        animSpec, label = "tertiary"
    ).value
    val background = animateColorAsState(
        if (darkTheme) Color(0xFF0A0B12).mixWith(palette.darkSurface, 0.25f)
        else Color(0xFFF6F6FA).mixWith(palette.lightSurface, 0.35f),
        animSpec, label = "background"
    ).value
    val surfaceContainer = animateColorAsState(
        if (darkTheme) Color(0xFF14151F).mixWith(palette.darkSurfaceContainer, 0.35f)
        else Color(0xFFFFFFFF).mixWith(palette.lightSurfaceContainer, 0.25f),
        animSpec, label = "surfaceContainer"
    ).value
    val surfaceContainerHigh = animateColorAsState(
        if (darkTheme) Color(0xFF1E1F2B).mixWith(palette.darkSurfaceContainerHigh, 0.35f)
        else Color(0xFFF0F0F7).mixWith(palette.lightSurfaceContainerHigh, 0.35f),
        animSpec, label = "surfaceContainerHigh"
    ).value
    val glowA = animateColorAsState(
        palette.accent.copy(alpha = if (darkTheme) 0.40f else 0.24f),
        animSpec, label = "glowA"
    ).value
    val glowB = animateColorAsState(
        palette.tertiaryAccent.copy(alpha = if (darkTheme) 0.32f else 0.18f),
        animSpec, label = "glowB"
    ).value

    val colorScheme: ColorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            tertiary = tertiary,
            background = background,
            onBackground = Color(0xFFF4F4F8),
            surface = background,
            onSurface = Color(0xFFF4F4F8),
            surfaceVariant = surfaceContainerHigh,
            onSurfaceVariant = Color(0xB8F0F0F8),
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            outline = Color(0x33FFFFFF),
            outlineVariant = Color(0x1FFFFFFF)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            tertiary = tertiary,
            background = background,
            onBackground = Color(0xFF12131A),
            surface = background,
            onSurface = Color(0xFF12131A),
            surfaceVariant = surfaceContainerHigh,
            onSurfaceVariant = Color(0xFF4B4D5C),
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            outline = Color(0x28000000),
            outlineVariant = Color(0x14000000)
        )
    }

    val glassTokens = MeloGlassTokens(
        isDark = darkTheme,
        glassFill = if (darkTheme) Color(0xB3191A25) else Color(0xC8FFFFFF),
        glassBorder = if (darkTheme) Color(0x3BFFFFFF) else Color(0x88FFFFFF),
        glassHighlight = if (darkTheme) Color(0x22FFFFFF) else Color(0x66FFFFFF),
        pillIndicator = if (darkTheme) primary.copy(alpha = 0.24f) else primary.copy(alpha = 0.16f),
        ambientGlowA = glowA,
        ambientGlowB = glowB,
        subtleText = if (darkTheme) Color(0xA6F4F4F8) else Color(0x9912131A)
    )

    CompositionLocalProvider(LocalMeloGlass provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MeloTypography,
            shapes = MeloShapes,
            content = content
        )
    }
}
