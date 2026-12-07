package com.zabanyar.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/** مبدل enum حضور به رشته برای ذخیره در SQLite. */
class Converters {
    @TypeConverter fun fromStatus(s: AttendanceStatus): String = s.name
    @TypeConverter fun toStatus(s: String): AttendanceStatus = AttendanceStatus.valueOf(s)
}

@Database(
    entities = [
        ClassEntity::class, StudentEntity::class, TermEntity::class,
        SessionEntity::class, ScoreEntryEntity::class, AttendanceEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun classDao(): ClassDao
    abstract fun studentDao(): StudentDao
    abstract fun termDao(): TermDao
    abstract fun sessionDao(): SessionDao
    abstract fun scoreDao(): ScoreDao
    abstract fun attendanceDao(): AttendanceDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "zabanyar.db").build()
    }
}
