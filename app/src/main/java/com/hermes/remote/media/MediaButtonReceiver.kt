package com.hermes.remote.media

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import com.hermes.remote.ForegroundServiceLauncher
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
                        handleMediaButton(context, ForegroundServiceLauncher.ACTION_START)
                    }
                }
                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                    if (keyEvent.action == KeyEvent.ACTION_DOWN) {
                        handleMediaButton(context, ForegroundServiceLauncher.ACTION_START)
                    }
                }
                KeyEvent.KEYCODE_MEDIA_PAUSE,
                KeyEvent.KEYCODE_MEDIA_STOP -> {
                    if (keyEvent.action == KeyEvent.ACTION_DOWN) {
                        handleMediaButton(context, ForegroundServiceLauncher.ACTION_STOP)
                    }
                }
                KeyEvent.KEYCODE_MEDIA_RECORD -> {
                    if (keyEvent.action == KeyEvent.ACTION_DOWN) {
                        handleMediaButton(context, ForegroundServiceLauncher.ACTION_START)
                    }
                }
            }
        }
        
        // Abort broadcast to prevent other apps from handling
        abortBroadcast()
    }
    
    private fun handleMediaButton(context: Context, action: String) {
        // Launch ForegroundServiceLauncher which will handle permission requests
        // and start the RecordingService
        val launchIntent = Intent(context, ForegroundServiceLauncher::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(ForegroundServiceLauncher.EXTRA_ACTION, action)
        }
        context.startActivity(launchIntent)
    }
}
