package kz.dosym.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY COALESCE(timeMillis, createdAt) ASC")
    fun observeAll(): Flow<List<Reminder>>

    /** Unfinished reminders still in the future — used to re-arm alarms after a reboot. */
    @Query("SELECT * FROM reminders WHERE done = 0 AND timeMillis IS NOT NULL AND timeMillis > :now")
    suspend fun pendingWithTime(now: Long): List<Reminder>

    /** Loose title match so the agent can cancel "хлеб" when the row says "Купить хлеб". */
    @Query("SELECT * FROM reminders WHERE done = 0 AND title LIKE '%' || :title || '%' LIMIT 1")
    suspend fun findByTitle(title: String): Reminder?

    @Insert
    suspend fun insert(reminder: Reminder): Long

    @Update
    suspend fun update(reminder: Reminder)

    @Delete
    suspend fun delete(reminder: Reminder)
}
