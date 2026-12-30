package ru.bars33.diary.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import ru.bars33.diary.ui.DockAction
import ru.bars33.diary.ui.DockStyle
import ru.bars33.diary.ui.LocalAppearance
import ru.bars33.diary.ui.MainTab
import ru.bars33.diary.ui.nearestTabIndex
import kotlin.math.abs
import kotlin.math.roundToInt

private const val BAR_HEIGHT_DP = 72f
private const val INDICATOR_HEIGHT_DP = 56f

/**
 * Плавающая нижняя панель навигации. Поддерживает два стиля из настроек:
 *  - «Сегменты»: перетаскиваемый индикатор-капсула (как раньше);
 *  - «Капсула»: компактная панель вкладок и отдельная круглая кнопка действия
 *    (настройки, обновить, верхнее меню).
 */
@Composable
fun FloatingNavBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    tabs: List<MainTab> = MainTab.entries,
    onAction: (() -> Unit)? = null
) {
    val appearance = LocalAppearance.current
    val visibleTabs = tabs.ifEmpty { MainTab.entries }
    when (appearance.dockStyle) {
        DockStyle.SEGMENTS -> SegmentsDock(
            selected = selected,
            onSelect = onSelect,
            tabs = visibleTabs,
            modifier = modifier
        )
        DockStyle.CAPSULE -> CapsuleDock(
            selected = selected,
            onSelect = onSelect,
            tabs = visibleTabs,
            onAction = onAction,
            modifier = modifier
        )
    }
}

