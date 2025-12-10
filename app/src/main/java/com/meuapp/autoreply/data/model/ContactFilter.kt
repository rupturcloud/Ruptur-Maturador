package com.meuapp.autoreply.data.model

/**
 * Defines which contacts should receive auto-replies.
 */
enum class ContactFilter {
    ALL,           // Reply to everyone
    CONTACTS_ONLY, // Reply only to saved contacts
    UNKNOWN_ONLY   // Reply only to unknown numbers
}
