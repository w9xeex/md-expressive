package ru.bars33.diary.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ru.bars33.diary.ui.AppearanceSettings
import ru.bars33.diary.ui.MainTab
import kotlin.math.abs

/** Состояние верхнего вытягиваемого меню: 0 — свёрнуто, 1 — раскрыто на всю высоту. */
@Stable
class TopMenuState {
    val openness = Animatable(0f)
    var panelHeightPx by mutableFloatStateOf(900f)
    var dragReferencePx by mutableFloatStateOf(1600f)

    val isVisible: Boolean get() = openness.value > 0.001f

    suspend fun open() {
        openness.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 420f))
    }

    suspend fun close() {
        openness.animateTo(0f, spring(dampingRatio = 0.95f, stiffness = 480f))
    }

    suspend fun toggle() {
        if (openness.value > 0.5f) close() else open()
    }

    suspend fun settle(velocityY: Float) {
        val target = if (velocityY > 550f || (velocityY > -600f && openness.value > 0.42f)) 1f else 0f
        openness.animateTo(target, spring(dampingRatio = 0.9f, stiffness = 430f))
    }
}

@Composable
fun rememberTopMenuState(): TopMenuState = remember { TopMenuState() }

/**
 * Маленькая «ручка» у верхнего края экрана. Потяните вниз — раскроется меню,
 * короткое нажатие тоже открывает/закрывает его.
 */
@Composable
fun TopMenuPullHandle(
    state: TopMenuState,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    Box(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 4.dp)
            .width(64.dp)
            .height(22.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f))
            .liquidGlassEdge(CircleShape, LocalBlurredBackdropEnabled.current)
            .pointerInput(state, density) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val start = state.openness.value
                    var dragged = false
                    var lastDy = 0f
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (dragged) {
                                scope.launch {
                                    val targetRef = (state.panelHeightPx * 0.85f).coerceAtLeast(300f)
                                    val delta = lastDy / targetRef
                                    state.openness.snapTo((start + delta).coerceIn(0f, 1f))
                                    state.settle(lastDy / targetRef * 1400f)
                                }
                            } else {
                                scope.launch { state.toggle() }
                            }
                            break
                        }
                        lastDy = change.position.y - down.position.y
                        if (!dragged && abs(lastDy) > viewConfiguration.touchSlop) dragged = true
                        if (dragged) {
                            val targetRef = (state.panelHeightPx * 0.85f).coerceAtLeast(300f)
                            val next = (start + lastDy / targetRef).coerceIn(0f, 1f)
                            scope.launch { state.openness.snapTo(next) }
                            change.consume()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Открыть верхнее меню",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

/** Выезжающая сверху панель: быстрые вкладки, обновление, приватность и оформление. */
@Composable
fun TopPullQuickMenu(
    state: TopMenuState,
    currentTab: MainTab,
    appearance: AppearanceSettings,
    userName: String,
    className: String,
    formatAverage: String?,
    onSelectTab: (MainTab) -> Unit,
    onRefresh: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onOpenAppearance: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isVisible) return
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val open = state.openness.value.coerceIn(0f, 1f)
    val panelShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    val glass = LocalBlurredBackdropEnabled.current

    Box(modifier = modifier.fillMaxSize()) {
        // Затемнение под меню: тап закрывает.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = open }
                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { scope.launch { state.close() } }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    translationY = -(1f - open) * state.panelHeightPx
                }
                .onSizeChanged { size ->
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    state.panelHeightPx = h
                    state.dragReferencePx = with(density) { 420.dp.toPx() }
                }
                .clip(panelShape)
                .background(
                    colors.surfaceContainerHigh.copy(
                        alpha = if (glass) 0.80f else 1f
                    )
                )
                .liquidGlassEdge(panelShape, glass)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Шапка панели: ручка (свайп вверх закрывает) и заголовок.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(state) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                total += dragAmount
                                val next = (state.openness.value - dragAmount / state.dragReferencePx).coerceIn(0f, 1f)
                                scope.launch { state.openness.snapTo(next) }
                            },
                            onDragEnd = { scope.launch { state.settle(-total / state.dragReferencePx * 1400f) } },
                            onDragCancel = { scope.launch { state.settle(0f) } }
                        )
                    }
                    .padding(bottom = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.onSurfaceVariant.copy(alpha = 0.35f))
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = userName.take(1).uppercase().ifBlank { "У" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (appearance.privacyEnabled && appearance.privacyHideName) "••••••" else userName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildList {
                        if (className.isNotBlank()) {
                            add(if (appearance.privacyEnabled && appearance.privacyHideSchool) "•••" else className)
                        }
                        if (!formatAverage.isNullOrBlank()) {
                            add("ср. балл ${if (appearance.privacyEnabled && appearance.privacyHideMarks) "•.••" else formatAverage}")
                        }
                    }.joinToString(" · ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = { scope.launch { state.close() } },
                    shape = CircleShape,
                    color = colors.surfaceContainerHighest,
                    contentColor = colors.onSurface
                ) {
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть меню", modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Плитки вкладок: по две в ряд.
            MainTab.entries.chunked(2).forEach { rowTabs ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowTabs.forEach { tab ->
                        QuickMenuTile(
                            label = tab.label,
                            icon = quickTabIcon(tab, tab == currentTab),
                            selected = tab == currentTab,
                            onClick = {
                                onSelectTab(tab)
                                scope.launch { state.close() }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowTabs.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // Быстрые действия.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickMenuTile(
                    label = "Обновить",
                    icon = Icons.Rounded.Refresh,
                    selected = false,
                    onClick = {
                        onRefresh()
                        scope.launch { state.close() }
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickMenuTile(
                    label = if (appearance.privacyEnabled) "Приватность вкл" else "Приватность выкл",
                    icon = if (appearance.privacyEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    selected = appearance.privacyEnabled,
                    onClick = onTogglePrivacy,
                    modifier = Modifier.weight(1f)
                )
            }
            QuickMenuTile(
                label = "Оформление и обои",
                icon = Icons.Rounded.Palette,
                selected = false,
                onClick = {
                    onOpenAppearance()
                    scope.launch { state.close() }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun QuickMenuTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val container = if (selected) colors.primaryContainer else colors.surfaceContainerLowest.copy(alpha = 0.72f)
    val content = if (selected) colors.onPrimaryContainer else colors.onSurface
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = container
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) colors.primary else colors.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.onPrimary else colors.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun quickTabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.DIARY -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
    MainTab.PROGRESS -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
    MainTab.HOMEWORK -> if (selected) Icons.Rounded.Assignment else Icons.Outlined.Assignment
    MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}
