package ru.bars33.diary.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import ru.bars33.diary.R

/** Варианты иконки приложения (переключаются через activity-alias без переустановки). */
enum class AppIconOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val aliasClassName: String,
    val iconRes: Int
) {
    DEFAULT("DEFAULT", "Expressive", "Фирменная синяя", "ru.bars33.diary.MainActivityAliasDefault", R.mipmap.ic_launcher),
    MONO("MONO", "Монохром", "Чёрно-белая", "ru.bars33.diary.MainActivityAliasMono", R.mipmap.ic_launcher_mono),
    INK("INK", "Тёмная", "Ночной фон", "ru.bars33.diary.MainActivityAliasInk", R.mipmap.ic_launcher_ink);

    companion object {
        fun from(id: String): AppIconOption = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

object AppIconManager {

    fun setAppIcon(context: Context, target: AppIconOption): Boolean {
        val pm = context.packageManager
        val pkg = context.packageName
        val current = getActiveIcon(context)
        if (current == target) return false
        // Сначала включаем нужный alias, чтобы лаунчер всегда видел хотя бы одну точку входа.
        pm.setComponentEnabledSetting(
            ComponentName(pkg, target.aliasClassName),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        for (option in AppIconOption.entries) {
            if (option != target) {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, option.aliasClassName),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
        return true
    }

    fun getActiveIcon(context: Context): AppIconOption {
        val pm = context.packageManager
        val pkg = context.packageName
        for (option in AppIconOption.entries) {
            val state = pm.getComponentEnabledSetting(ComponentName(pkg, option.aliasClassName))
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return option
        }
        return AppIconOption.DEFAULT
    }

    /** Если после обновления все alias оказались выключены — включает иконку по умолчанию. */
    fun ensureValidLauncherIcon(context: Context) {
        val pm = context.packageManager
        val pkg = context.packageName
        val anyEnabled = AppIconOption.entries.any { option ->
            val state = pm.getComponentEnabledSetting(ComponentName(pkg, option.aliasClassName))
            when (state) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> option == AppIconOption.DEFAULT
                else -> false
            }
        }
        if (!anyEnabled) {
            pm.setComponentEnabledSetting(
                ComponentName(pkg, AppIconOption.DEFAULT.aliasClassName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
