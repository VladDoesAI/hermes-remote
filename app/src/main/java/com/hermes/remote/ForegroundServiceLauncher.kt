package com.hermes.remote

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.hermes.remote.audio.RecordingService

class ForegroundServiceLauncher : AppCompatActivity() {
    
    companion object {
        const val EXTRA_ACTION = "action"
        const val ACTION_START = "START"
        const val ACTION_STOP = "STOP"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val action = intent?.getStringExtra(EXTRA_ACTION) ?: ACTION_START
        
        if (checkPermissions()) {
            startRecordingService(action)
            finish()
        } else {
            requestPermissions()
        }
    }
    
    private fun checkPermissions(): Boolean {
        val hasRecord = ContextCompat.checkSelfPermission(
            this, 
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        
        val hasFgMic = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.FOREGROUND_SERVICE_MICROPHONE
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        
        return hasRecord && hasFgMic
    }
    
    private fun requestPermissions() {
        val permissions = mutableListOf<String>()
        
        if (ContextCompat.checkSelfPermission(
                this, 
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissions.add(Manifest.permission.RECORD_AUDIO)
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.FOREGROUND_SERVICE_MICROPHONE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissions.add(Manifest.permission.FOREGROUND_SERVICE_MICROPHONE)
        }
        
        if (permissions.isNotEmpty()) {
            requestPermissions(permissions.toTypedArray(), 0)
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            val action = intent?.getStringExtra(EXTRA_ACTION) ?: ACTION_START
            startRecordingService(action)
        }
        finish()
    }
    
    private fun startRecordingService(action: String) {
        val intent = Intent(this, RecordingService::class.java).apply {
            this.action = when (action) {
                ACTION_START -> RecordingService.ACTION_START
                ACTION_STOP -> RecordingService.ACTION_STOP
                else -> RecordingService.ACTION_START
            }
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}
