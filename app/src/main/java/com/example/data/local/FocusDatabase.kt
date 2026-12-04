package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.util.CrashReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

@Database(entities = [FocusSessionEntity::class], version = 1, exportSchema = false)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun focusSessionDao(): FocusSessionDao

    companion object {
        @Volatile
        private var INSTANCE: FocusDatabase? = null

        fun getInstance(context: Context): FocusDatabase {
            val appContext = context.applicationContext
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    appContext,
                    FocusDatabase::class.java,
                    "focus_v1_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    INSTANCE?.let { database ->
                                        seedInitialData(database.focusSessionDao())
                                    }
                                } catch (t: Throwable) {
                                    CrashReporter.logNonFatal(
                                        appContext,
                                        "Room seedInitialData failed",
                                        t
                                    )
                                }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private suspend fun seedInitialData(dao: FocusSessionDao) {
            if (dao.getSessionCount() > 0) return

            val todayDayIndex = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1)
                .coerceIn(0, 6)

            // Seed This Week (weekOffset = 0) matching the reference UI visual proportions
            // Today gets 150m (2h 30m, 63% of 4h goal) and 12 distractions
            val thisWeekFocus = listOf(110, 135, 165, 185, 200, 175, 145)
            val thisWeekWasted = listOf(45, 65, 45, 78, 60, 62, 42)
            val thisWeekDistractions = listOf(3, 4, 2, 3, 2, 1, 12)

            val thisWeekSeeds = (0..6).map { day ->
                val isToday = day == todayDayIndex
                FocusSessionEntity(
                    subject = when (day % 3) {
                        0 -> "Physics"
                        1 -> "Math"
                        else -> "Chemistry"
                    },
                    focusMinutes = if (isToday) 150 else thisWeekFocus[day],
                    wastedMinutes = if (isToday) 50 else thisWeekWasted[day],
                    distractionCount = if (isToday) 12 else thisWeekDistractions[day],
                    dayIndex = day,
                    weekOffset = 0,
                    isToday = isToday
                )
            }

            // Seed Last Week (weekOffset = -1) for the Report week dropdown
            val lastWeekFocus = listOf(80, 95, 115, 165, 120, 105, 90)
            val lastWeekWasted = listOf(75, 85, 65, 55, 80, 70, 60)
            val lastWeekSeeds = (0..6).map { day ->
                FocusSessionEntity(
                    subject = "Physics",
                    focusMinutes = lastWeekFocus[day],
                    wastedMinutes = lastWeekWasted[day],
                    distractionCount = 5,
                    dayIndex = day,
                    weekOffset = -1,
                    isToday = false
                )
            }

            dao.insertAll(thisWeekSeeds + lastWeekSeeds)
        }
    }
}
