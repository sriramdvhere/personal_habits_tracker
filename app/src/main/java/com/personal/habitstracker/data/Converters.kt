package com.personal.habitstracker.data

import androidx.room.TypeConverter
import com.personal.habitstracker.domain.Frequency

class Converters {
    @TypeConverter fun fromFrequency(value: Frequency): String = value.name
    @TypeConverter fun toFrequency(value: String): Frequency = Frequency.valueOf(value)
}
