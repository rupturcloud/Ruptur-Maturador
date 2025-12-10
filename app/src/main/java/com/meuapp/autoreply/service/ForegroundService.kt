package com.meuapp.autoreply.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.meuapp.autoreply.data.repository.ReplyRepository
import com.meuapp.autoreply.util.Constants
import com.meuapp.autoreply.util.NotificationHelper
import com.meuapp.autoreply.util.PreferencesManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

/**
 * Foreground service that keeps the app running and shows persistent notification.
 */
class ForegroundService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var preferencesManager: PreferencesManager
    private lateinit var repository: ReplyRepository

    companion object {
        const val TAG = "ForegroundService"
        const val ACTION_START = "com.meuapp.autoreply.START_SERVICE"
        const val ACTION_STOP = "com.meuapp.autoreply.STOP_SERVICE"

        @Volatile
        var isRunning = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, ForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferencesManager = PreferencesManager.getInstance(this)
        repository = ReplyRepository.getInstance(this)
        NotificationHelper.createNotificationChannel(this)
        Log.d(TAG, "ForegroundService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startForegroundService()
            ACTION_STOP -> stopForegroundService()
        }
        return START_STICKY
    }

    private fun startForegroundService() {
        if (isRunning) return

        isRunning = true
        Log.d(TAG, "Starting foreground service")

        scope.launch {
            val todayCount = repository.getTodayCount()
            val notification = NotificationHelper.buildForegroundNotification(
                this@ForegroundService,
                preferencesManager.isBotEnabled(),
                todayCount
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    Constants.FOREGROUND_SERVICE_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(Constants.FOREGROUND_SERVICE_ID, notification)
            }

            // Listen for bot state changes
            observeBotState()
        }
    }

    private fun observeBotState() {
        scope.launch {
            preferencesManager.isBotEnabledFlow.collectLatest { isEnabled ->
                val todayCount = repository.getTodayCount()
                NotificationHelper.updateNotification(
                    this@ForegroundService,
                    isEnabled,
                    todayCount
                )
            }
        }
    }

    private fun stopForegroundService() {
        Log.d(TAG, "Stopping foreground service")
        isRunning = false
        scope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        scope.cancel()
        Log.d(TAG, "ForegroundService destroyed")
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
