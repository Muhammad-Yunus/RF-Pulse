package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [DriveTestLogEntity::class], version = 2, exportSchema = false)
abstract class RfPulseDatabase : RoomDatabase() {
  abstract fun driveTestDao(): DriveTestDao

  companion object {
    @Volatile private var instance: RfPulseDatabase? = null

    fun getInstance(context: Context): RfPulseDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                RfPulseDatabase::class.java,
                "rf_pulse_drive_test.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { instance = it }
        }
    }
  }
}
