package ru.bars33.diary.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val text: String
)

private val onboardingPages = listOf(
    OnboardingPage(
        icon = Icons.Rounded.AutoAwesome,
        title = "Добро пожаловать в МД Expressive",
        text = "Дневник, оценки и домашние задания в одном приложении. Оформление подстраивается под вас: акценты, обои, шрифты и анимации."
    ),
    OnboardingPage(
        icon = Icons.Rounded.SwipeVertical,
        title = "Потяните сверху",
        text = "Потяните «ручку» у верхнего края вниз — откроется меню быстрых действий: вкладки, обновление, приватность и оформление."
    ),
    OnboardingPage(
        icon = Icons.Rounded.Gesture,
        title = "Жесты и приватность",
        text = "Перетаскивайте индикатор на нижней панели, чтобы переключать вкладки. Двойной тап по имени скрывает данные от посторонних глаз."
    )
)

/** Приветственный онбординг с анимированными страницами и подсказками по жестам. */
@Composable
fun OnboardingOverlay(onDone: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val colors = MaterialTheme.colorScheme
    val last = page == onboardingPages.lastIndex
    val pageScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "onboardingScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .graphicsLayer {
                    scaleX = pageScale
                    scaleY = pageScale
                },
            shape = RoundedCornerShape(32.dp),
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
            tonalElevation = 4.dp,
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(tween(320)) { if (forward) it / 2 else -it / 2 } +
                            fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(tween(220)) { if (forward) -it / 2 else it / 2 } +
                                fadeOut(tween(180)))
                    },
                    label = "onboardingPage"
                ) { index ->
                    val item = onboardingPages[index]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(colors.primaryContainer, colors.tertiaryContainer)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    onboardingPages.indices.forEach { index ->
                        val active = index == page
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(width = if (active) 26.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(if (active) colors.primary else colors.outlineVariant)
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!last) {
                        ExpressiveTextButton(
                            onClick = onDone,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Пропустить")
                        }
                    }
                    ExpressiveButton(
                        onClick = {
                            if (last) onDone() else page += 1
                        },
                        modifier = Modifier.weight(1.2f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 18.dp,
                            vertical = 12.dp
                        )
                    ) {
                        Text(if (last) "Начать" else "Далее")
                    }
                }
            }
        }
    }
}

@Suppress("unused")
private val onboardingPalette = Icons.Rounded.Palette
@Suppress("unused")
private val onboardingLock = Icons.Rounded.Lock
@Suppress("unused")
private val onboardingSparkle: @Composable () -> Unit = {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {}
}
