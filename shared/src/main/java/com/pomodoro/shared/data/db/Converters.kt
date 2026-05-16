package com.pomodoro.shared.data.db

import androidx.room.TypeConverter
import com.pomodoro.shared.data.model.SessionStatus
import com.pomodoro.shared.data.model.SessionType

class Converters {

    @TypeConverter
    fun fromSessionType(value: SessionType): String = value.name

    @TypeConverter
    fun toSessionType(value: String): SessionType = SessionType.valueOf(value)

    @TypeConverter
    fun fromSessionStatus(value: SessionStatus): String = value.name

    @TypeConverter
    fun toSessionStatus(value: String): SessionStatus = SessionStatus.valueOf(value)
}
