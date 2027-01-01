package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tagline: String = "",
    val accentColorKey: String = "cyan",
    val avatarKey: String = "priyansh",
    val targetYear: Int = 2027,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tracking_years",
    indices = [Index(value = ["profileId", "year"], unique = true)]
)
data class TrackingYearEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val year: Int,
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habits",
    indices = [Index(value = ["profileId"])]
)
data class HabitEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val name: String,
    val description: String = "",
    val category: String = "General",
    val type: String = "YES_NO",          // HabitType.name
    val unit: String = "",
    val targetValue: Double = 1.0,
    val secondaryTarget: Double? = null,  // e.g., Study max 180 min
    val isLowerBetter: Boolean = false,   // e.g., Screen time <= 5 hrs
    val iconKey: String = "check",
    val colorKey: String = "cyan",
    val weekdaysMask: Int = 127,          // bits 0..6 = Mon..Sun
    val reminderTime: String? = null,     // HH:mm
    val startDate: String = "2027-01-01",
    val endDate: String? = null,
    val status: String = "ACTIVE",        // HabitLifecycleStatus.name
    val isFavorite: Boolean = false,
    val sortOrder: Int = 0,
    val trackingYear: Int = 2027,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val revision: Int = 1,
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "habit_versions",
    indices = [Index(value = ["habitId", "effectiveFromDate"]), Index(value = ["profileId"])]
)
data class HabitVersionEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val profileId: String,
    val effectiveFromDate: String,
    val effectiveToDate: String? = null,
    val name: String,
    val targetValue: Double,
    val unit: String,
    val weekdaysMask: Int,
    val status: String,
    val createdAt: Long = System.currentTimeMillis(),
    val revision: Int = 1,
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "daily_entries",
    indices = [
        Index(value = ["profileId", "habitId", "date"], unique = true),
        Index(value = ["profileId", "trackingYear", "date"])
    ]
)
data class DailyEntryEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val habitId: String,
    val trackingYear: Int,
    val date: String,                     // YYYY-MM-DD
    val status: String,                   // DailyHabitStatus.name
    val value: Double? = null,
    val targetOverride: Double? = null,
    val unitOverride: String? = null,
    val note: String = "",
    val replacementTitle: String = "",
    val sessionCount: Int = 0,
    val extraMeta: String = "",           // optional structured metadata
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val revision: Int = 1,
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "daily_tasks",
    indices = [Index(value = ["profileId", "date"])]
)
data class DailyTaskEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val trackingYear: Int,
    val date: String,
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val priority: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "daily_notes",
    indices = [Index(value = ["profileId", "date"], unique = true)]
)
data class DailyNoteEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val trackingYear: Int,
    val date: String,
    val note: String = "",
    val studyExcludedScreenHours: Double = 0.0,
    val sleepBedtime: String = "",
    val sleepWakeTime: String = "",
    val nutritionAddedSugar: String = "",
    val nutritionSugaryDrinks: Int = 0,
    val nutritionProcessedFoods: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "mood_entries",
    indices = [Index(value = ["profileId", "date"], unique = true)]
)
data class MoodEntryEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val trackingYear: Int,
    val date: String,
    val mood: String,                     // MoodType.name
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "journal_entries",
    indices = [Index(value = ["profileId", "date"], unique = true)]
)
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val trackingYear: Int,
    val date: String,
    val wentWell: String = "",
    val couldImprove: String = "",
    val learned: String = "",
    val gratefulFor: String = "",
    val tomorrowFocus: String = "",
    val freeformText: String = "",
    val isPrivacyHidden: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "skills",
    indices = [Index(value = ["profileId"])]
)
data class SkillEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val name: String,
    val description: String = "",
    val startingProficiency: String = "Beginner",
    val goal: String = "",
    val resources: String = "",
    val targetYear: Int = 2027,
    val finalAssessment: String = "",
    val colorKey: String = "cyan",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "skill_milestones",
    indices = [Index(value = ["skillId"]), Index(value = ["profileId"])]
)
data class SkillMilestoneEntity(
    @PrimaryKey val id: String,
    val skillId: String,
    val profileId: String,
    val title: String,
    val monthIndex: Int,                  // 1..12
    val description: String = "",
    val practicedNote: String = "",
    val projectNote: String = "",
    val capabilityNote: String = "",
    val isCompleted: Boolean = false,
    val completedDate: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "practice_sessions",
    indices = [Index(value = ["profileId", "module", "date"])]
)
data class PracticeSessionEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val module: String,                   // PracticeModule.name
    val referenceId: String? = null,      // optional skillId or habitId
    val trackingYear: Int,
    val date: String,
    val durationMinutes: Int = 0,
    val distanceKm: Double = 0.0,
    val subjectOrSkill: String = "",
    val subCategory: String = "",         // Speaking, Listening, Reading, Writing, Fluency, etc.
    val notes: String = "",
    val vocabularyAdded: String = "",
    val expressionsLearned: String = "",
    val confidenceRating: Int? = null,    // 1..5
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "reminders",
    indices = [Index(value = ["profileId", "type"], unique = true)]
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val type: String,                     // ReminderType.name
    val title: String,
    val hour: Int,
    val minute: Int,
    val weekdaysMask: Int = 127,
    val isEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "achievements",
    indices = [Index(value = ["profileId", "code"], unique = true)]
)
data class AchievementEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val code: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val isUnlocked: Boolean = false,
    val unlockedDate: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quote_bookmarks",
    indices = [Index(value = ["profileId", "quoteId"], unique = true)]
)
data class QuoteBookmarkEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val quoteId: String,
    val dateShown: String,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val profileId: String,
    val lastSyncedAt: Long? = null,
    val pendingCount: Int = 0,
    val syncStatus: String = "LOCAL_ONLY",
    val lastMessage: String = "Offline-first Room storage active"
)
