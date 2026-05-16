package com.pomodoro.app.wear

import android.content.Intent
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.pomodoro.app.PomodoroApp
import com.pomodoro.app.timer.TimerService

class PhoneWearSyncService : WearableListenerService() {

    companion object {
        const val PATH_COMMAND = "/pomodoro/command"
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path == PATH_COMMAND) {
            val command = String(messageEvent.data)
            val action = when (command) {
                "pause"  -> PomodoroApp.ACTION_PAUSE
                "resume" -> PomodoroApp.ACTION_RESUME
                "skip"   -> PomodoroApp.ACTION_SKIP
                "start"  -> PomodoroApp.ACTION_START
                "stop"   -> PomodoroApp.ACTION_STOP
                else -> return
            }
            val intent = Intent(this, TimerService::class.java).apply {
                this.action = action
            }
            startService(intent)
        }
    }
}
