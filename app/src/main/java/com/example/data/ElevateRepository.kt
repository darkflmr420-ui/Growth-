package com.example.data

import com.example.data.local.AchievementEntity
import com.example.data.local.DailyEntryEntity
import com.example.data.local.DailyNoteEntity
import com.example.data.local.DailyTaskEntity
import com.example.data.local.ElevateDao
import com.example.data.local.HabitEntity
import com.example.data.local.HabitVersionEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.local.PracticeSessionEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.QuoteBookmarkEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SkillEntity
import com.example.data.local.SkillMilestoneEntity
import com.example.data.local.SyncMetadataEntity
import com.example.data.local.TrackingYearEntity
import com.example.data.model.DailyHabitStatus
import com.example.data.model.EditScope
import com.example.data.model.HabitLifecycleStatus
import com.example.domain.BackupExportManager
import com.example.domain.CompletionStats
import com.example.domain.DateUtil
import com.example.domain.HabitCalculator
import com.example.domain.SeedData
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class ProfileComparisonData(
    val profile: ProfileEntity,
    val dailyStats: CompletionStats,
    val yearlyStats: CompletionStats,
    val bestStreak: Int = 0,
    val topCurrentStreak: Int = 0,
    val studyMinutes: Int = 0,
    val walkingKm: Double = 0.0,
    val workoutMinutes: Int = 0,
    val englishMinutes: Int = 0,
    val milestonesCompleted: Int = 0,
    val skillsCount: Int = 0,
    val journalCount: Int = 0,
    val achievementsUnlocked: Int = 0,
    val achievementsTotal: Int = 0,
    val isImportedSnapshot: Boolean = false
)

class ElevateRepository(private val dao: ElevateDao) {

    fun observeProfiles(): Flow<List<ProfileEntity>> = dao.observeProfiles()
    fun observeTrackingYears(profileId: String): Flow<List<TrackingYearEntity>> =
        dao.observeTrackingYears(profileId)
    fun observeHabits(profileId: String): Flow<List<HabitEntity>> = dao.observeHabits(profileId)
    fun observeHabitVersions(profileId: String): Flow<List<HabitVersionEntity>> =
        dao.observeHabitVersions(profileId)
    fun observeAllEntries(profileId: String): Flow<List<DailyEntryEntity>> =
        dao.observeAllEntries(profileId)
    fun observeAllTasks(profileId: String): Flow<List<DailyTaskEntity>> =
        dao.observeAllTasks(profileId)
    fun observeDailyNotes(profileId: String): Flow<List<DailyNoteEntity>> =
        dao.observeDailyNotes(profileId)
    fun observeMoods(profileId: String): Flow<List<MoodEntryEntity>> =
        dao.observeMoods(profileId)
    fun observeJournalEntries(profileId: String): Flow<List<JournalEntryEntity>> =
        dao.observeJournalEntries(profileId)
    fun observeSkills(profileId: String): Flow<List<SkillEntity>> = dao.observeSkills(profileId)
    fun observeSkillMilestones(profileId: String): Flow<List<SkillMilestoneEntity>> =
        dao.observeSkillMilestones(profileId)
    fun observePracticeSessions(profileId: String): Flow<List<PracticeSessionEntity>> =
        dao.observePracticeSessions(profileId)
    fun observeReminders(profileId: String): Flow<List<ReminderEntity>> =
        dao.observeReminders(profileId)
    fun observeAchievements(profileId: String): Flow<List<AchievementEntity>> =
        dao.observeAchievements(profileId)
    fun observeQuoteBookmarks(profileId: String): Flow<List<QuoteBookmarkEntity>> =
        dao.observeQuoteBookmarks(profileId)
    fun observePendingSyncCount(profileId: String): Flow<Int> =
        dao.observePendingSyncCount(profileId)
    fun observeSyncMetadata(profileId: String): Flow<SyncMetadataEntity?> =
        dao.observeSyncMetadata(profileId)

