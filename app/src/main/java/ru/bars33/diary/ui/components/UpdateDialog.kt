package ru.bars33.diary.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.bars33.diary.ui.AppViewModel
import ru.bars33.diary.ui.UiState
import java.util.Locale

/**
 * Диалог проверки и установки обновлений из GitHub Releases.
 */
@Composable
fun UpdateDialog(state: UiState, viewModel: AppViewModel) {
    if (!state.showUpdateDialog) return
    val colors = MaterialTheme.colorScheme
    val info = state.updateInfo

    AlertDialog(
        onDismissRequest = {
            if (!state.updateDownloading) viewModel.dismissUpdateDialog()
        },
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null
            )
        },
        title = {
            Text(
                when {
                    state.updateChecking && info == null -> "Проверка обновлений"
                    info != null -> "Доступно обновление"
                    else -> "Обновления"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                when {
                    state.updateChecking && info == null -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Проверяем обновления на GitHub…",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    info != null -> {
                        Text(
                            text = buildString {
                                append("Версия ")
                                append(info.versionName)
                                if (info.apkSize > 0) {
                                    append(" · ")
                                    append(String.format(Locale.ROOT, "%.1f", info.apkSize / 1048576.0))
                                    append(" МБ")
                                }
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (info.notes.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = info.notes.trim(),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (state.updateDownloading) {
                            Spacer(Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { state.updateProgress / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Скачивание… ${state.updateProgress}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        if (state.updateReady && !state.updateDownloading) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Загрузка завершена. Нажмите «Установить».",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.primary
                            )
                        }
                        state.updateMessage?.let { message ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        state.updateError?.let { error ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = state.updateMessage ?: "У вас последняя версия.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        state.updateError?.let { error ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                info == null && state.updateChecking -> Unit
                info == null -> Button(onClick = { viewModel.dismissUpdateDialog() }) {
                    Text("Понятно")
                }
                state.updateDownloading -> Unit
                state.updateReady -> Button(onClick = { viewModel.installUpdate() }) {
                    Text("Установить")
                }
                else -> Button(onClick = { viewModel.downloadUpdate() }) {
                    Text("Скачать и установить")
                }
            }
        },
        dismissButton = {
            if (!state.updateDownloading && !(info == null && state.updateChecking)) {
                TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
                    Text(if (info != null) "Позже" else "Закрыть")
                }
            }
        },
        containerColor = colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge
    )
}
