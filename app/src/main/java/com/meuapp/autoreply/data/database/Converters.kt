package com.meuapp.autoreply.data.database

import androidx.room.TypeConverter
import com.meuapp.autoreply.data.model.MatchType

/**
 * Type converters for Room database to handle enum types.
 */
class Converters {
    @TypeConverter
    fun fromMatchType(matchType: MatchType): String {
        return matchType.name
    }

    @TypeConverter
    fun toMatchType(value: String): MatchType {
        return MatchType.valueOf(value)
    }
}