@Composable
private fun SegmentsDock(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    tabs: List<MainTab>,
    modifier: Modifier = Modifier
) {
    val appearance = LocalAppearance.current
    val effectiveSelected = selected.takeIf { it in tabs } ?: tabs.first()
    val selectedTabIndex = tabs.indexOf(effectiveSelected).coerceAtLeast(0)
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val durationMs = appearance.animationSpeed.durationMs
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(BAR_HEIGHT_DP.dp)
    val panelColor = colors.surfaceContainerHigh.copy(alpha = appearance.dockOpacity)
    val indicatorColor = colors.secondaryContainer.copy(alpha = appearance.dockOpacity)
    val selectedContent = colors.onSecondaryContainer
    val unselectedContent = colors.onSurfaceVariant
    val glass = appearance.liquidGlass

    var dragging by remember { mutableStateOf(false) }
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var pendingIndex by remember { mutableStateOf<Int?>(null) }
    val displayIndex = dragIndex ?: pendingIndex ?: selectedTabIndex
    val indicatorScale by animateFloatAsState(
        targetValue = if (dragging) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "floatingIndicatorScale"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT_DP.dp)
            .clip(shape)
            .background(panelColor)
            .liquidGlassEdge(shape, glass)
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val itemWidth = widthPx / tabs.size
        val indicatorWidth = (itemWidth - with(density) { 8.dp.toPx() }).coerceAtLeast(1f)

        var indicatorCenter by remember(widthPx, tabs.size) {
            mutableFloatStateOf(itemWidth * (selectedTabIndex + 0.5f))
        }

        LaunchedEffect(displayIndex, dragging, widthPx, durationMs, tabs.size) {
            if (!dragging) {
                val target = itemWidth * (displayIndex + 0.5f)
                if (durationMs <= 0) {
                    indicatorCenter = target
                } else {
                    animate(
                        initialValue = indicatorCenter,
                        targetValue = target,
                        animationSpec = tween(
                            durationMillis = durationMs,
                            easing = FastOutSlowInEasing
                        )
                    ) { value, _ -> indicatorCenter = value }
                }
            }
        }

        LaunchedEffect(selectedTabIndex, pendingIndex) {
            if (pendingIndex != null && selectedTabIndex == pendingIndex) pendingIndex = null
        }

        val minCenter = indicatorWidth / 2f + with(density) { 4.dp.toPx() }
        val maxCenter = widthPx - indicatorWidth / 2f - with(density) { 4.dp.toPx() }

        fun finishDrag() {
            val index = nearestTabIndex(indicatorCenter, itemWidth, tabs.size)
            dragging = false
            dragIndex = null
            pendingIndex = index
            onSelect(tabs[index])
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(widthPx, itemWidth, indicatorWidth, tabs) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val touchSlop = viewConfiguration.touchSlop
                        var dragStarted = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                if (dragStarted) {
                                    finishDrag()
                                } else {
                                    val index = ((down.position.x / itemWidth).toInt())
                                        .coerceIn(0, tabs.lastIndex)
                                    onSelect(tabs[index])
                                }
                                break
                            }

                            val totalDx = change.position.x - down.position.x
                            if (!dragStarted && abs(totalDx) > touchSlop) {
                                dragStarted = true
                                dragging = true
                                pendingIndex = null
                                indicatorCenter = change.position.x.coerceIn(minCenter, maxCenter)
                                dragIndex = ((change.position.x / itemWidth).toInt())
                                    .coerceIn(0, tabs.lastIndex)
                                if (appearance.haptics) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            if (dragStarted) {
                                val deltaX = change.position.x - change.previousPosition.x
                                if (deltaX != 0f) {
                                    val nextCenter = (indicatorCenter + deltaX)
                                        .coerceIn(minCenter, maxCenter)
                                    indicatorCenter = nextCenter
                                    val index = ((nextCenter / itemWidth).toInt())
                                        .coerceIn(0, tabs.lastIndex)
                                    if (index != dragIndex) {
                                        dragIndex = index
                                        if (appearance.haptics) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                                change.consume()
                            }
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((indicatorCenter - indicatorWidth / 2f).roundToInt(), 0) }
                    .width(with(density) { indicatorWidth.toDp() })
                    .height(INDICATOR_HEIGHT_DP.dp)
                    .graphicsLayer {
                        scaleX = indicatorScale
                        scaleY = indicatorScale
                    }
                    .clip(CircleShape)
                    .background(indicatorColor)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val active = index == displayIndex
                    val animMs = (durationMs / 2).coerceAtLeast(1)
                    val contentColor by animateColorAsState(
                        targetValue = if (active) selectedContent else unselectedContent,
                        animationSpec = tween(durationMillis = animMs),
                        label = "floatingTabContentColor"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (active) 1.08f else 0.92f,
                        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
                        label = "floatingTabIconScale"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = floatingTabIcon(tab, active),
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CapsuleDock(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    tabs: List<MainTab>,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val appearance = LocalAppearance.current
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(64.dp)
    val glass = appearance.liquidGlass
    val showAction = appearance.dockAction != DockAction.NONE
    val actionIcon: ImageVector = when (appearance.dockAction) {
        DockAction.REFRESH -> Icons.Rounded.Refresh
        DockAction.MENU -> Icons.Rounded.KeyboardArrowDown
        else -> Icons.Rounded.Settings
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .clip(pillShape)
                .background(colors.surfaceContainerHigh.copy(alpha = appearance.dockOpacity))
                .liquidGlassEdge(pillShape, glass)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tabs.forEach { tab ->
                val active = tab == selected
                val animMs = (appearance.animationSpeed.durationMs / 2).coerceAtLeast(1)
                val contentColor by animateColorAsState(
                    targetValue = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    animationSpec = tween(animMs),
                    label = "capsuleTabColor"
                )
                val bg by animateColorAsState(
                    targetValue = if (active) colors.primaryContainer else colors.primaryContainer.copy(alpha = 0f),
                    animationSpec = tween(animMs),
                    label = "capsuleTabBg"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (active) 1.1f else 1f,
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 600f),
                    label = "capsuleTabScale"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!active && appearance.haptics) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelect(tab)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = floatingTabIcon(tab, active),
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showAction) {
            Surface(
                onClick = { onAction?.invoke() },
                modifier = Modifier
                    .size(64.dp)
                    .liquidGlassEdge(CircleShape, glass),
                shape = CircleShape,
                color = colors.primaryContainer.copy(alpha = appearance.dockOpacity),
                contentColor = colors.onPrimaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = when (appearance.dockAction) {
                            DockAction.REFRESH -> "Обновить"
                            DockAction.MENU -> "Открыть меню"
                            else -> "Настройки"
                        },
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

private fun floatingTabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.DIARY -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
    MainTab.PROGRESS -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
    MainTab.HOMEWORK -> if (selected) Icons.Rounded.Assignment else Icons.Outlined.Assignment
    MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}
