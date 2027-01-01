package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ElevateDao {
    // Profiles
    @Query("SELECT * FROM profiles ORDER BY createdAt ASC")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY createdAt ASC")
    suspend fun getProfilesOnce(): List<ProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    // Tracking Years
    @Query("SELECT * FROM tracking_years WHERE profileId = :profileId ORDER BY year ASC")
    fun observeTrackingYears(profileId: String): Flow<List<TrackingYearEntity>>

    @Query("SELECT * FROM tracking_years WHERE profileId = :profileId ORDER BY year ASC")
    suspend fun getTrackingYearsOnce(profileId: String): List<TrackingYearEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackingYear(year: TrackingYearEntity)

    // Habits & Versions
    @Query("SELECT * FROM habits WHERE profileId = :profileId ORDER BY sortOrder ASC, createdAt ASC")
    fun observeHabits(profileId: String): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE profileId = :profileId ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getHabitsOnce(profileId: String): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabits(habits: List<HabitEntity>)

    @Query("DELETE FROM habits WHERE id = :habitId AND profileId = :profileId")
    suspend fun deleteHabit(habitId: String, profileId: String)

    @Query("SELECT * FROM habit_versions WHERE profileId = :profileId ORDER BY effectiveFromDate ASC")
    fun observeHabitVersions(profileId: String): Flow<List<HabitVersionEntity>>

    @Query("SELECT * FROM habit_versions WHERE profileId = :profileId ORDER BY effectiveFromDate ASC")
    suspend fun getHabitVersionsOnce(profileId: String): List<HabitVersionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitVersion(version: HabitVersionEntity)

    @Query("DELETE FROM habit_versions WHERE habitId = :habitId AND profileId = :profileId")
    suspend fun deleteVersionsForHabit(habitId: String, profileId: String)

    // Daily Entries
    @Query("SELECT * FROM daily_entries WHERE profileId = :profileId ORDER BY date ASC")
    fun observeAllEntries(profileId: String): Flow<List<DailyEntryEntity>>

    @Query("SELECT * FROM daily_entries WHERE profileId = :profileId AND trackingYear = :year ORDER BY date ASC")
    fun observeEntriesForYear(profileId: String, year: Int): Flow<List<DailyEntryEntity>>

    @Query("SELECT * FROM daily_entries WHERE profileId = :profileId AND date = :date")
    fun observeEntriesForDate(profileId: String, date: String): Flow<List<DailyEntryEntity>>

    @Query("SELECT * FROM daily_entries WHERE profileId = :profileId AND habitId = :habitId AND date = :date LIMIT 1")
    suspend fun getEntry(profileId: String, habitId: String, date: String): DailyEntryEntity?

    @Query("SELECT * FROM daily_entries WHERE profileId = :profileId ORDER BY date ASC")
    suspend fun getAllEntriesOnce(profileId: String): List<DailyEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyEntry(entry: DailyEntryEntity)

    @Query("DELETE FROM daily_entries WHERE id = :entryId AND profileId = :profileId")
    suspend fun deleteDailyEntry(entryId: String, profileId: String)

    @Query("DELETE FROM daily_entries WHERE habitId = :habitId AND profileId = :profileId")
    suspend fun deleteEntriesForHabit(habitId: String, profileId: String)

    // Daily Tasks
    @Query("SELECT * FROM daily_tasks WHERE profileId = :profileId ORDER BY date DESC, isCompleted ASC, priority DESC")
    fun observeAllTasks(profileId: String): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks WHERE profileId = :profileId")
    suspend fun getAllTasksOnce(profileId: String): List<DailyTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: DailyTaskEntity)

    @Query("DELETE FROM daily_tasks WHERE id = :taskId AND profileId = :profileId")
    suspend fun deleteTask(taskId: String, profileId: String)

    // Daily Notes
    @Query("SELECT * FROM daily_notes WHERE profileId = :profileId ORDER BY date DESC")
    fun observeDailyNotes(profileId: String): Flow<List<DailyNoteEntity>>

    @Query("SELECT * FROM daily_notes WHERE profileId = :profileId")
    suspend fun getDailyNotesOnce(profileId: String): List<DailyNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyNote(note: DailyNoteEntity)

    // Mood Entries
    @Query("SELECT * FROM mood_entries WHERE profileId = :profileId ORDER BY date DESC")
    fun observeMoods(profileId: String): Flow<List<MoodEntryEntity>>

    @Query("SELECT * FROM mood_entries WHERE profileId = :profileId")
    suspend fun getMoodsOnce(profileId: String): List<MoodEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMood(mood: MoodEntryEntity)

    @Query("DELETE FROM mood_entries WHERE id = :moodId AND profileId = :profileId")
    suspend fun deleteMood(moodId: String, profileId: String)

    // Journal Entries
    @Query("SELECT * FROM journal_entries WHERE profileId = :profileId ORDER BY date DESC")
    fun observeJournalEntries(profileId: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE profileId = :profileId")
    suspend fun getJournalEntriesOnce(profileId: String): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :entryId AND profileId = :profileId")
    suspend fun deleteJournalEntry(entryId: String, profileId: String)

    // Skills & Milestones
    @Query("SELECT * FROM skills WHERE profileId = :profileId ORDER BY createdAt ASC")
    fun observeSkills(profileId: String): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills WHERE profileId = :profileId")
    suspend fun getSkillsOnce(profileId: String): List<SkillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkill(skill: SkillEntity)

    @Query("DELETE FROM skills WHERE id = :skillId AND profileId = :profileId")
    suspend fun deleteSkill(skillId: String, profileId: String)

    @Query("SELECT * FROM skill_milestones WHERE profileId = :profileId ORDER BY monthIndex ASC, createdAt ASC")
    fun observeSkillMilestones(profileId: String): Flow<List<SkillMilestoneEntity>>

    @Query("SELECT * FROM skill_milestones WHERE profileId = :profileId")
    suspend fun getSkillMilestonesOnce(profileId: String): List<SkillMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkillMilestone(milestone: SkillMilestoneEntity)

    @Query("DELETE FROM skill_milestones WHERE id = :id AND profileId = :profileId")
    suspend fun deleteSkillMilestone(id: String, profileId: String)

    @Query("DELETE FROM skill_milestones WHERE skillId = :skillId AND profileId = :profileId")
    suspend fun deleteMilestonesForSkill(skillId: String, profileId: String)

    // Practice Sessions
    @Query("SELECT * FROM practice_sessions WHERE profileId = :profileId ORDER BY date DESC, createdAt DESC")
    fun observePracticeSessions(profileId: String): Flow<List<PracticeSessionEntity>>

    @Query("SELECT * FROM practice_sessions WHERE profileId = :profileId")
    suspend fun getPracticeSessionsOnce(profileId: String): List<PracticeSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPracticeSession(session: PracticeSessionEntity)

    @Query("DELETE FROM practice_sessions WHERE id = :id AND profileId = :profileId")
    suspend fun deletePracticeSession(id: String, profileId: String)

    // Reminders
    @Query("SELECT * FROM reminders WHERE profileId = :profileId ORDER BY hour ASC, minute ASC")
    fun observeReminders(profileId: String): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE profileId = :profileId")
    suspend fun getRemindersOnce(profileId: String): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminders(reminders: List<ReminderEntity>)

    // Achievements
    @Query("SELECT * FROM achievements WHERE profileId = :profileId ORDER BY isUnlocked DESC, code ASC")
    fun observeAchievements(profileId: String): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements WHERE profileId = :profileId")
    suspend fun getAchievementsOnce(profileId: String): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(achievement: AchievementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(achievements: List<AchievementEntity>)

    // Quotes
    @Query("SELECT * FROM quote_bookmarks WHERE profileId = :profileId ORDER BY dateShown DESC")
    fun observeQuoteBookmarks(profileId: String): Flow<List<QuoteBookmarkEntity>>

    @Query("SELECT * FROM quote_bookmarks WHERE profileId = :profileId")
    suspend fun getQuoteBookmarksOnce(profileId: String): List<QuoteBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuoteBookmark(bookmark: QuoteBookmarkEntity)

    // Sync Metadata
    @Query("SELECT * FROM sync_metadata WHERE profileId = :profileId LIMIT 1")
    fun observeSyncMetadata(profileId: String): Flow<SyncMetadataEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncMetadata(metadata: SyncMetadataEntity)

    // Pending count helper
    @Query(
        """
        SELECT 
          (SELECT COUNT(*) FROM habits WHERE profileId = :profileId AND pendingSync = 1) +
          (SELECT COUNT(*) FROM daily_entries WHERE profileId = :profileId AND pendingSync = 1) +
          (SELECT COUNT(*) FROM daily_tasks WHERE profileId = :profileId AND pendingSync = 1) +
          (SELECT COUNT(*) FROM mood_entries WHERE profileId = :profileId AND pendingSync = 1) +
          (SELECT COUNT(*) FROM journal_entries WHERE profileId = :profileId AND pendingSync = 1) +
          (SELECT COUNT(*) FROM skills WHERE profileId = :profileId AND pendingSync = 1) +
          (SELECT COUNT(*) FROM practice_sessions WHERE profileId = :profileId AND pendingSync = 1)
        """
    )
    fun observePendingSyncCount(profileId: String): Flow<Int>

    // Delete all data for one profile (strict separation!)
    @Query("DELETE FROM habits WHERE profileId = :profileId")
    suspend fun clearHabitsForProfile(profileId: String)

    @Query("DELETE FROM habit_versions WHERE profileId = :profileId")
    suspend fun clearHabitVersionsForProfile(profileId: String)

    @Query("DELETE FROM daily_entries WHERE profileId = :profileId")
    suspend fun clearEntriesForProfile(profileId: String)

    @Query("DELETE FROM daily_tasks WHERE profileId = :profileId")
    suspend fun clearTasksForProfile(profileId: String)

    @Query("DELETE FROM daily_notes WHERE profileId = :profileId")
    suspend fun clearNotesForProfile(profileId: String)

    @Query("DELETE FROM mood_entries WHERE profileId = :profileId")
    suspend fun clearMoodsForProfile(profileId: String)

    @Query("DELETE FROM journal_entries WHERE profileId = :profileId")
    suspend fun clearJournalForProfile(profileId: String)

    @Query("DELETE FROM skills WHERE profileId = :profileId")
    suspend fun clearSkillsForProfile(profileId: String)

    @Query("DELETE FROM skill_milestones WHERE profileId = :profileId")
    suspend fun clearMilestonesForProfile(profileId: String)

    @Query("DELETE FROM practice_sessions WHERE profileId = :profileId")
    suspend fun clearSessionsForProfile(profileId: String)

    @Query("DELETE FROM reminders WHERE profileId = :profileId")
    suspend fun clearRemindersForProfile(profileId: String)

    @Query("DELETE FROM achievements WHERE profileId = :profileId")
    suspend fun clearAchievementsForProfile(profileId: String)

    @Query("DELETE FROM quote_bookmarks WHERE profileId = :profileId")
    suspend fun clearQuotesForProfile(profileId: String)

    @Query("DELETE FROM tracking_years WHERE profileId = :profileId")
    suspend fun clearTrackingYearsForProfile(profileId: String)

    @Query("DELETE FROM profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: String)
}
