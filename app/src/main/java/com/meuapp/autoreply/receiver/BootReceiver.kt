package com.meuapp.autoreply.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.meuapp.autoreply.service.ForegroundService
import com.meuapp.autoreply.util.PreferencesManager

/**
 * Receiver that starts the service when the device boots.
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON" ||
            intent.action == "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            Log.d(TAG, "Boot completed, checking if service should start")

            val preferencesManager = PreferencesManager.getInstance(context)

            // Start service if bot was enabled
            if (preferencesManager.isBotEnabled()) {
                Log.d(TAG, "Bot was enabled, starting foreground service")
                ForegroundService.start(context)
            }
        }
    }
}
