package ru.bars33.diary.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import ru.bars33.diary.ui.LocalAppearance
import ru.bars33.diary.ui.MainTab
import ru.bars33.diary.ui.nearestTabIndex
import kotlin.math.abs
import kotlin.math.roundToInt

private const val BAR_HEIGHT_DP = 72f
private const val INDICATOR_HEIGHT_DP = 56f

/**
 * Плавающая капсульная панель навигации.
 *
 * Индикатор-капсула можно перетаскивать по панели: он следует за пальцем, слегка
 * увеличивается, не выходит за края панели; подсвеченная вкладка меняется сразу,
 * с лёгкой вибрацией. При отпускании индикатор плавно встаёт под ближайшую
 * вкладку и открывает её экран. При обычном нажатии индикатор плавно переезжает
 * от прежней вкладки к выбранной, а цвет и размер иконок анимируются.
 */
@Composable
fun FloatingNavBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = MainTab.entries
    val selectedTabIndex = tabs.indexOf(selected).coerceAtLeast(0)
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    // Цвета берутся из темы: панель подстраивается под динамическую палитру Material You
    // и под выбранную светлую/тёмную тему.
    val durationMs = LocalAppearance.current.animationSpeed.durationMs
    val colors = MaterialTheme.colorScheme
    val panelColor = colors.surfaceContainerHigh
    val indicatorColor = colors.secondaryContainer
    val selectedContent = colors.onSecondaryContainer
    val unselectedContent = colors.onSurfaceVariant

    var dragging by remember { mutableStateOf(false) }
    // Вкладка под пальцем во время перетаскивания.
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    // Вкладка, к которой индикатор едет после отпускания, пока состояние вкладки не догонит его.
    var pendingIndex by remember { mutableStateOf<Int?>(null) }
    // Индекс, под которым показывается подсветка: под пальцем при перетаскивании,
    // затем целевая вкладка, затем выбранная вкладка из состояния.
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
            .clip(RoundedCornerShape(BAR_HEIGHT_DP.dp))
            .background(panelColor)
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val itemWidth = widthPx / tabs.size
        val indicatorWidth = (itemWidth - with(density) { 8.dp.toPx() }).coerceAtLeast(1f)

        // Позиция индикатора в пикселях. Обновляется синхронно при перетаскивании
        // (без корутин на каждое движение пальца) и анимируется пружиной при отпускании.
        var indicatorCenter by remember(widthPx) {
            mutableFloatStateOf(itemWidth * (selectedTabIndex + 0.5f))
        }

        LaunchedEffect(displayIndex, dragging, widthPx, durationMs) {
            if (!dragging) {
                val target = itemWidth * (displayIndex + 0.5f)
                if (durationMs <= 0) {
                    // Скорость анимаций = 0 → индикатор переезжает мгновенно.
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

        // Сбрасываем ожидающую вкладку, когда состояние вкладки догнало её.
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
                .pointerInput(widthPx, itemWidth, indicatorWidth) {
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
                                    // Обычное нажатие: не переставляем индикатор под палец,
                                    // а даём ему плавно переехать к выбранной вкладке.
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
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                change.consume()
                            }
                        }
                    }
                }
        ) {
            // Индикатор-капсула: чуть светлее панели.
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

            // Иконки и подписи вкладок.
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
                        animationSpec = tween(
                            durationMillis = animMs,
                            easing = FastOutSlowInEasing
                        ),
                        label = "floatingTabIconScale"
                    )
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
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

private fun floatingTabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.DIARY -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
    MainTab.PROGRESS -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
    MainTab.HOMEWORK -> if (selected) Icons.Rounded.Assignment else Icons.Outlined.Assignment
    MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}
