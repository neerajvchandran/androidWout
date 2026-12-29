package com.example.woutx.data.database

import androidx.room.TypeConverter
import com.example.woutx.data.model.SessionStatus
import com.example.woutx.data.model.SetType

class Converters {
    @TypeConverter
    fun fromSetType(value: SetType): String = value.name

    @TypeConverter
    fun toSetType(value: String): SetType = SetType.fromName(value)

    @TypeConverter
    fun fromSessionStatus(value: SessionStatus): String = value.name

    @TypeConverter
    fun toSessionStatus(value: String): SessionStatus =
        runCatching { SessionStatus.valueOf(value) }.getOrDefault(SessionStatus.IN_PROGRESS)
}
