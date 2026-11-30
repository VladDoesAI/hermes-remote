package com.hermes.remote

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    
        
    private val requestRecordAudio = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            Toast.makeText(this, "Microphone access granted", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Microphone access required", Toast.LENGTH_LONG).show()
        }
    }
    
    private val requestNotification = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            Toast.makeText(this, "Notification permission granted", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        // Start the MediaSessionService to make it visible to the watch
        startService(Intent(this, com.hermes.remote.media.HermesMediaSessionService::class.java))
        
        checkPermissions()
        setupUI()
    }

    private fun checkPermissions() {
        val recordPermission = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        )
        val notificationPermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            PackageManager.PERMISSION_GRANTED
        }
        
        val permissionsToRequest = mutableListOf<String>()
        if (recordPermission != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.RECORD_AUDIO)
        }
        if (notificationPermission != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        
        if (permissionsToRequest.isNotEmpty()) {
            requestRecordAudio.launch(Manifest.permission.RECORD_AUDIO)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                requestNotification.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun setupUI() {
        findViewById<Button>(R.id.btnStartRecording).setOnClickListener {
            startRecordingService()
        }
        
        findViewById<Button>(R.id.btnStopRecording).setOnClickListener {
            stopRecordingService()
        }
    }

    private fun startRecordingService() {
        val intent = Intent(this, com.hermes.remote.audio.RecordingService::class.java).apply {
            action = com.hermes.remote.audio.RecordingService.ACTION_START
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        finish() // Keep UI minimal - service handles everything
    }

    private fun stopRecordingService() {
        val intent = Intent(this, com.hermes.remote.audio.RecordingService::class.java).apply {
            action = com.hermes.remote.audio.RecordingService.ACTION_STOP
        }
        startService(intent)
    }
}
