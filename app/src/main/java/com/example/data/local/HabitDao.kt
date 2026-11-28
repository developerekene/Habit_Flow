package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
  @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY sortOrder ASC, id ASC")
  fun observeActiveHabits(): Flow<List<HabitEntity>>

  @Query("SELECT * FROM habits ORDER BY archived ASC, sortOrder ASC, id ASC")
  fun observeAllHabits(): Flow<List<HabitEntity>>

  @Query("SELECT * FROM habits WHERE archived = 0 AND reminderEnabled = 1")
  suspend fun getHabitsWithReminders(): List<HabitEntity>

  @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
  suspend fun getHabitById(id: Long): HabitEntity?

  @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
  fun observeHabitById(id: Long): Flow<HabitEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHabit(habit: HabitEntity): Long

  @Update
  suspend fun updateHabit(habit: HabitEntity)

  @Query("DELETE FROM habits WHERE id = :id")
  suspend fun deleteHabitById(id: Long)

  @Query("UPDATE habits SET archived = :archived WHERE id = :id")
  suspend fun setHabitArchived(id: Long, archived: Boolean)

  @Query("SELECT * FROM habit_logs ORDER BY dayKey DESC")
  fun observeAllLogs(): Flow<List<HabitLogEntity>>

  @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY dayKey DESC")
  fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

  @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dayKey = :dayKey LIMIT 1")
  suspend fun getLog(habitId: Long, dayKey: Int): HabitLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLog(log: HabitLogEntity): Long

  @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dayKey = :dayKey")
  suspend fun deleteLog(habitId: Long, dayKey: Int)

  @Query("SELECT * FROM milestones")
  fun observeUnlockedMilestones(): Flow<List<MilestoneEntity>>

  @Query("SELECT * FROM milestones")
  suspend fun getUnlockedMilestonesOnce(): List<MilestoneEntity>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertMilestones(milestones: List<MilestoneEntity>)

  @Query("DELETE FROM habits")
  suspend fun deleteAllHabits()

  @Query("DELETE FROM habit_logs")
  suspend fun deleteAllLogs()

  @Query("DELETE FROM milestones")
  suspend fun deleteAllMilestones()
}
