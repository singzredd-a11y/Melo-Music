package com.example.melo.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.melo.R
import com.example.melo.data.BuiltInEqPresets
import com.example.melo.data.EqPreset
import com.example.melo.data.EqState
import com.example.melo.playback.AudioFx
import com.example.melo.ui.components.GlassSurface
import com.example.melo.ui.theme.LocalMeloGlass

@Composable
fun EqScreen(
    eqState: EqState,
    bottomPadding: PaddingValues,
    onToggleEnabled: (Boolean) -> Unit,
    onPresetSelected: (EqPreset) -> Unit,
    onBandChanged: (Int, Float) -> Unit,
    onBassBoostChanged: (Int) -> Unit,
    onLoudnessChanged: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMeloGlass.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.eq_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (eqState.hardwareAttached) {
                            "${eqState.deviceBands.size} device bands active · ${eqState.activePreset}"
                        } else {
                            "10-point curve · ${eqState.activePreset}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.subtleText
                    )
                }
                Switch(
                    checked = eqState.enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("eq_enable_switch")
                )
            }
        }

        // Smooth frequency response curve card
        item {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
                shape = RoundedCornerShape(26.dp),
                elevation = 8.dp
            ) {
                EqCurveCanvas(
                    bands = eqState.tenBandDb,
                    enabled = eqState.enabled,
                    accent = MaterialTheme.colorScheme.primary,
                    gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                )
            }
        }

        // Presets strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.eq_presets),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("eq_reset_button")
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BuiltInEqPresets.forEach { preset ->
                    val selected = eqState.activePreset == preset.name
                    FilterChip(
                        selected = selected,
                        onClick = { onPresetSelected(preset) },
                        label = {
                            Text(
                                text = preset.name,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("eq_preset_${preset.name.lowercase().replace(' ', '_')}")
                    )
                }
            }
        }

        // Bass Boost & Loudness Enhancer
        item {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.eq_bass_boost),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(eqState.bassBoostStrength / 10)}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = eqState.bassBoostStrength.toFloat(),
                            onValueChange = { onBassBoostChanged(it.toInt()) },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("eq_bass_slider")
                        )
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.eq_loudness),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "+%.1f dB".format(eqState.loudnessGainMb / 100f),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = eqState.loudnessGainMb.toFloat(),
                            onValueChange = { onLoudnessChanged(it.toInt()) },
                            valueRange = 0f..1500f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("eq_loudness_slider")
                        )
                    }
                }
            }
        }

        // 10-band fine tuning sliders
        item {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "10-Band Precision",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    eqState.tenBandDb.forEachIndexed { index, db ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${AudioFx.TEN_BAND_LABELS[index]} Hz",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.subtleText,
                                modifier = Modifier.width(54.dp)
                            )
                            Slider(
                                value = db,
                                onValueChange = { onBandChanged(index, it) },
                                valueRange = -12f..12f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("eq_band_$index")
                            )
                            Text(
                                text = if (db >= 0f) "+%.1f".format(db) else "%.1f".format(db),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(44.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!eqState.hardwareAttached) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .padding(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.eq_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun EqCurveCanvas(
    bands: List<Float>,
    enabled: Boolean,
    accent: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    val lineColor = if (enabled) accent else accent.copy(alpha = 0.42f)

    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val topPad = 12f
        val bottomPad = 12f
        val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        // Zero dB & guide lines
        listOf(0.2f, 0.5f, 0.8f).forEach { frac ->
            val y = topPad + usableHeight * frac
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = if (frac == 0.5f) 2f else 1f
            )
        }

        if (bands.size < 2) return@Canvas
        val stepX = size.width / (bands.size - 1)
        val points = bands.mapIndexed { idx, db ->
            val normalized = (1f - ((db + 12f) / 24f)).coerceIn(0f, 1f)
            Offset(idx * stepX, topPad + normalized * usableHeight)
        }

        val curvePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(curvePath)
            lineTo(points.last().x, midY.coerceAtLeast(size.height))
            lineTo(points.first().x, midY.coerceAtLeast(size.height))
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.36f), Color.Transparent)
            )
        )
        drawPath(
            path = curvePath,
            color = lineColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        points.forEach { pt ->
            drawCircle(color = lineColor, radius = 6.5f, center = pt)
            drawCircle(color = Color.White, radius = 2.8f, center = pt)
        }
    }
}
