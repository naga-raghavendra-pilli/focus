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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.focus.core.PassRules
import com.focus.core.PassUse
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

@Entity(tableName = "passes")
data class PassSession(
    @PrimaryKey val id: Long,
    val packageName: String,
    val endedAtMs: Long,
    val plannedMs: Long,
    val usedMs: Long,
)

@Dao
interface PassSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun save(session: PassSession)

    @Query("SELECT * FROM passes WHERE endedAtMs > :fromMs")
    fun endedAfter(fromMs: Long): List<PassSession>
}

@Database(entities = [StudySession::class, PassSession::class], version = 2, exportSchema = false)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun sessions(): StudySessionDao
    abstract fun passes(): PassSessionDao

    /** Call off the main thread. */
    fun studiedTodayMs(): Long = sessions().studiedSince(midnight(LocalDate.now()))

    /** Call off the main thread. */
    fun passUsedTodayMs(): Long {
        val today = LocalDate.now()
        val start = midnight(today)
        val uses = passes().endedAfter(start).map { PassUse(it.endedAtMs, it.usedMs) }
        return PassRules.usedWithin(uses, start, midnight(today.plusDays(1)))
    }

    private fun midnight(day: LocalDate): Long =
        day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    companion object {
        @Volatile private var instance: FocusDatabase? = null

        private val addPasses = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `passes` (`id` INTEGER NOT NULL, " +
                        "`packageName` TEXT NOT NULL, `endedAtMs` INTEGER NOT NULL, " +
                        "`plannedMs` INTEGER NOT NULL, `usedMs` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
            }
        }

        /** For tests. */
        internal fun close() = synchronized(this) {
            instance?.close()
            instance = null
        }

        fun get(context: Context): FocusDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, FocusDatabase::class.java, "focus.db",
            ).addMigrations(addPasses).build().also { instance = it }
        }
    }
}
