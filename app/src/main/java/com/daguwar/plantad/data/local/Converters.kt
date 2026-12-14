package com.daguwar.plantad.data.local

import androidx.room.TypeConverter
import com.daguwar.plantad.data.model.WindowDirection

class Converters {
    @TypeConverter
    fun fromDirection(direction: WindowDirection): String = direction.name

    @TypeConverter
    fun toDirection(value: String): WindowDirection = WindowDirection.fromName(value)
}
