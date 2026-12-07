package com.zabanyar.app.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/** مبدل enum حضور به رشته برای ذخیره در SQLite. */
class Converters {
    @TypeConverter fun fromStatus(s: AttendanceStatus): String = s.name
    @TypeConverter fun toStatus(s: String): AttendanceStatus = AttendanceStatus.valueOf(s)
    @TypeConverter fun fromGrade(g: LectureGrade): String = g.name
    @TypeConverter fun toGrade(s: String): LectureGrade = LectureGrade.valueOf(s)
}

@Database(
    entities = [
        ClassEntity::class, StudentEntity::class, TermEntity::class,
        SessionEntity::class, ScoreEntryEntity::class, AttendanceEntity::class,
        ScheduleSlotEntity::class, LectureEntity::class,
    ],
    version = 2,
    exportSchema = true,
    // نسخه‌ی ۲: برنامه‌ی هفتگی، تعداد جلسات ترم و نمره‌ی لکچر (داده‌های قبلی حفظ می‌شوند)
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun classDao(): ClassDao
    abstract fun studentDao(): StudentDao
    abstract fun termDao(): TermDao
    abstract fun sessionDao(): SessionDao
    abstract fun scoreDao(): ScoreDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun lectureDao(): LectureDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "zabanyar.db").build()
    }
}
