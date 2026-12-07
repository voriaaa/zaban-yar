package com.zabanyar.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zabanyar.app.data.db.AppDatabase
import com.zabanyar.app.data.db.LectureEntity
import com.zabanyar.app.data.db.LectureGrade
import com.zabanyar.app.data.db.ScheduleSlotEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/**
 * اطمینان از این‌که کاربرانی که نسخه‌ی قبلی (دیتابیس ۱) را نصب کرده‌اند،
 * پس از به‌روزرسانی داده‌هایشان را از دست نمی‌دهند.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class MigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test fun migrate1To2KeepsData() = runBlocking {
        val name = "migration-test.db"
        context.deleteDatabase(name)
        // ساخت دیتابیس نسخه‌ی ۱ دقیقاً از روی شِمای خروجی Room
        val schema = Json.parseToJsonElement(File("schemas/com.zabanyar.app.data.db.AppDatabase/1.json").readText())
            .jsonObject["database"]!!.jsonObject
        val old = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).apply { parentFile?.mkdirs() }, null)
        schema["entities"]!!.jsonArray.forEach { e ->
            val o = e.jsonObject
            val table = o["tableName"]!!.jsonPrimitive.content
            old.execSQL(o["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            o["indices"]?.jsonArray?.forEach { i -> old.execSQL(i.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table)) }
        }
        schema["setupQueries"]!!.jsonArray.forEach { old.execSQL(it.jsonPrimitive.content) }
        old.execSQL("INSERT INTO classes (id, name, description, colorIndex, createdAt) VALUES (7, 'Evolve 5C', 'قدیمی', 1, 1000)")
        old.execSQL("INSERT INTO students (id, classId, name, note, createdAt) VALUES (3, 7, 'سارا', '', 1000)")
        old.execSQL("INSERT INTO terms (id, classId, name, startedAt, endedAt, isActive) VALUES (5, 7, 'ترم ۱', 1000, NULL, 1)")
        old.version = 1
        old.close()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries().build()
        val cls = db.classDao().get(7)!!
        assertEquals("Evolve 5C", cls.name)
        assertEquals(0, cls.plannedSessions)
        assertEquals("سارا", db.studentDao().all().single().name)
        // جدول‌های تازه کار می‌کنند
        db.scheduleDao().insertAll(listOf(ScheduleSlotEntity(classId = 7, dayOfWeek = 0, startMinute = 1020, durationMinutes = 90)))
        db.lectureDao().upsert(LectureEntity(5, 3, LectureGrade.A_PLUS, "My hobby"))
        assertEquals(1, db.scheduleDao().observeByClass(7).first().size)
        assertEquals(LectureGrade.A_PLUS, db.lectureDao().observeByTerm(5).first().single().grade)
        db.close()
    }
}
