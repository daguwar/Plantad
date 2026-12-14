package com.daguwar.planted.data.local

import androidx.room.TypeConverter
import com.daguwar.planted.data.model.WindowDirection

class Converters {
    @TypeConverter
    fun fromDirection(direction: WindowDirection): String = direction.name

    @TypeConverter
    fun toDirection(value: String): WindowDirection = WindowDirection.fromName(value)
}
