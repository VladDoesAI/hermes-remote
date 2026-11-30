package com.hermes.remote.media

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import com.google.common.collect.ImmutableList

class HermesMediaSessionService : androidx.media3.session.MediaSessionService() {
    
    private var mediaSession: MediaSession? = null
    private val player: ExoPlayer by lazy {
        ExoPlayer.Builder(this).build().apply {
            playbackState = Player.STATE_IDLE
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this, 0,
                    Intent(this, com.hermes.remote.MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setId("HermesRemoteSession")
            .build()
        
        mediaSession?.let { session ->
            session.setPlaybackState(Player.STATE_IDLE)
            session.setPlayer(player)
        }
    }
    
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }
    
    override fun onDestroy() {
        mediaSession?.player?.release()
        mediaSession?.release()
        mediaSession = null
        player.release()
        super.onDestroy()
    }
}