package com.example.melo.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.melo.R
import com.example.melo.data.AppTab
import com.example.melo.ui.theme.LocalMeloGlass
import kotlin.math.roundToInt

private data class NavTabSpec(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabSpec(AppTab.HOME, R.string.tab_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavTabSpec(AppTab.LIBRARY, R.string.tab_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    NavTabSpec(AppTab.EQ, R.string.tab_eq, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    NavTabSpec(AppTab.SETTINGS, R.string.tab_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
)

/**
 * Floating liquid-glass bottom dock featuring an elastic sliding NavPill lens
 * with drag-across-tabs support and a separate morphing search orb.
 */
@Composable
fun FloatingDock(
    activeTab: AppTab,
    searchExpanded: Boolean,
    searchQuery: String,
    onTabSelected: (AppTab) -> Unit,
    onSearchToggle: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    AnimatedContent(
        targetState = searchExpanded,
        transitionSpec = {
            fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith
                fadeOut(spring(stiffness = Spring.StiffnessMedium))
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        label = "dock_search_morph"
    ) { expanded ->
        if (expanded) {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("search_bar_expanded"),
                shape = CircleShape,
                elevation = 14.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 18.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = LocalMeloGlass.current.subtleText
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("search_input")
                        )
                    }
                    IconButton(
                        onClick = { onSearchToggle(false) },
                        modifier = Modifier.testTag("search_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close_label),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavPill(
                    activeTab = activeTab,
                    onTabSelected = onTabSelected,
                    modifier = Modifier.weight(1f)
                )
                GlassSurface(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .clickable { onSearchToggle(true) }
                        .testTag("search_orb_button"),
                    shape = CircleShape,
                    elevation = 14.dp
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.search_label),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavPill(
    activeTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMeloGlass.current
    val density = LocalDensity.current
    var pillWidthPx by remember { mutableIntStateOf(0) }
    val selectedIndex = NAV_TABS.indexOfFirst { it.tab == activeTab }.coerceAtLeast(0)
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableFloatStateOf(0f) }

    val horizontalPaddingDp = 6.dp
    val horizontalPaddingPx = with(density) { horizontalPaddingDp.toPx() }
    val tabWidthPx = if (pillWidthPx > 0) {
        (pillWidthPx - horizontalPaddingPx * 2f) / NAV_TABS.size
    } else 0f

    val targetOffsetPx = if (isDragging > 0f) {
        dragOffsetPx.coerceIn(0f, (tabWidthPx * (NAV_TABS.size - 1)).coerceAtLeast(0f))
    } else {
        selectedIndex * tabWidthPx
    }

    val animatedOffsetPx by animateFloatAsState(
        targetValue = targetOffsetPx,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "nav_lens_offset"
    )

    GlassSurface(
        modifier = modifier
            .height(62.dp)
            .testTag("nav_pill"),
        shape = CircleShape,
        elevation = 14.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPaddingDp, vertical = 5.dp)
                .onSizeChanged { pillWidthPx = it.width }
                .pointerInput(tabWidthPx) {
                    if (tabWidthPx <= 0f) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            isDragging = 1f
                            dragOffsetPx = (start.x - tabWidthPx / 2f)
                                .coerceIn(0f, tabWidthPx * (NAV_TABS.size - 1))
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragOffsetPx = (change.position.x - tabWidthPx / 2f)
                                .coerceIn(0f, tabWidthPx * (NAV_TABS.size - 1))
                            val hoveredIndex = ((change.position.x) / tabWidthPx)
                                .toInt()
                                .coerceIn(0, NAV_TABS.lastIndex)
                            onTabSelected(NAV_TABS[hoveredIndex].tab)
                        },
                        onDragEnd = { isDragging = 0f },
                        onDragCancel = { isDragging = 0f }
                    )
                }
        ) {
            if (tabWidthPx > 0f) {
                val lensWidthDp = with(density) { tabWidthPx.toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) }
                        .width(lensWidthDp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(tokens.pillIndicator)
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NAV_TABS.forEach { spec ->
                    TabItem(
                        spec = spec,
                        selected = spec.tab == activeTab,
                        onClick = { onTabSelected(spec.tab) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TabItem(
    spec: NavTabSpec,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tab_pop_scale"
    )
    val iconTint = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    val labelPadding by animateDpAsState(if (selected) 1.dp else 0.dp, label = "tab_pad")

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .scale(scale)
            .testTag("nav_tab_${spec.tab.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
            contentDescription = stringResource(spec.labelRes),
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp + labelPadding))
        Text(
            text = stringResource(spec.labelRes),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = iconTint,
            maxLines = 1
        )
    }
}
