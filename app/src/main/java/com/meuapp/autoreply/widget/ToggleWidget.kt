package com.meuapp.autoreply.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.widget.RemoteViews
import com.meuapp.autoreply.R
import com.meuapp.autoreply.service.ForegroundService
import com.meuapp.autoreply.util.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Widget for toggling the bot on/off from the home screen.
 */
class ToggleWidget : AppWidgetProvider() {

    companion object {
        const val ACTION_TOGGLE = "com.meuapp.autoreply.TOGGLE_BOT"

        fun updateWidget(context: Context) {
            val intent = Intent(context, ToggleWidget::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            }
            context.sendBroadcast(intent)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        if (intent.action == ACTION_TOGGLE) {
            toggleBot(context)
        }
    }

    private fun toggleBot(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            val prefs = PreferencesManager.getInstance(context)
            val currentState = prefs.isBotEnabled()
            val newState = !currentState

            prefs.setBotEnabled(newState)

            if (newState) {
                ForegroundService.start(context)
            } else {
                ForegroundService.stop(context)
            }

            // Update all widgets
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetComponent = android.content.ComponentName(context, ToggleWidget::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(widgetComponent)

            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }
    }

    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val prefs = PreferencesManager.getInstance(context)
        val isEnabled = prefs.isBotEnabled()

        val views = RemoteViews(context.packageName, R.layout.widget_toggle)

        // Update icon based on state
        views.setImageViewResource(
            R.id.widget_icon,
            if (isEnabled) R.drawable.ic_bot_on else R.drawable.ic_bot_off
        )

        // Update text
        views.setTextViewText(
            R.id.widget_status,
            if (isEnabled) "Ativo" else "Inativo"
        )

        // Set click action
        val toggleIntent = Intent(context, ToggleWidget::class.java).apply {
            action = ACTION_TOGGLE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
