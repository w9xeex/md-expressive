package ru.bars33.diary.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.bars33.diary.data.SUBJECT_COLOR_PRESETS
import ru.bars33.diary.data.colorToHex
import ru.bars33.diary.data.parseHexColor

/**
 * Пикер цвета предмета: пресеты + свой HEX + сброс.
 * Используется в шторке предмета и в настройках.
 */
@Composable
fun SubjectColorPicker(
    subject: String,
    selectedColor: Int?,
    onPick: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var hexInput by remember(selectedColor) {
        mutableStateOf(selectedColor?.let(::colorToHex)?.removePrefix("#").orEmpty())
    }
    val parsed = parseHexColor(hexInput)

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Цвет предмета",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SUBJECT_COLOR_PRESETS) { preset ->
                val selected = selectedColor != null && (selectedColor and 0xFFFFFF) == (preset and 0xFFFFFF)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(preset))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) colors.onSurface else colors.outlineVariant,
                            shape = CircleShape
                        )
                        .clickable { onPick(preset) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = hexInput,
                onValueChange = { hexInput = it.take(8) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Свой HEX") },
                placeholder = { Text("RRGGBB") },
                shape = RoundedCornerShape(14.dp),
                isError = hexInput.isNotBlank() && parsed == null
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { parsed?.let(onPick) },
                enabled = parsed != null,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Применить")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Сейчас: ${selectedColor?.let(::colorToHex)?.uppercase() ?: "цвет по умолчанию"}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onReset, enabled = selectedColor != null) {
                Text("Сбросить цвет", fontWeight = FontWeight.Medium)
            }
        }
    }
}
