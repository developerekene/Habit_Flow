package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val description: String = "",
  val iconKey: String = "check",
  val colorHex: Long = 0xFF2D6A4FL,
  val goalType: String = "DAILY", // "DAILY" or "WEEKLY"
  val targetCount: Int = 1,
  val scheduledDaysMask: Int = ALL_DAYS_MASK, // bit 0=Sun .. bit 6=Sat
  val reminderEnabled: Boolean = false,
  val reminderHour: Int = 8,
  val reminderMinute: Int = 0,
  val createdDayKey: Int,
  val archived: Boolean = false,
  val sortOrder: Int = 0,
) {
  companion object {
    const val ALL_DAYS_MASK = 0b1111111 // 127
  }
}

@Entity(
  tableName = "habit_logs",
  foreignKeys =
    [
      ForeignKey(
        entity = HabitEntity::class,
        parentColumns = ["id"],
        childColumns = ["habitId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index(value = ["habitId", "dayKey"], unique = true), Index(value = ["dayKey"])],
)
data class HabitLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val habitId: Long,
  val dayKey: Int,
  val completedCount: Int = 0,
  val status: String = "NONE", // "COMPLETED", "PARTIAL", "MISSED", "SKIPPED", "NONE"
  val note: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "milestones")
data class MilestoneEntity(
  @PrimaryKey val key: String,
  val unlockedAtMillis: Long,
)
