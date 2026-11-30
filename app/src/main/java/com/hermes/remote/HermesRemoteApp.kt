package com.hermes.remote

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

class HermesRemoteApp : Application() {
    
    companion object {
        const val CHANNEL_RECORDING = "recording_channel"
        const val CHANNEL_TASKS = "tasks_channel"
        const val CHANNEL_ERRORS = "errors_channel"
        
        lateinit var instance: HermesRemoteApp
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            val recordingChannel = NotificationChannel(
                CHANNEL_RECORDING,
                "Recording",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Active voice recording"
                setShowBadge(false)
            }
            
            val tasksChannel = NotificationChannel(
                CHANNEL_TASKS,
                "Tasks",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Hermes task notifications"
                setShowBadge(true)
            }
            
            val errorsChannel = NotificationChannel(
                CHANNEL_ERRORS,
                "Errors",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Error notifications"
                setShowBadge(true)
            }
            
            nm.createNotificationChannels(
                listOf(recordingChannel, tasksChannel, errorsChannel)
            )
        }
    }
}
