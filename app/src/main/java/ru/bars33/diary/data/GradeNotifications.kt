package ru.bars33.diary.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import ru.bars33.diary.MainActivity
import ru.bars33.diary.R
import java.time.LocalDate

/** Событие оценки для отслеживания новых отметок и уведомлений. */
data class MarkEvent(
    val key: String,
    val childId: String,
    val subject: String,
    val date: LocalDate,
    val value: String,
    val description: String
)

/**
 * Собирает стабильные ключи всех оценок дневника. Повторяющиеся оценки
 * (одинаковый предмет, дата, значение и комментарий) различаются порядковым номером.
 */
fun collectMarkEvents(childId: String, days: List<DiaryDay>): List<MarkEvent> {
    val events = ArrayList<MarkEvent>()
    val seen = HashMap<String, Int>()
    days.sortedBy { it.date }.forEach { day ->
        day.lessons.sortedBy { it.number }.forEach { lesson ->
            val subject = lesson.discipline.trim()
            lesson.marks.forEach { mark ->
                val base = listOf(
                    childId,
                    day.date.toString(),
                    subject.lowercase(),
                    mark.value.trim(),
                    mark.description.trim()
                ).joinToString("|")
                val ordinal = (seen[base] ?: 0) + 1
                seen[base] = ordinal
                events += MarkEvent(
                    key = "$base#$ordinal",
                    childId = childId,
                    subject = subject.ifBlank { "Предмет" },
                    date = day.date,
                    value = mark.value.trim(),
                    description = mark.description.trim()
                )
            }
        }
    }
    return events
}

/** Системные уведомления о новых оценках. */
object GradeNotifier {

    const val CHANNEL_ID = "grades"
    const val EXTRA_OPEN_TAB = "open_tab"
    private const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Оценки",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Уведомления о новых оценках в дневнике"
        }
        manager.createNotificationChannel(channel)
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.areNotificationsEnabled()
    }

    fun notifyNewMarks(
        context: Context,
        events: List<MarkEvent>,
        hideDetails: Boolean
    ) {
        if (events.isEmpty()) return
        ensureChannel(context)
        if (!canPost(context)) return

        val title = if (events.size == 1) {
            if (hideDetails) "Новая оценка" else "Новая оценка: ${events.first().value}"
        } else {
            "Новые оценки: ${events.size}"
        }
        val text = when {
            hideDetails -> "Откройте приложение, чтобы посмотреть подробности."
            events.size == 1 -> {
                val event = events.first()
                val description = event.description.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                "${event.subject} · ${event.date.dayOfMonth}.${
                    event.date.monthValue.toString().padStart(2, '0')
                }$description"
            }
            else -> events.take(5).joinToString(" · ") { "${it.subject}: ${it.value}" } +
                if (events.size > 5) " и ещё ${events.size - 5}" else ""
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, "PROGRESS")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_mono_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        context.getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notification)
    }
}