    suspend fun getProfileProgressSummary(
        profile: ProfileEntity,
        year: Int
    ): Pair<com.example.domain.CompletionStats, com.example.domain.CompletionStats> {
        val habits = dao.getHabitsOnce(profile.id).filter { it.trackingYear == year }
        val versions = dao.getHabitVersionsOnce(profile.id)
        val entries = dao.getAllEntriesOnce(profile.id).filter { it.trackingYear == year }
        val today = DateUtil.defaultDateForYear(year)
        val realToday = DateUtil.todayIso()
        val entryMap = entries.associateBy { it.habitId to it.date }
        val daily = HabitCalculator.computeStatsForDate(habits, versions, entryMap, today, realToday)
        val yearly = HabitCalculator.computeStatsForDates(habits, versions, entries, DateUtil.datesInYear(year), realToday)
        return daily to yearly
    }

    /** Ensures PRIYANSH and PARAMJEET profiles and their 2027 starter habits exist independently. */
    suspend fun ensureSeeded() {
        val existingProfiles = dao.getProfilesOnce()
        if (existingProfiles.isEmpty()) {
            SeedData.initialProfiles().forEach { profile ->
                dao.upsertProfile(profile)
                seedProfileStarterData(profile.id, 2027)
            }
        } else {
            existingProfiles.forEach { profile ->
                if (dao.getTrackingYearsOnce(profile.id).isEmpty()) {
                    dao.upsertTrackingYear(SeedData.initialTrackingYear(profile.id, 2027))
                }
                if (dao.getRemindersOnce(profile.id).isEmpty()) {
                    dao.upsertReminders(SeedData.initialReminders(profile.id))
                }
                if (dao.getAchievementsOnce(profile.id).isEmpty()) {
                    dao.upsertAchievements(SeedData.initialAchievements(profile.id))
                }
            }
        }
    }

    private suspend fun seedProfileStarterData(profileId: String, year: Int) {
        dao.upsertTrackingYear(SeedData.initialTrackingYear(profileId, year))
        val habits = SeedData.initialHabitsForProfile(profileId, year)
        dao.upsertHabits(habits)
        SeedData.initialVersionsForHabits(habits).forEach { dao.upsertHabitVersion(it) }
        dao.upsertReminders(SeedData.initialReminders(profileId))
        dao.upsertAchievements(SeedData.initialAchievements(profileId))
        dao.upsertSyncMetadata(
            SyncMetadataEntity(
                profileId = profileId,
                syncStatus = "LOCAL_ONLY",
                lastMessage = "Offline-first local Room database active (Cloud sync requires Firebase)"
            )
        )
    }

