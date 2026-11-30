package com.hermes.remote.audio

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.hermes.remote.HermesRemoteApp
import com.hermes.remote.MainActivity
import com.hermes.remote.R
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class RecordingService : Service() {
    
    companion object {
        const val ACTION_START = "com.hermes.remote.ACTION_START"
        const val ACTION_STOP = "com.hermes.remote.ACTION_STOP"
        const val ACTION_CANCEL = "com.hermes.remote.ACTION_CANCEL"
        
        const val EXTRA_SESSION_ID = "session_id"
        
        private const val SAMPLE_RATE = 44100
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val BUFFER_SIZE = AudioRecord.getMinBufferSize(
            SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT
        )
        
        private const val MAX_RECORDING_DURATION_MS = 60000 // 60 seconds
    }
    
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var recordingThread: Thread? = null
    private var outputFile: File? = null
    private var fileOutputStream: FileOutputStream? = null
    private var startTime: Long = 0
    
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.action?.let { action ->
            when (action) {
                ACTION_START -> startRecording()
                ACTION_STOP -> stopRecording()
                ACTION_CANCEL -> cancelRecording()
            }
        }
        return START_STICKY
    }

    private fun startRecording() {
        if (isRecording) return
        
        // Create output file in app cache
        val cacheDir = cacheDir
        outputFile = File.createTempFile("hermes_recording_", ".wav", cacheDir)
        
        try {
            fileOutputStream = FileOutputStream(outputFile)
            
            // Write WAV header placeholder (will be updated later)
            writeWavHeader(fileOutputStream!!, 0)
            
            // Initialize AudioRecord
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                BUFFER_SIZE * 2
            )
            
            audioRecord?.startRecording()
            isRecording = true
            startTime = System.currentTimeMillis()
            
            // Start recording thread
            recordingThread = Thread {
                val buffer = ByteArray(BUFFER_SIZE)
                var bytesRead: Int
                
                while (isRecording) {
                    bytesRead = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (bytesRead > 0) {
                        fileOutputStream?.write(buffer, 0, bytesRead)
                    }
                    
                    // Check duration
                    val elapsed = System.currentTimeMillis() - startTime
                    if (elapsed >= MAX_RECORDING_DURATION_MS) {
                        stopRecording()
                        break
                    }
                }
                
                // Update WAV header with actual size
                fileOutputStream?.let { fos ->
                    val totalSize = fos.channel.size()
                    val dataSize = totalSize - 44 // Subtract header size
                    updateWavHeader(fos, dataSize)
                }
            }.apply { start() }
            
            // Show foreground notification
            showRecordingNotification()
            
        } catch (e: Exception) {
            stopSelf()
            throw e
        }
    }

    private fun stopRecording() {
        if (!isRecording) return
        
        isRecording = false
        
        // Stop audio recording
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        
        // Close file
        fileOutputStream?.close()
        fileOutputStream = null
        
        // Stop thread
        recordingThread?.join(1000)
        recordingThread = null
        
        // Process the recording
        outputFile?.let { file ->
            processRecording(file)
        }
        
        // Update notification
        updateNotification("Processing...", false)
    }

    private fun cancelRecording() {
        isRecording = false
        
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        
        fileOutputStream?.close()
        fileOutputStream = null
        
        recordingThread?.join(1000)
        recordingThread = null
        
        // Delete the recording
        outputFile?.delete()
        outputFile = null
        
        stopSelf()
    }

    private fun processRecording(file: File) {
        // TODO: Transcribe and submit to Hermes
        // For now, just show completion
        showCompletionNotification(file)
        stopSelf()
    }

    private fun showRecordingNotification() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val stopIntent = Intent(this, RecordingService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val cancelIntent = Intent(this, RecordingService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPendingIntent = PendingIntent.getService(
            this, 2, cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, HermesRemoteApp.CHANNEL_RECORDING)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle("Recording")
            .setContentText("Speak your command...")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_stop, "Stop", stopPendingIntent)
            .addAction(R.drawable.ic_cancel, "Cancel", cancelPendingIntent)
            .build()
        
        startForeground(1, notification)
    }

    private fun updateNotification(text: String, ongoing: Boolean) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, HermesRemoteApp.CHANNEL_RECORDING)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle("Hermes Remote")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOngoing(ongoing)
            .setContentIntent(pendingIntent)
            .build()
        
        val nm = getSystemService(NOTIFICATION_SERVICE)
        nm?.let { notificationManager ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                notificationManager.startForeground(1, notification)
            }
        }
    }

    private fun showCompletionNotification(file: File) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, HermesRemoteApp.CHANNEL_TASKS)
            .setSmallIcon(R.drawable.ic_check)
            .setContentTitle("Command Received")
            .setContentText("Processing your voice command...")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        
        val nm = getSystemService(NOTIFICATION_SERVICE)
        nm?.let { notificationManager ->
            notificationManager.notify(2, notification)
        }
    }

    private fun writeWavHeader(out: FileOutputStream, dataSize: Long) {
        val header = ByteArray(44)
        
        // RIFF header
        header[0] = 'R'.toByte()
        header[1] = 'I'.toByte()
        header[2] = 'F'.toByte()
        header[3] = 'F'.toByte()
        
        // File size (placeholder)
        val fileSize = dataSize + 36
        header[4] = (fileSize and 0xFF).toByte()
        header[5] = ((fileSize shr 8) and 0xFF).toByte()
        header[6] = ((fileSize shr 16) and 0xFF).toByte()
        header[7] = ((fileSize shr 24) and 0xFF).toByte()
        
        // WAVE format
        header[8] = 'W'.toByte()
        header[9] = 'A'.toByte()
        header[10] = 'V'.toByte()
        header[11] = 'E'.toByte()
        
        // fmt chunk
        header[12] = 'f'.toByte()
        header[13] = 'm'.toByte()
        header[14] = 't'.toByte()
        header[15] = ' '.toByte()
        header[16] = 16 // Chunk size
        header[17] = 0
        header[18] = 0
        header[19] = 0
        header[20] = 1 // PCM format
        header[21] = 0
        header[22] = 1 // Channels (mono)
        header[23] = 0
        header[24] = (SAMPLE_RATE and 0xFF).toByte()
        header[25] = ((SAMPLE_RATE shr 8) and 0xFF).toByte()
        header[26] = ((SAMPLE_RATE shr 16) and 0xFF).toByte()
        header[27] = ((SAMPLE_RATE shr 24) and 0xFF).toByte()
        header[28] = (SAMPLE_RATE * 2 and 0xFF).toByte() // Byte rate
        header[29] = ((SAMPLE_RATE * 2 shr 8) and 0xFF).toByte()
        header[30] = ((SAMPLE_RATE * 2 shr 16) and 0xFF).toByte()
        header[31] = ((SAMPLE_RATE * 2 shr 24) and 0xFF).toByte()
        header[32] = 2 // Block align
        header[33] = 0
        header[34] = 16 // Bits per sample
        header[35] = 0
        
        // data chunk
        header[36] = 'd'.toByte()
        header[37] = 'a'.toByte()
        header[38] = 't'.toByte()
        header[39] = 'a'.toByte()
        header[40] = (dataSize and 0xFF).toByte()
        header[41] = ((dataSize shr 8) and 0xFF).toByte()
        header[42] = ((dataSize shr 16) and 0xFF).toByte()
        header[43] = ((dataSize shr 24) and 0xFF).toByte()
        
        out.write(header)
    }

    private fun updateWavHeader(out: FileOutputStream, dataSize: Long) {
        val fileSize = dataSize + 36
        
        out.channel.position(4)
        out.write(byteArrayOf(
            (fileSize and 0xFF).toByte(),
            ((fileSize shr 8) and 0xFF).toByte(),
            ((fileSize shr 16) and 0xFF).toByte(),
            ((fileSize shr 24) and 0xFF).toByte()
        ))
        
        out.channel.position(40)
        out.write(byteArrayOf(
            (dataSize and 0xFF).toByte(),
            ((dataSize shr 8) and 0xFF).toByte(),
            ((dataSize shr 16) and 0xFF).toByte(),
            ((dataSize shr 24) and 0xFF).toByte()
        ))
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelRecording()
    }
}
