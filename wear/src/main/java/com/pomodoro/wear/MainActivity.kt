package com.pomodoro.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.pomodoro.wear.ui.WearHomeScreen
import com.pomodoro.wear.ui.theme.WearPomodoroTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WearPomodoroTheme {
                WearHomeScreen(context = applicationContext)
            }
        }
    }
}
