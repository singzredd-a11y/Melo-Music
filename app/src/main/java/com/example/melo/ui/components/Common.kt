package com.example.melo.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.melo.R
import com.example.melo.data.MusicRepository
import com.example.melo.ui.theme.LocalMeloGlass
import java.util.Locale

@Composable
fun AmbientMeshBackground(
    modifier: Modifier = Modifier
) {
    val tokens = LocalMeloGlass.current
    val base = MaterialTheme.colorScheme.background

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(base)
    ) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.ambientGlowA, Color.Transparent),
                center = Offset(size.width * 0.16f, size.height * 0.12f),
                radius = size.width * 0.95f
            ),
            radius = size.width * 0.95f,
            center = Offset(size.width * 0.16f, size.height * 0.12f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.ambientGlowB, Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.45f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.88f, size.height * 0.45f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.ambientGlowA.copy(alpha = tokens.ambientGlowA.alpha * 0.45f), Color.Transparent),
                center = Offset(size.width * 0.35f, size.height * 0.92f),
                radius = size.width * 0.78f
            ),
            radius = size.width * 0.78f,
            center = Offset(size.width * 0.35f, size.height * 0.92f)
        )
    }
}

@Composable
fun ArtworkImage(
    repository: MusicRepository,
    albumArtUri: Uri?,
    songUri: Uri?,
    customCoverPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    sizePx: Int = 512,
    contentScale: ContentScale = ContentScale.Crop
) {
    var bitmap by remember(albumArtUri, songUri, customCoverPath) {
        mutableStateOf<ImageBitmap?>(null)
    }

    LaunchedEffect(albumArtUri, songUri, customCoverPath, sizePx) {
        val loaded: Bitmap? = repository.loadArtwork(
            albumArtUri = albumArtUri,
            songUri = songUri,
            customCoverPath = customCoverPath,
            sizePx = sizePx
        )
        bitmap = loaded?.asImageBitmap()
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.melo_default_cover_1797668480583),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

data class SpringMenuItem(
    val label: String,
    val icon: ImageVector,
    val tint: Color? = null,
    val onClick: () -> Unit
)

/**
 * Spring-morphed liquid-glass context menu.
 */
@Composable
fun SpringMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<SpringMenuItem>,
    modifier: Modifier = Modifier
) {
    if (!expanded) return
    Popup(
        alignment = Alignment.TopEnd,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                scaleIn(
                    initialScale = 0.82f,
                    transformOrigin = TransformOrigin(0.92f, 0.08f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
            exit = fadeOut() + scaleOut(targetScale = 0.88f)
        ) {
            GlassSurface(
                modifier = modifier
                    .padding(top = 4.dp, end = 8.dp)
                    .widthIn(min = 210.dp, max = 260.dp),
                shape = RoundedCornerShape(22.dp),
                elevation = 16.dp
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onDismissRequest()
                                    item.onClick()
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.tint ?: MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = item.tint ?: MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
