package com.meuapp.autoreply.data.model

/**
 * Defines how the trigger text should be matched against incoming messages.
 */
enum class MatchType {
    EXACT,       // Message must be exactly equal to trigger
    CONTAINS,    // Message must contain the trigger text
    STARTS_WITH, // Message must start with the trigger text
    ALL          // Match any message (default response)
}
