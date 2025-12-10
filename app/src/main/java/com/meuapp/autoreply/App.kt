package com.meuapp.autoreply

import android.app.Application
import com.meuapp.autoreply.util.NotificationHelper

/**
 * Application class for AutoReply Bot.
 */
class App : Application() {

    override fun onCreate() {
        super.onCreate()

        // Create notification channel early
        NotificationHelper.createNotificationChannel(this)
    }
}
