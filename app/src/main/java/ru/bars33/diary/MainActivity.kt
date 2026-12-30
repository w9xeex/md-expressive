package ru.bars33.diary

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import ru.bars33.diary.data.GradeNotifier
import ru.bars33.diary.ui.BarsApp
import ru.bars33.diary.ui.MainTab
import ru.bars33.diary.util.AppIconManager

class MainActivity : ComponentActivity() {

    private val openTabRequest = mutableStateOf<MainTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        runCatching { AppIconManager.ensureValidLauncherIcon(applicationContext) }
        handleNotificationIntent(intent)
        setContent {
            BarsApp(
                openTabRequest = openTabRequest.value,
                onOpenTabHandled = { openTabRequest.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val tab = intent?.getStringExtra(GradeNotifier.EXTRA_OPEN_TAB) ?: return
        if (tab == MainTab.PROGRESS.name) openTabRequest.value = MainTab.PROGRESS
    }
}
