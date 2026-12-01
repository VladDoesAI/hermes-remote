package com.hermes.remote.media

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.KeyEvent
import com.hermes.remote.ForegroundServiceLauncher
import com.hermes.remote.audio.RecordingService

class MediaButtonReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        if (Intent.ACTION_MEDIA_BUTTON != intent.action) return
        
        val event = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)
        event?.let { keyEvent ->
            if (keyEvent.action == KeyEvent.ACTION_DOWN) {
                when (keyEvent.keyCode) {
                    KeyEvent.KEYCODE_HEADSETHOOK,
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                    KeyEvent.KEYCODE_MEDIA_PLAY -> {
                        launchRecordingService(context, ForegroundServiceLauncher.ACTION_START)
                        abortBroadcast()
                        return
                    }
                    KeyEvent.KEYCODE_MEDIA_PAUSE,
                    KeyEvent.KEYCODE_MEDIA_STOP -> {
                        launchRecordingService(context, ForegroundServiceLauncher.ACTION_STOP)
                        abortBroadcast()
                        return
                    }
                }
            }
        }
    }
    
    private fun launchRecordingService(context: Context, action: String) {
        val intent = Intent(context, ForegroundServiceLauncher::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(ForegroundServiceLauncher.EXTRA_ACTION, action)
        }
        context.startActivity(intent)
    }
}
