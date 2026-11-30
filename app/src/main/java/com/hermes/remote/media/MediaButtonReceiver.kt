package com.hermes.remote.media

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import com.hermes.remote.audio.RecordingService

class MediaButtonReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        if (Intent.ACTION_MEDIA_BUTTON != intent.action) return
        
        val event = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)
        event?.let { keyEvent ->
            when (keyEvent.keyCode) {
                KeyEvent.KEYCODE_HEADSETHOOK,
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    if (keyEvent.action == KeyEvent.ACTION_DOWN) {
                        handleMediaButton(context, "PLAY_PAUSE")
                    }
                }
                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                    if (keyEvent.action == KeyEvent.ACTION_DOWN) {
                        handleMediaButton(context, "PLAY")
                    }
                }
                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    if (keyEvent.action == KeyEvent.ACTION_DOWN) {
                        handleMediaButton(context, "PAUSE")
                    }
                }
                KeyEvent.KEYCODE_MEDIA_STOP -> {
                    if (keyEvent.action == KeyEvent.ACTION_DOWN) {
                        handleMediaButton(context, "STOP")
                    }
                }
                KeyEvent.KEYCODE_MEDIA_RECORD -> {
                    if (keyEvent.action == KeyEvent.ACTION_DOWN) {
                        handleMediaButton(context, "RECORD")
                    }
                }
            }
        }
        
        // Abort broadcast to prevent other apps from handling
        abortBroadcast()
    }
    
    private fun handleMediaButton(context: Context, action: String) {
        val intent = when (action) {
            "RECORD", "PLAY" -> {
                Intent(context, com.hermes.remote.audio.RecordingService::class.java).apply {
                    this.action = com.hermes.remote.audio.RecordingService.ACTION_START
                }
            }
            "PAUSE", "STOP" -> {
                Intent(context, com.hermes.remote.audio.RecordingService::class.java).apply {
                    this.action = com.hermes.remote.audio.RecordingService.ACTION_STOP
                }
            }
            else -> null
        }
        
        intent?.let {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(it)
            } else {
                context.startService(it)
            }
        }
    }
}