    suspend fun getProfileComparisonSummary(
        profile: ProfileEntity,
        year: Int,
        preserveStreakOnSkipExempt: Boolean = true
    ): ProfileComparisonData {
        val habits = dao.getHabitsOnce(profile.id).filter { it.trackingYear == year }
        val versions = dao.getHabitVersionsOnce(profile.id)
        val entries = dao.getAllEntriesOnce(profile.id).filter { it.trackingYear == year }
        val sessions = dao.getPracticeSessionsOnce(profile.id)
        val skills = dao.getSkillsOnce(profile.id)
        val milestones = dao.getSkillMilestonesOnce(profile.id)
        val journals = dao.getJournalEntriesOnce(profile.id)
        val achievements = dao.getAchievementsOnce(profile.id)
        val today = DateUtil.defaultDateForYear(year)
        val realToday = DateUtil.todayIso()
        val entryMap = entries.associateBy { it.habitId to it.date }
        val daily = HabitCalculator.computeStatsForDate(habits, versions, entryMap, today, realToday)
        val yearly = HabitCalculator.computeStatsForDates(habits, versions, entries, DateUtil.datesInYear(year), realToday)

        val streaks = habits.map {
            HabitCalculator.computeStreakForHabit(it, versions, entries, preserveStreakOnSkipExempt, realToday)
        }
        val bestStreak = streaks.maxOfOrNull { it.bestStreak } ?: 0
        val topCurrentStreak = streaks.maxOfOrNull { it.currentStreak } ?: 0

        val studyMinutes = sessions.filter { it.module == "STUDY" }.sumOf { it.durationMinutes } +
            entries.filter { it.habitId.contains("study") && it.value != null }.sumOf { (it.value ?: 0.0).toInt() }
        val walkingKm = sessions.filter { it.module == "WALKING" }.sumOf { it.distanceKm } +
            entries.filter { it.habitId.contains("walking") && it.value != null }.sumOf { it.value ?: 0.0 }
        val workoutMinutes = sessions.filter { it.module == "WORKOUT" }.sumOf { it.durationMinutes } +
            entries.filter { it.habitId.contains("workout") && it.value != null }.sumOf { (it.value ?: 0.0).toInt() }
        val englishMinutes = sessions.filter { it.module == "ENGLISH" || it.module == "COMMUNICATION" }.sumOf { it.durationMinutes } +
            entries.filter { (it.habitId.contains("english") || it.habitId.contains("communication")) && it.value != null }.sumOf { (it.value ?: 0.0).toInt() }

        return ProfileComparisonData(
            profile = profile,
            dailyStats = daily,
            yearlyStats = yearly,
            bestStreak = bestStreak,
            topCurrentStreak = topCurrentStreak,
            studyMinutes = studyMinutes,
            walkingKm = walkingKm,
            workoutMinutes = workoutMinutes,
            englishMinutes = englishMinutes,
            milestonesCompleted = milestones.count { it.isCompleted },
            skillsCount = skills.size,
            journalCount = journals.size,
            achievementsUnlocked = achievements.count { it.isUnlocked },
            achievementsTotal = achievements.size
        )
    }

