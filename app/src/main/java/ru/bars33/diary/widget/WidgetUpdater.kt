package ru.bars33.diary.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.glance.appwidget.updateAll
import ru.bars33.diary.data.AppPrefs
import ru.bars33.diary.data.WidgetStore
import ru.bars33.diary.data.nextWidgetBoundary
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Обновление виджета расписания и будильники на границы уроков.
 *
 * Виджет не ходит в сеть: он рисует сохранённый снимок расписания на текущий момент.
 * Поэтому его достаточно перерисовать при загрузке новых данных, смене настроек
 * и по будильнику в начале/конце каждого урока (а также в полночь — чтобы
 * сменился день). Будильники неточные (без разрешения SCHEDULE_EXACT_ALARM):
 * для виджета важна не секундная точность, а отсутствие лишних разрешений.
 */
object WidgetUpdater {

    private const val ALARM_REQUEST_CODE = 3301
    private const val ACTION_TICK = "ru.bars33.diary.action.WIDGET_TICK"
    private const val DEBOUNCE_MS = 450L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pendingUpdate: Job? = null

    /** Немедленно перерисовать все экземпляры виджета и перенести будильник. */
    fun updateNow(context: Context) {
        val app = context.applicationContext
        pendingUpdate?.cancel()
        pendingUpdate = scope.launch {
            runCatching { ScheduleWidget().updateAll(app) }
            scheduleNext(app)
        }
    }

    /** Отложенное обновление для быстрых изменений (набор текста в настройках). */
    fun updateDebounced(context: Context) {
        val app = context.applicationContext
        pendingUpdate?.cancel()
        pendingUpdate = scope.launch {
            delay(DEBOUNCE_MS)
            runCatching { ScheduleWidget().updateAll(app) }
            scheduleNext(app)
        }
    }

    /** Перерисовка после срабатывания будильника; вызывается из [WidgetAlarmReceiver]. */
    suspend fun updateSuspending(context: Context) {
        val app = context.applicationContext
        runCatching { ScheduleWidget().updateAll(app) }
        scheduleNext(app)
    }

    /** Ставит будильник на ближайшую границу урока или полночь. */
    fun scheduleNext(context: Context) {
        val app = context.applicationContext
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val snapshot = WidgetStore.load(AppPrefs(app))
        val next = nextWidgetBoundary(snapshot, LocalDateTime.now())
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pending = alarmIntent(app)
        runCatching {
            val exact = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()
            when {
                exact -> alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ->
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                else -> alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }

    /** Снимает будильник (когда все виджеты удалены с рабочего стола). */
    fun cancel(context: Context) {
        val app = context.applicationContext
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(alarmIntent(app))
    }

    private fun alarmIntent(context: Context): PendingIntent {
        val intent = Intent(context, WidgetAlarmReceiver::class.java).setAction(ACTION_TICK)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
