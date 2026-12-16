package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DriveTestDao {
  @Query("SELECT COUNT(*) FROM drive_test_logs")
  fun observeLogCount(): Flow<Int>

  @Query("SELECT * FROM drive_test_logs ORDER BY id ASC")
  suspend fun getAllLogs(): List<DriveTestLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLogs(logs: List<DriveTestLogEntity>)

  @Query("DELETE FROM drive_test_logs")
  suspend fun clearLogs()
}
