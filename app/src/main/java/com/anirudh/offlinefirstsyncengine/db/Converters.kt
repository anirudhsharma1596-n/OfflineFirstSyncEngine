package com.anirudh.offlinefirstsyncengine.db



import androidx.room.TypeConverter
import com.anirudh.offlinefirstsyncengine.ds.CommandType

class Converters {
    @TypeConverter
    fun fromCommandType(value: CommandType): String {
        return value.name
    }

    @TypeConverter
    fun toCommandType(value: String): CommandType {
        return CommandType.valueOf(value)
    }

    @TypeConverter
    fun fromIntList(value: List<Int>): String {
        return value.joinToString(separator = ",")
    }

    @TypeConverter
    fun toIntList(value: String): List<Int> {
        if (value.isEmpty()) return emptyList()
        return value.split(',').map { it.toInt() }
    }
}
