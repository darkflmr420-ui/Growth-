package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        TrackingYearEntity::class,
        HabitEntity::class,
        HabitVersionEntity::class,
        DailyEntryEntity::class,
        DailyTaskEntity::class,
        DailyNoteEntity::class,
        MoodEntryEntity::class,
        JournalEntryEntity::class,
        SkillEntity::class,
        SkillMilestoneEntity::class,
        PracticeSessionEntity::class,
        ReminderEntity::class,
        AchievementEntity::class,
        QuoteBookmarkEntity::class,
        SyncMetadataEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ElevateDatabase : RoomDatabase() {
    abstract fun elevateDao(): ElevateDao

    companion object {
        @Volatile
        private var INSTANCE: ElevateDatabase? = null

        fun getInstance(context: Context): ElevateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ElevateDatabase::class.java,
                    "elevate_2027.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
