package com.meuapp.autoreply.util

/**
 * Application constants.
 */
object Constants {
    // WhatsApp package names
    const val WHATSAPP_PACKAGE = "com.whatsapp"
    const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    // Notification channels
    const val NOTIFICATION_CHANNEL_ID = "autoreply_service_channel"
    const val NOTIFICATION_CHANNEL_NAME = "AutoReply Service"
    const val FOREGROUND_SERVICE_ID = 1001

    // Default values
    const val DEFAULT_REPLY_DELAY_MS = 1000L
    const val DEFAULT_COOLDOWN_MS = 60000L // 1 minute
    const val DEFAULT_SCHEDULE_START = "08:00"
    const val DEFAULT_SCHEDULE_END = "22:00"

    // Preferences keys
    object Prefs {
        const val BOT_ENABLED = "bot_enabled"
        const val REPLY_TO_GROUPS = "reply_to_groups"
        const val REPLY_DELAY = "reply_delay"
        const val COOLDOWN = "cooldown"
        const val DEFAULT_REPLY = "default_reply"
        const val CONTACT_FILTER = "contact_filter"
        const val SCHEDULE_ENABLED = "schedule_enabled"
        const val SCHEDULE_START_HOUR = "schedule_start_hour"
        const val SCHEDULE_START_MINUTE = "schedule_start_minute"
        const val SCHEDULE_END_HOUR = "schedule_end_hour"
        const val SCHEDULE_END_MINUTE = "schedule_end_minute"
        const val ACTIVE_DAYS = "active_days"
        const val BLACKLIST = "blacklist"
        const val WHITELIST = "whitelist"
        const val WHITELIST_MODE = "whitelist_mode"
        const val WHATSAPP_ENABLED = "whatsapp_enabled"
        const val WHATSAPP_BUSINESS_ENABLED = "whatsapp_business_enabled"

        // AI Settings
        const val AI_ENABLED = "ai_enabled"
        const val AI_PROVIDER = "ai_provider"
        const val AI_API_KEY = "ai_api_key"
        const val AI_MODEL = "ai_model"
        const val AI_SYSTEM_PROMPT = "ai_system_prompt"
    }

    // Default AI prompt
    const val DEFAULT_AI_PROMPT = "Você é um assistente de resposta automática do WhatsApp. " +
        "Responda de forma educada, natural e objetiva. " +
        "Mantenha as respostas curtas e diretas."
}
