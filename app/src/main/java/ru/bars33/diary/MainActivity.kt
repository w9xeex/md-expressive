package ru.bars33.diary

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ru.bars33.diary.ui.BarsApp

class MainActivity : ComponentActivity() {

    private var openToday by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        openToday = intent?.action == ACTION_OPEN_TODAY
        setContent {
            BarsApp(
                openToday = openToday,
                onOpenTodayHandled = { openToday = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == ACTION_OPEN_TODAY) openToday = true
    }

    companion object {
        const val ACTION_OPEN_TODAY = "ru.bars33.diary.action.OPEN_TODAY"
    }
}
