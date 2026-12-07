package com.zabanyar.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** خلاصه‌ی کلاس برای کارت صفحه‌ی اصلی. */
data class ClassSummary(
    val id: Long,
    val name: String,
    val description: String,
    val colorIndex: Int,
    val createdAt: Long,
    val studentCount: Int,
    val sessionCount: Int,
    val hasOpenSession: Boolean,
)

@Dao
interface ClassDao {
    @Query(
        """
        SELECT c.id, c.name, c.description, c.colorIndex, c.createdAt,
          (SELECT COUNT(*) FROM students s WHERE s.classId = c.id) AS studentCount,
          (SELECT COUNT(*) FROM sessions se WHERE se.classId = c.id) AS sessionCount,
          EXISTS(SELECT 1 FROM sessions se WHERE se.classId = c.id AND se.isLocked = 0) AS hasOpenSession
        FROM classes c ORDER BY c.createdAt DESC
        """
    )
    fun observeSummaries(): Flow<List<ClassSummary>>

    @Query("SELECT * FROM classes WHERE id = :id")
    fun observe(id: Long): Flow<ClassEntity?>

    @Query("SELECT * FROM classes WHERE id = :id")
    suspend fun get(id: Long): ClassEntity?

    @Query("SELECT * FROM classes")
    suspend fun all(): List<ClassEntity>

    @Insert suspend fun insert(entity: ClassEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(list: List<ClassEntity>)
    @Update suspend fun update(entity: ClassEntity)
    @Delete suspend fun delete(entity: ClassEntity)
    @Query("DELETE FROM classes") suspend fun clear()
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students WHERE classId = :classId ORDER BY name COLLATE NOCASE")
    fun observeByClass(classId: Long): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE classId = :classId ORDER BY name COLLATE NOCASE")
    suspend fun byClass(classId: Long): List<StudentEntity>

    @Query("SELECT * FROM students WHERE id = :id")
    fun observe(id: Long): Flow<StudentEntity?>

    @Query("SELECT COUNT(*) FROM students")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM students")
    suspend fun all(): List<StudentEntity>

    @Insert suspend fun insert(entity: StudentEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(list: List<StudentEntity>)
    @Update suspend fun update(entity: StudentEntity)
    @Delete suspend fun delete(entity: StudentEntity)
}

@Dao
interface TermDao {
    @Query("SELECT * FROM terms WHERE classId = :classId ORDER BY startedAt DESC")
    fun observeByClass(classId: Long): Flow<List<TermEntity>>

    @Query("SELECT * FROM terms WHERE classId = :classId AND isActive = 1 LIMIT 1")
    fun observeActive(classId: Long): Flow<TermEntity?>

    @Query("SELECT * FROM terms WHERE classId = :classId AND isActive = 1 LIMIT 1")
    suspend fun active(classId: Long): TermEntity?

    @Query("SELECT * FROM terms WHERE id = :id")
    suspend fun get(id: Long): TermEntity?

    @Query("SELECT * FROM terms WHERE id = :id")
    fun observe(id: Long): Flow<TermEntity?>

    @Query("SELECT COUNT(*) FROM terms WHERE classId = :classId")
    suspend fun countByClass(classId: Long): Int

    @Query("SELECT * FROM terms")
    suspend fun all(): List<TermEntity>

    @Insert suspend fun insert(entity: TermEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(list: List<TermEntity>)
    @Update suspend fun update(entity: TermEntity)
    @Delete suspend fun delete(entity: TermEntity)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions WHERE termId = :termId ORDER BY number")
    fun observeByTerm(termId: Long): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE termId = :termId ORDER BY number")
    suspend fun byTerm(termId: Long): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE classId = :classId ORDER BY startedAt")
    fun observeByClass(classId: Long): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE classId = :classId AND isLocked = 0 LIMIT 1")
    fun observeOpen(classId: Long): Flow<SessionEntity?>

    @Query("SELECT * FROM sessions WHERE classId = :classId AND isLocked = 0 LIMIT 1")
    suspend fun open(classId: Long): SessionEntity?

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun get(id: Long): SessionEntity?

    @Query("SELECT * FROM sessions WHERE id = :id")
    fun observe(id: Long): Flow<SessionEntity?>

    @Query("SELECT COALESCE(MAX(number), 0) FROM sessions WHERE termId = :termId")
    suspend fun maxNumber(termId: Long): Int

    @Query("SELECT COUNT(*) FROM sessions")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM sessions")
    suspend fun all(): List<SessionEntity>

    @Insert suspend fun insert(entity: SessionEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(list: List<SessionEntity>)
    @Update suspend fun update(entity: SessionEntity)
    @Delete suspend fun delete(entity: SessionEntity)
}

@Dao
interface ScoreDao {
    @Query("SELECT * FROM score_entries WHERE sessionId = :sessionId ORDER BY createdAt")
    fun observeBySession(sessionId: Long): Flow<List<ScoreEntryEntity>>

    @Query("SELECT * FROM score_entries WHERE sessionId = :sessionId ORDER BY createdAt")
    suspend fun bySession(sessionId: Long): List<ScoreEntryEntity>

    /** همه‌ی امتیازهای یک ترم (از طریق جلسات آن). */
    @Query(
        """SELECT e.* FROM score_entries e JOIN sessions s ON s.id = e.sessionId
           WHERE s.termId = :termId ORDER BY e.createdAt"""
    )
    fun observeByTerm(termId: Long): Flow<List<ScoreEntryEntity>>

    @Query(
        """SELECT e.* FROM score_entries e JOIN sessions s ON s.id = e.sessionId
           WHERE s.termId = :termId ORDER BY e.createdAt"""
    )
    suspend fun byTerm(termId: Long): List<ScoreEntryEntity>

    @Query("SELECT * FROM score_entries WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun observeByStudent(studentId: Long): Flow<List<ScoreEntryEntity>>

    @Query("SELECT * FROM score_entries WHERE sessionId = :sessionId ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun lastInSession(sessionId: Long): ScoreEntryEntity?

    @Query("SELECT * FROM score_entries")
    suspend fun all(): List<ScoreEntryEntity>

    @Insert suspend fun insert(entity: ScoreEntryEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(list: List<ScoreEntryEntity>)
    @Delete suspend fun delete(entity: ScoreEntryEntity)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance WHERE sessionId = :sessionId")
    fun observeBySession(sessionId: Long): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE sessionId = :sessionId")
    suspend fun bySession(sessionId: Long): List<AttendanceEntity>

    @Query(
        """SELECT a.* FROM attendance a JOIN sessions s ON s.id = a.sessionId
           WHERE s.termId = :termId"""
    )
    fun observeByTerm(termId: Long): Flow<List<AttendanceEntity>>

    @Query(
        """SELECT a.* FROM attendance a JOIN sessions s ON s.id = a.sessionId
           WHERE s.termId = :termId"""
    )
    suspend fun byTerm(termId: Long): List<AttendanceEntity>

    @Query("SELECT * FROM attendance WHERE studentId = :studentId")
    fun observeByStudent(studentId: Long): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance")
    suspend fun all(): List<AttendanceEntity>

    @Upsert suspend fun upsert(entity: AttendanceEntity)
    @Upsert suspend fun upsertAll(list: List<AttendanceEntity>)
}
