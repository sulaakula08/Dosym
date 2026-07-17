package kz.dosym.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val timeMillis: Long?,        // null = no specific time
    val recurrence: String = "none",
    val type: String = "reminder",
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
