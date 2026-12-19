package com.example.melo.ui.theme

import android.annotation.SuppressLint
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.QuantizerCelebi
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.google.android.material.color.utilities.Score

data class ExtractedPalette(
    val seedArgb: Int,
    val accent: Color,
    val secondaryAccent: Color,
    val tertiaryAccent: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkTertiary: Color,
    val darkSurface: Color,
    val darkSurfaceContainer: Color,
    val darkSurfaceContainerHigh: Color,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightTertiary: Color,
    val lightSurface: Color,
    val lightSurfaceContainer: Color,
    val lightSurfaceContainerHigh: Color
)

object PaletteEngine {
    // Signature Melo coral-indigo seed before artwork is loaded
    const val DEFAULT_SEED_ARGB: Int = 0xFFFF5E7E.toInt()

    @SuppressLint("RestrictedApi")
    fun extractSeedFromBitmap(bitmap: Bitmap?): Int {
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) {
            return DEFAULT_SEED_ARGB
        }
        return runCatching {
            val scaled = if (bitmap.width > 96 || bitmap.height > 96) {
                Bitmap.createScaledBitmap(bitmap, 64, 64, true)
            } else {
                bitmap
            }
            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            if (scaled !== bitmap) scaled.recycle()

            val quantized = QuantizerCelebi.quantize(pixels, 64)
            val ranked = Score.score(quantized, 1, DEFAULT_SEED_ARGB, true)
            ranked.firstOrNull() ?: DEFAULT_SEED_ARGB
        }.getOrDefault(DEFAULT_SEED_ARGB)
    }

    @SuppressLint("RestrictedApi")
    fun buildPalette(seedArgb: Int): ExtractedPalette {
        val hct = Hct.fromInt(seedArgb)
        val darkScheme = SchemeTonalSpot(hct, true, 0.0)
        val lightScheme = SchemeTonalSpot(hct, false, 0.0)
        val mdc = MaterialDynamicColors()

        return ExtractedPalette(
            seedArgb = seedArgb,
            accent = Color(Hct.from(hct.hue, hct.chroma.coerceAtLeast(48.0), 68.0).toInt()),
            secondaryAccent = Color(Hct.from((hct.hue + 38.0) % 360.0, 42.0, 66.0).toInt()),
            tertiaryAccent = Color(Hct.from((hct.hue + 210.0) % 360.0, 38.0, 60.0).toInt()),
            darkPrimary = Color(mdc.primary().getArgb(darkScheme)),
            darkOnPrimary = Color(mdc.onPrimary().getArgb(darkScheme)),
            darkPrimaryContainer = Color(mdc.primaryContainer().getArgb(darkScheme)),
            darkOnPrimaryContainer = Color(mdc.onPrimaryContainer().getArgb(darkScheme)),
            darkSecondary = Color(mdc.secondary().getArgb(darkScheme)),
            darkTertiary = Color(mdc.tertiary().getArgb(darkScheme)),
            darkSurface = Color(mdc.surface().getArgb(darkScheme)),
            darkSurfaceContainer = Color(mdc.surfaceContainer().getArgb(darkScheme)),
            darkSurfaceContainerHigh = Color(mdc.surfaceContainerHigh().getArgb(darkScheme)),
            lightPrimary = Color(mdc.primary().getArgb(lightScheme)),
            lightOnPrimary = Color(mdc.onPrimary().getArgb(lightScheme)),
            lightPrimaryContainer = Color(mdc.primaryContainer().getArgb(lightScheme)),
            lightOnPrimaryContainer = Color(mdc.onPrimaryContainer().getArgb(lightScheme)),
            lightSecondary = Color(mdc.secondary().getArgb(lightScheme)),
            lightTertiary = Color(mdc.tertiary().getArgb(lightScheme)),
            lightSurface = Color(mdc.surface().getArgb(lightScheme)),
            lightSurfaceContainer = Color(mdc.surfaceContainer().getArgb(lightScheme)),
            lightSurfaceContainerHigh = Color(mdc.surfaceContainerHigh().getArgb(lightScheme))
        )
    }

    fun fallbackPalette(): ExtractedPalette = buildPalette(DEFAULT_SEED_ARGB)
}

fun Color.mixWith(other: Color, ratio: Float): Color {
    val t = ratio.coerceIn(0f, 1f)
    return Color(
        red = red * (1f - t) + other.red * t,
        green = green * (1f - t) + other.green * t,
        blue = blue * (1f - t) + other.blue * t,
        alpha = alpha * (1f - t) + other.alpha * t
    )
}

fun seedColor(argb: Int): Color = Color(argb)
fun Color.argbInt(): Int = toArgb()
