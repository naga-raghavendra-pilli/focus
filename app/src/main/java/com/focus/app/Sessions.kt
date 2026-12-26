package com.focus.app

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import java.time.LocalDate
import java.time.ZoneId

@Entity(tableName = "study_sessions")
data class StudySession(
    /** When it started; the same session saved twice stays one row. */
    @PrimaryKey val id: Long,
    val endedAtMs: Long,
    val plannedMs: Long,
    val studiedMs: Long,
    val completed: Boolean,
)

@Dao
interface StudySessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun save(session: StudySession)

    @Query("SELECT COALESCE(SUM(studiedMs), 0) FROM study_sessions WHERE endedAtMs >= :fromMs")
    fun studiedSince(fromMs: Long): Long
}

@Database(entities = [StudySession::class], version = 1, exportSchema = false)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun sessions(): StudySessionDao

    /** Call off the main thread. */
    fun studiedTodayMs(): Long = sessions().studiedSince(
        LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
    )

    companion object {
        @Volatile private var instance: FocusDatabase? = null

        fun get(context: Context): FocusDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, FocusDatabase::class.java, "focus.db",
            ).build().also { instance = it }
        }
    }
}