    suspend fun createProfile(
        name: String,
        tagline: String,
        accentColorKey: String,
        includeStarterHabits: Boolean,
        year: Int = 2027
    ): ProfileEntity {
        val cleanName = name.trim().uppercase()
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "member" }
        val id = "prof_${slug}_${UUID.randomUUID().toString().take(6)}"
        val profile = ProfileEntity(
            id = id,
            name = cleanName,
            tagline = tagline.trim().ifBlank { "Personal $year tracker" },
            accentColorKey = accentColorKey,
            avatarKey = "mono:$cleanName"
        )
        dao.upsertProfile(profile)
        dao.upsertTrackingYear(SeedData.initialTrackingYear(id, year))
        if (includeStarterHabits) {
            val habits = SeedData.initialHabitsForProfile(id, year)
            dao.upsertHabits(habits)
            SeedData.initialVersionsForHabits(habits).forEach { dao.upsertHabitVersion(it) }
        }
        dao.upsertReminders(SeedData.initialReminders(id))
        dao.upsertAchievements(SeedData.initialAchievements(id))
        dao.upsertSyncMetadata(
            SyncMetadataEntity(
                profileId = id,
                syncStatus = "LOCAL_ONLY",
                lastMessage = "Offline-first local Room database active (Cloud sync requires Firebase)"
            )
        )
        return profile
    }

    suspend fun deleteProfile(profileId: String) {
        dao.clearEntriesForProfile(profileId)
        dao.clearHabitVersionsForProfile(profileId)
        dao.clearHabitsForProfile(profileId)
        dao.clearTasksForProfile(profileId)
        dao.clearNotesForProfile(profileId)
        dao.clearMoodsForProfile(profileId)
        dao.clearJournalForProfile(profileId)
        dao.clearMilestonesForProfile(profileId)
        dao.clearSkillsForProfile(profileId)
        dao.clearSessionsForProfile(profileId)
        dao.clearRemindersForProfile(profileId)
        dao.clearAchievementsForProfile(profileId)
        dao.clearQuotesForProfile(profileId)
        dao.clearTrackingYearsForProfile(profileId)
        dao.deleteProfile(profileId)
    }

    suspend fun updateProfile(profile: ProfileEntity) {
        dao.upsertProfile(profile.copy(updatedAt = System.currentTimeMillis()))
    }

    // Tracking year management (copy chosen habits, never copy past completion entries)
    suspend fun createTrackingYear(profileId: String, newYear: Int, copyHabitIds: Set<String>) {
        val existing = dao.getTrackingYearsOnce(profileId).firstOrNull { it.year == newYear }
        if (existing == null) {
            dao.upsertTrackingYear(
                TrackingYearEntity(
                    id = "yr_${profileId}_$newYear",
                    profileId = profileId,
                    year = newYear,
                    isActive = true
                )
            )
        }
        val allHabits = dao.getHabitsOnce(profileId)
        val sourceHabits = allHabits.filter { it.id in copyHabitIds }
        val start = "$newYear-01-01"
        sourceHabits.forEachIndexed { idx, h ->
            val newId = "hab_${profileId}_${newYear}_${UUID.randomUUID().toString().take(8)}"
            val copied = h.copy(
                id = newId,
                startDate = start,
                endDate = null,
                trackingYear = newYear,
                status = HabitLifecycleStatus.ACTIVE.name,
                sortOrder = idx,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                revision = 1,
                pendingSync = true
            )
            dao.upsertHabit(copied)
            dao.upsertHabitVersion(
                HabitVersionEntity(
                    id = "ver_${newId}_1",
                    habitId = newId,
                    profileId = profileId,
                    effectiveFromDate = start,
                    effectiveToDate = null,
                    name = copied.name,
                    targetValue = copied.targetValue,
                    unit = copied.unit,
                    weekdaysMask = copied.weekdaysMask,
                    status = copied.status,
                    revision = 1
                )
            )
        }
    }

    // Create a brand-new master habit
    suspend fun createHabit(habit: HabitEntity) {
        val now = System.currentTimeMillis()
        val withTimestamps = habit.copy(createdAt = now, updatedAt = now, pendingSync = true)
        dao.upsertHabit(withTimestamps)
        dao.upsertHabitVersion(
            HabitVersionEntity(
                id = "ver_${withTimestamps.id}_${UUID.randomUUID().toString().take(6)}",
                habitId = withTimestamps.id,
                profileId = withTimestamps.profileId,
                effectiveFromDate = withTimestamps.startDate,
                effectiveToDate = withTimestamps.endDate,
                name = withTimestamps.name,
                targetValue = withTimestamps.targetValue,
                unit = withTimestamps.unit,
                weekdaysMask = withTimestamps.weekdaysMask,
                status = withTimestamps.status,
                revision = 1
            )
        )
    }

    /**
     * Edits a master habit using effective-date versions so historical records are never overwritten.
     */
    suspend fun editHabitWithScope(
        updated: HabitEntity,
        scope: EditScope,
        effectiveFromDate: String,
        effectiveToDate: String?
    ) {
        val now = System.currentTimeMillis()
        val newRev = updated.revision + 1
        when (scope) {
            EditScope.ENTIRE_FUTURE -> {
                val targetStart = maxOf(updated.startDate, DateUtil.todayIso())
                dao.upsertHabit(
                    updated.copy(updatedAt = now, revision = newRev, pendingSync = true)
                )
                dao.upsertHabitVersion(
                    HabitVersionEntity(
                        id = "ver_${updated.id}_${UUID.randomUUID().toString().take(6)}",
                        habitId = updated.id,
                        profileId = updated.profileId,
                        effectiveFromDate = targetStart,
                        effectiveToDate = null,
                        name = updated.name,
                        targetValue = updated.targetValue,
                        unit = updated.unit,
                        weekdaysMask = updated.weekdaysMask,
                        status = updated.status,
                        revision = newRev
                    )
                )
            }
            EditScope.FROM_DATE_ONWARD -> {
                dao.upsertHabit(
                    updated.copy(updatedAt = now, revision = newRev, pendingSync = true)
                )
                dao.upsertHabitVersion(
                    HabitVersionEntity(
                        id = "ver_${updated.id}_${UUID.randomUUID().toString().take(6)}",
                        habitId = updated.id,
                        profileId = updated.profileId,
                        effectiveFromDate = effectiveFromDate,
                        effectiveToDate = null,
                        name = updated.name,
                        targetValue = updated.targetValue,
                        unit = updated.unit,
                        weekdaysMask = updated.weekdaysMask,
                        status = updated.status,
                        revision = newRev
                    )
                )
            }
            EditScope.DATE_RANGE -> {
                dao.upsertHabitVersion(
                    HabitVersionEntity(
                        id = "ver_${updated.id}_${UUID.randomUUID().toString().take(6)}",
                        habitId = updated.id,
                        profileId = updated.profileId,
                        effectiveFromDate = effectiveFromDate,
                        effectiveToDate = effectiveToDate ?: effectiveFromDate,
                        name = updated.name,
                        targetValue = updated.targetValue,
                        unit = updated.unit,
                        weekdaysMask = updated.weekdaysMask,
                        status = updated.status,
                        revision = newRev
                    )
                )
            }
        }
    }

    suspend fun setHabitLifecycle(habit: HabitEntity, newStatus: HabitLifecycleStatus, effectiveDate: String) {
        editHabitWithScope(
            updated = habit.copy(status = newStatus.name),
            scope = EditScope.FROM_DATE_ONWARD,
            effectiveFromDate = effectiveDate,
            effectiveToDate = null
        )
    }

    suspend fun toggleHabitFavorite(habit: HabitEntity) {
        dao.upsertHabit(habit.copy(isFavorite = !habit.isFavorite, updatedAt = System.currentTimeMillis(), pendingSync = true))
    }

    suspend fun deleteHabit(habitId: String, profileId: String) {
        dao.deleteEntriesForHabit(habitId, profileId)
        dao.deleteVersionsForHabit(habitId, profileId)
        dao.deleteHabit(habitId, profileId)
    }

    // Independent daily record mutations (never mutate master habit or other dates)
    suspend fun saveDailyEntry(
        profileId: String,
        habitId: String,
        date: String,
        status: DailyHabitStatus,
        value: Double?,
        targetOverride: Double? = null,
        unitOverride: String? = null,
        note: String = "",
        replacementTitle: String = "",
        sessionCount: Int = 0
    ) {
        val year = DateUtil.yearOf(date)
        val existing = dao.getEntry(profileId, habitId, date)
        val now = System.currentTimeMillis()
        val entry = if (existing != null) {
            existing.copy(
                status = status.name,
                value = value,
                targetOverride = targetOverride,
                unitOverride = unitOverride,
                note = note,
                replacementTitle = replacementTitle,
                sessionCount = sessionCount,
                updatedAt = now,
                revision = existing.revision + 1,
                pendingSync = true
            )
        } else {
            DailyEntryEntity(
                id = "ent_${profileId}_${habitId}_$date",
                profileId = profileId,
                habitId = habitId,
                trackingYear = year,
                date = date,
                status = status.name,
                value = value,
                targetOverride = targetOverride,
                unitOverride = unitOverride,
                note = note,
                replacementTitle = replacementTitle,
                sessionCount = sessionCount,
                createdAt = now,
                updatedAt = now,
                revision = 1,
                pendingSync = true
            )
        }
        dao.upsertDailyEntry(entry)
        evaluateAchievements(profileId)
    }

    suspend fun removeDailyEntry(profileId: String, habitId: String, date: String) {
        val existing = dao.getEntry(profileId, habitId, date) ?: return
        dao.deleteDailyEntry(existing.id, profileId)
    }

    // Tasks
    suspend fun upsertTask(task: DailyTaskEntity) {
        dao.upsertTask(task.copy(updatedAt = System.currentTimeMillis(), pendingSync = true))
    }

    suspend fun deleteTask(taskId: String, profileId: String) {
        dao.deleteTask(taskId, profileId)
    }

    // Daily Notes
    suspend fun upsertDailyNote(note: DailyNoteEntity) {
        dao.upsertDailyNote(note.copy(updatedAt = System.currentTimeMillis(), pendingSync = true))
    }

    // Mood
    suspend fun saveMood(profileId: String, date: String, moodName: String, note: String) {
        val year = DateUtil.yearOf(date)
        dao.upsertMood(
            MoodEntryEntity(
                id = "mood_${profileId}_$date",
                profileId = profileId,
                trackingYear = year,
                date = date,
                mood = moodName,
                note = note,
                updatedAt = System.currentTimeMillis(),
                pendingSync = true
            )
        )
    }

    suspend fun deleteMood(moodId: String, profileId: String) = dao.deleteMood(moodId, profileId)

    // Journal
    suspend fun saveJournal(entry: JournalEntryEntity) {
        dao.upsertJournalEntry(entry.copy(updatedAt = System.currentTimeMillis(), pendingSync = true))
        evaluateAchievements(entry.profileId)
    }

    suspend fun deleteJournal(entryId: String, profileId: String) =
        dao.deleteJournalEntry(entryId, profileId)

    // Skills & Milestones
    suspend fun upsertSkill(skill: SkillEntity) {
        dao.upsertSkill(skill.copy(updatedAt = System.currentTimeMillis(), pendingSync = true))
    }

    suspend fun deleteSkill(skillId: String, profileId: String) {
        dao.deleteMilestonesForSkill(skillId, profileId)
        dao.deleteSkill(skillId, profileId)
    }

    suspend fun upsertSkillMilestone(milestone: SkillMilestoneEntity) {
        dao.upsertSkillMilestone(milestone.copy(updatedAt = System.currentTimeMillis(), pendingSync = true))
        evaluateAchievements(milestone.profileId)
    }

    suspend fun deleteSkillMilestone(id: String, profileId: String) =
        dao.deleteSkillMilestone(id, profileId)

    // Practice Sessions
    suspend fun upsertPracticeSession(session: PracticeSessionEntity) {
        dao.upsertPracticeSession(session.copy(updatedAt = System.currentTimeMillis(), pendingSync = true))
        evaluateAchievements(session.profileId)
    }

    suspend fun deletePracticeSession(id: String, profileId: String) =
        dao.deletePracticeSession(id, profileId)

    // Reminders
    suspend fun upsertReminder(reminder: ReminderEntity) {
        dao.upsertReminder(reminder.copy(updatedAt = System.currentTimeMillis(), pendingSync = true))
    }

    // Quotes
    suspend fun toggleQuoteFavorite(profileId: String, quoteId: String, dateShown: String, currentlyFavorite: Boolean) {
        dao.upsertQuoteBookmark(
            QuoteBookmarkEntity(
                id = "qb_${profileId}_$quoteId",
                profileId = profileId,
                quoteId = quoteId,
                dateShown = dateShown,
                isFavorite = !currentlyFavorite
            )
        )
    }

    // Backup & Export
    suspend fun exportCsv(profileId: String): String? =
        BackupExportManager.loadBundle(dao, profileId)?.let { BackupExportManager.exportToCsv(it) }

    suspend fun exportJson(profileId: String): String? =
        BackupExportManager.loadBundle(dao, profileId)?.let { BackupExportManager.exportToJson(it) }

    suspend fun exportReport(profileId: String, year: Int): String? =
        BackupExportManager.loadBundle(dao, profileId)?.let { BackupExportManager.exportToReportText(it, year) }

    suspend fun restoreJson(profileId: String, jsonText: String): Result<Int> =
        BackupExportManager.restoreFromJson(dao, profileId, jsonText)

    suspend fun resetProfileData(profileId: String, year: Int = 2027) {
        dao.clearEntriesForProfile(profileId)
        dao.clearHabitVersionsForProfile(profileId)
        dao.clearHabitsForProfile(profileId)
        dao.clearTasksForProfile(profileId)
        dao.clearNotesForProfile(profileId)
        dao.clearMoodsForProfile(profileId)
        dao.clearJournalForProfile(profileId)
        dao.clearMilestonesForProfile(profileId)
        dao.clearSkillsForProfile(profileId)
        dao.clearSessionsForProfile(profileId)
        dao.clearRemindersForProfile(profileId)
        dao.clearAchievementsForProfile(profileId)
        dao.clearQuotesForProfile(profileId)
        dao.clearTrackingYearsForProfile(profileId)
        seedProfileStarterData(profileId, year)
    }

    /** Evaluates real achievement unlock criteria from stored records (no fake unlocks). */
    suspend fun evaluateAchievements(profileId: String, preserveOnSkipExempt: Boolean = true) {
        val achievements = dao.getAchievementsOnce(profileId)
        if (achievements.isEmpty()) return
        val habits = dao.getHabitsOnce(profileId)
        val versions = dao.getHabitVersionsOnce(profileId)
        val entries = dao.getAllEntriesOnce(profileId)
        val sessions = dao.getPracticeSessionsOnce(profileId)
        val journals = dao.getJournalEntriesOnce(profileId)
        val milestones = dao.getSkillMilestonesOnce(profileId)
        val today = DateUtil.todayIso()

        val completedEntries = entries.count { it.status == DailyHabitStatus.COMPLETED.name }
        val maxStreak = habits.maxOfOrNull {
            HabitCalculator.computeStreakForHabit(it, versions, entries, preserveOnSkipExempt, today).bestStreak
        } ?: 0
        val studyMins = sessions.filter { it.module == "STUDY" }.sumOf { it.durationMinutes } +
            entries.filter { it.habitId.contains("study") && it.value != null }.sumOf { (it.value ?: 0.0).toInt() }
        val engMins = sessions.filter { it.module == "ENGLISH" || it.module == "COMMUNICATION" }.sumOf { it.durationMinutes } +
            entries.filter { (it.habitId.contains("english") || it.habitId.contains("communication")) && it.value != null }.sumOf { (it.value ?: 0.0).toInt() }
        val walkKm = sessions.filter { it.module == "WALKING" }.sumOf { it.distanceKm } +
            entries.filter { it.habitId.contains("walking") && it.value != null }.sumOf { it.value ?: 0.0 }
        val completedMilestones = milestones.count { it.isCompleted }
        val journalCount = journals.size

        var month80 = false
        val years = entries.map { it.trackingYear }.distinct()
        for (y in years) {
            for (m in 1..12) {
                val stats = HabitCalculator.computeStatsForDates(
                    habits.filter { it.trackingYear == y },
                    versions,
                    entries.filter { it.trackingYear == y },
                    DateUtil.datesInMonth(y, m),
                    today
                )
                if (stats.eligible >= 20 && stats.percentage >= 80f) {
                    month80 = true
                    break
                }
            }
        }

        val unlockedMap = mapOf(
            "FIRST_COMPLETION" to (completedEntries >= 1),
            "STREAK_7" to (maxStreak >= 7),
            "STREAK_30" to (maxStreak >= 30),
            "STUDY_10H" to (studyMins >= 600),
            "ENGLISH_5H" to (engMins >= 300),
            "FIRST_MILESTONE" to (completedMilestones >= 1),
            "JOURNAL_5" to (journalCount >= 5),
            "COMPLETIONS_100" to (completedEntries >= 100),
            "WALK_50KM" to (walkKm >= 50.0),
            "MONTH_80" to month80
        )

        achievements.forEach { ach ->
            val shouldUnlock = unlockedMap[ach.code] == true
            if (shouldUnlock && !ach.isUnlocked) {
                dao.upsertAchievement(
                    ach.copy(
                        isUnlocked = true,
                        unlockedDate = today,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }
}
