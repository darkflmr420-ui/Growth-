package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ElevateRepository
import com.example.data.local.AchievementEntity
import com.example.data.local.AppPreferences
import com.example.data.local.DailyEntryEntity
import com.example.data.local.DailyNoteEntity
import com.example.data.local.DailyTaskEntity
import com.example.data.local.DashboardVisibility
import com.example.data.local.HabitEntity
import com.example.data.local.HabitVersionEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.local.PracticeSessionEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.ProfileEntity
import com.example.data.local.QuoteBookmarkEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SkillEntity
import com.example.data.local.SkillMilestoneEntity
import com.example.data.local.TrackingYearEntity
import com.example.data.model.DailyHabitStatus
import com.example.data.model.EditScope
import com.example.data.model.HabitLifecycleStatus
import com.example.domain.CompletionStats
import com.example.domain.DateUtil
import com.example.domain.HabitCalculator
import com.example.domain.SeedData
import com.example.reminders.ReminderScheduler
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.example.data.cloud.CloudProgressRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONObject

data class ProfileSummary(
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

data class ProfileWorkspaceState(
    val isReady: Boolean = false,
    val activeProfile: ProfileEntity? = null,
    val profiles: List<ProfileEntity> = emptyList(),
    val trackingYears: List<TrackingYearEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val versions: List<HabitVersionEntity> = emptyList(),
    val entries: List<DailyEntryEntity> = emptyList(),
    val tasks: List<DailyTaskEntity> = emptyList(),
    val dailyNotes: List<DailyNoteEntity> = emptyList(),
    val moods: List<MoodEntryEntity> = emptyList(),
    val journals: List<JournalEntryEntity> = emptyList(),
    val skills: List<SkillEntity> = emptyList(),
    val milestones: List<SkillMilestoneEntity> = emptyList(),
    val sessions: List<PracticeSessionEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val quoteBookmarks: List<QuoteBookmarkEntity> = emptyList(),
    val pendingSyncCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class ElevateViewModel(
    private val repository: ElevateRepository,
    private val preferences: PreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
    private val cloudRepository: CloudProgressRepository? = null
) : ViewModel() {

    val appPreferences: StateFlow<AppPreferences> = preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    private val _selectedDate = MutableStateFlow(DateUtil.defaultDateForYear(2027))
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _profileSummaries = MutableStateFlow<List<ProfileSummary>>(emptyList())
    val profileSummaries: StateFlow<List<ProfileSummary>> = _profileSummaries.asStateFlow()

    private val _importedSnapshots = MutableStateFlow<List<ProfileSummary>>(emptyList())
    val importedSnapshots: StateFlow<List<ProfileSummary>> = _importedSnapshots.asStateFlow()

    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing: StateFlow<Boolean> = _isCloudSyncing.asStateFlow()

    private val _cloudError = MutableStateFlow<String?>(null)
    val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

    val cloudCommunityCards: StateFlow<List<ProfileSummary>> = (
        cloudRepository?.observeCommunityProgressCards()
            ?.map { cards -> cards.map { it.toProfileSummary() } }
            ?.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                _cloudError.value = rootError.message ?: "Unable to refresh cloud progress cards"
                emit(emptyList())
            }
            ?: flowOf(emptyList())
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _seeded = MutableStateFlow(false)

    val profiles: StateFlow<List<ProfileEntity>> = repository.observeProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workspace: StateFlow<ProfileWorkspaceState> = combine(
        _seeded,
        preferences.preferencesFlow,
        repository.observeProfiles()
    ) { seeded, prefs, allProfiles ->
        Triple(seeded, prefs.selectedProfileId, allProfiles)
    }.flatMapLatest { (seeded, profileId, allProfiles) ->
        if (!seeded || profileId == null) {
            flowOf(ProfileWorkspaceState(isReady = seeded, profiles = allProfiles))
        } else {
            val active = allProfiles.firstOrNull { it.id == profileId }
            val flowA = combine(
                repository.observeTrackingYears(profileId),
                repository.observeHabits(profileId),
                repository.observeHabitVersions(profileId),
                repository.observeAllEntries(profileId),
                repository.observeAllTasks(profileId)
            ) { years, habits, versions, entries, tasks ->
                WorkspacePartA(years, habits, versions, entries, tasks)
            }
            val flowB = combine(
                repository.observeDailyNotes(profileId),
                repository.observeMoods(profileId),
                repository.observeJournalEntries(profileId),
                repository.observeSkills(profileId),
                repository.observeSkillMilestones(profileId)
            ) { notes, moods, journals, skills, milestones ->
                WorkspacePartB(notes, moods, journals, skills, milestones)
            }
            val flowC = combine(
                repository.observePracticeSessions(profileId),
                repository.observeReminders(profileId),
                repository.observeAchievements(profileId),
                repository.observeQuoteBookmarks(profileId),
                repository.observePendingSyncCount(profileId)
            ) { sessions, reminders, achievements, quotes, pending ->
                WorkspacePartC(sessions, reminders, achievements, quotes, pending)
            }
            combine(flowA, flowB, flowC) { a, b, c ->
                ProfileWorkspaceState(
                    isReady = true,
                    activeProfile = active,
                    profiles = allProfiles,
                    trackingYears = a.years,
                    habits = a.habits,
                    versions = a.versions,
                    entries = a.entries,
                    tasks = a.tasks,
                    dailyNotes = b.notes,
                    moods = b.moods,
                    journals = b.journals,
                    skills = b.skills,
                    milestones = b.milestones,
                    sessions = c.sessions,
                    reminders = c.reminders,
                    achievements = c.achievements,
                    quoteBookmarks = c.quotes,
                    pendingSyncCount = c.pending
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileWorkspaceState())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _seeded.value = true
            refreshProfileSummaries()
        }
        viewModelScope.launch {
            workspace.collect {
                if (it.isReady) {
                    refreshProfileSummaries()
                }
            }
        }
        viewModelScope.launch {
            profiles.collect {
                if (_seeded.value) refreshProfileSummaries()
            }
        }
    }

    fun refreshSummaries() {
        viewModelScope.launch { refreshProfileSummaries() }
    }

    fun ensureCloudAccount(displayName: String, email: String?, photoUrl: String?) {
        val repo = cloudRepository ?: return
        viewModelScope.launch {
            repo.ensureUserAccount(displayName, email, photoUrl)
        }
    }

    fun syncProfilesToCloud(visibility: String = "community") {
        val repo = cloudRepository ?: return
        viewModelScope.launch {
            _isCloudSyncing.value = true
            _cloudError.value = null
            refreshProfileSummaries()
            val list = _profileSummaries.value
            val year = appPreferences.value.selectedYear
            var successCount = 0
            var lastError: String? = null
            for (summary in list) {
                val res = repo.publishProgressCard(summary, year, visibility)
                if (res.isSuccess) successCount++
                else lastError = res.exceptionOrNull()?.localizedMessage ?: "Sync error"
            }
            _isCloudSyncing.value = false
            if (successCount > 0) {
                showToast("Synced $successCount profile(s) to Google Cloud")
            } else {
                _cloudError.value = lastError
                showToast(lastError ?: "Cloud sync failed")
            }
        }
    }

    private suspend fun refreshProfileSummaries() {
        val currentProfiles = profiles.value.ifEmpty { SeedData.initialProfiles() }
        val year = appPreferences.value.selectedYear
        val preserve = appPreferences.value.preserveStreakOnSkipExempt
        val summaries = currentProfiles.map { profile ->
            val data = repository.getProfileComparisonSummary(profile, year, preserve)
            ProfileSummary(
                profile = data.profile,
                dailyStats = data.dailyStats,
                yearlyStats = data.yearlyStats,
                bestStreak = data.bestStreak,
                topCurrentStreak = data.topCurrentStreak,
                studyMinutes = data.studyMinutes,
                walkingKm = data.walkingKm,
                workoutMinutes = data.workoutMinutes,
                englishMinutes = data.englishMinutes,
                milestonesCompleted = data.milestonesCompleted,
                skillsCount = data.skillsCount,
                journalCount = data.journalCount,
                achievementsUnlocked = data.achievementsUnlocked,
                achievementsTotal = data.achievementsTotal,
                isImportedSnapshot = false
            )
        }
        _profileSummaries.value = summaries
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            preferences.setSelectedProfile(profileId)
            val year = appPreferences.value.selectedYear
            _selectedDate.value = DateUtil.defaultDateForYear(year)
        }
    }

    fun switchToProfilePicker() {
        viewModelScope.launch {
            preferences.setSelectedProfile(null)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setSelectedYear(year: Int) {
        viewModelScope.launch {
            preferences.setSelectedYear(year)
            _selectedDate.value = DateUtil.defaultDateForYear(year)
        }
    }

    fun setSelectedDate(isoDate: String) {
        _selectedDate.value = isoDate
    }

    fun updateProfileInfo(name: String, tagline: String) {
        val profile = workspace.value.activeProfile ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateProfile(profile.copy(name = name.trim().uppercase(), tagline = tagline.trim()))
            showToast("Profile updated")
        }
    }

    fun createProfile(
        name: String,
        tagline: String,
        accentColorKey: String,
        includeStarterHabits: Boolean,
        autoOpen: Boolean = true
    ) {
        if (name.isBlank()) {
            showToast("Please enter a profile name")
            return
        }
        viewModelScope.launch {
            val year = appPreferences.value.selectedYear
            val created = repository.createProfile(
                name = name,
                tagline = tagline,
                accentColorKey = accentColorKey,
                includeStarterHabits = includeStarterHabits,
                year = year
            )
            refreshProfileSummaries()
            if (autoOpen) {
                preferences.setSelectedProfile(created.id)
                _selectedDate.value = DateUtil.defaultDateForYear(year)
            }
            showToast("Created profile ${created.name}")
        }
    }

    fun deleteProfile(profileId: String) {
        val currentList = profiles.value
        if (currentList.size <= 1) {
            showToast("Keep at least one profile in the app")
            return
        }
        val target = currentList.firstOrNull { it.id == profileId } ?: return
        viewModelScope.launch {
            if (appPreferences.value.selectedProfileId == profileId) {
                preferences.setSelectedProfile(null)
            }
            repository.deleteProfile(profileId)
            refreshProfileSummaries()
            showToast("Removed profile ${target.name}")
        }
    }

    fun buildSnapshotShareJson(summary: ProfileSummary): String {
        val year = appPreferences.value.selectedYear
        return JSONObject().apply {
            put("type", "elevate_progress_snapshot")
            put("version", 1)
            put("year", year)
            put("name", summary.profile.name)
            put("tagline", summary.profile.tagline)
            put("accentColorKey", summary.profile.accentColorKey)
            put("dailyCompleted", summary.dailyStats.completed)
            put("dailyEligible", summary.dailyStats.eligible)
            put("dailyPercent", summary.dailyStats.percentage.toDouble())
            put("yearlyCompleted", summary.yearlyStats.completed)
            put("yearlyEligible", summary.yearlyStats.eligible)
            put("yearlyPercent", summary.yearlyStats.percentage.toDouble())
            put("bestStreak", summary.bestStreak)
            put("topCurrentStreak", summary.topCurrentStreak)
            put("studyMinutes", summary.studyMinutes)
            put("walkingKm", summary.walkingKm)
            put("workoutMinutes", summary.workoutMinutes)
            put("englishMinutes", summary.englishMinutes)
            put("milestonesCompleted", summary.milestonesCompleted)
            put("skillsCount", summary.skillsCount)
            put("achievementsUnlocked", summary.achievementsUnlocked)
            put("achievementsTotal", summary.achievementsTotal)
        }.toString(2)
    }

    fun importFriendSnapshotJson(rawText: String) {
        try {
            val json = JSONObject(rawText.trim())
            if (json.optString("type") != "elevate_progress_snapshot") {
                showToast("Not an ELEVATE progress snapshot")
                return
            }
            val name = json.optString("name", "FRIEND").trim().uppercase().ifBlank { "FRIEND" }
            val accent = json.optString("accentColorKey", "brown")
            val tagline = json.optString("tagline", "Imported friend snapshot")
            val id = "snap_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
            val imported = ProfileSummary(
                profile = ProfileEntity(
                    id = id,
                    name = name,
                    tagline = tagline,
                    accentColorKey = accent,
                    avatarKey = "mono:$name"
                ),
                dailyStats = CompletionStats(
                    completed = json.optInt("dailyCompleted", 0),
                    eligible = json.optInt("dailyEligible", 0)
                ),
                yearlyStats = CompletionStats(
                    completed = json.optInt("yearlyCompleted", 0),
                    eligible = json.optInt("yearlyEligible", 0)
                ),
                bestStreak = json.optInt("bestStreak", 0),
                topCurrentStreak = json.optInt("topCurrentStreak", 0),
                studyMinutes = json.optInt("studyMinutes", 0),
                walkingKm = json.optDouble("walkingKm", 0.0),
                workoutMinutes = json.optInt("workoutMinutes", 0),
                englishMinutes = json.optInt("englishMinutes", 0),
                milestonesCompleted = json.optInt("milestonesCompleted", 0),
                skillsCount = json.optInt("skillsCount", 0),
                journalCount = 0, // Private journals are never included in shared snapshots
                achievementsUnlocked = json.optInt("achievementsUnlocked", 0),
                achievementsTotal = json.optInt("achievementsTotal", 0),
                isImportedSnapshot = true
            )
            _importedSnapshots.value = _importedSnapshots.value.filterNot { it.profile.id == id } + imported
            showToast("Added $name's snapshot for comparison")
        } catch (_: Exception) {
            showToast("Could not read snapshot JSON")
        }
    }

    fun removeImportedSnapshot(id: String) {
        _importedSnapshots.value = _importedSnapshots.value.filterNot { it.profile.id == id }
    }

    fun createNewYear(newYear: Int, copyHabitIds: Set<String>) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.createTrackingYear(pid, newYear, copyHabitIds)
            preferences.setSelectedYear(newYear)
            _selectedDate.value = DateUtil.defaultDateForYear(newYear)
            showToast("Created tracking year $newYear with ${copyHabitIds.size} habits")
        }
    }

    fun quickToggleHabitComplete(habit: HabitEntity, date: String, currentStatus: DailyHabitStatus, targetValue: Double, unit: String) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            val newStatus = if (currentStatus == DailyHabitStatus.COMPLETED) {
                DailyHabitStatus.INCOMPLETE
            } else {
                DailyHabitStatus.COMPLETED
            }
            val newVal = if (newStatus == DailyHabitStatus.COMPLETED) {
                if (habit.isLowerBetter) (targetValue - 0.5).coerceAtLeast(0.0) else targetValue
            } else null
            repository.saveDailyEntry(
                profileId = pid,
                habitId = habit.id,
                date = date,
                status = newStatus,
                value = newVal,
                unitOverride = unit.ifBlank { null }
            )
        }
    }

    fun saveDailyEntry(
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
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.saveDailyEntry(
                pid, habitId, date, status, value, targetOverride, unitOverride, note, replacementTitle, sessionCount
            )
            showToast("Saved for ${DateUtil.prettyShortDate(date)}")
        }
    }

    fun removeDailyOccurrence(habitId: String, date: String) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.saveDailyEntry(pid, habitId, date, DailyHabitStatus.NOT_SCHEDULED, null, note = "Removed for this date")
            showToast("Removed from ${DateUtil.prettyShortDate(date)}")
        }
    }

    fun createHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repository.createHabit(habit)
            showToast("Created \"${habit.name}\"")
        }
    }

    fun editHabitWithScope(
        updated: HabitEntity,
        scope: EditScope,
        effectiveFrom: String,
        effectiveTo: String?
    ) {
        viewModelScope.launch {
            repository.editHabitWithScope(updated, scope, effectiveFrom, effectiveTo)
            showToast("Updated schedule safely (history preserved)")
        }
    }

    fun setHabitLifecycle(habit: HabitEntity, status: HabitLifecycleStatus, effectiveDate: String) {
        viewModelScope.launch {
            repository.setHabitLifecycle(habit, status, effectiveDate)
            showToast("${habit.name} marked ${status.label}")
        }
    }

    fun toggleHabitFavorite(habit: HabitEntity) {
        viewModelScope.launch { repository.toggleHabitFavorite(habit) }
    }

    fun deleteHabit(habitId: String) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.deleteHabit(habitId, pid)
            showToast("Habit deleted")
        }
    }

    fun saveTask(task: DailyTaskEntity) {
        viewModelScope.launch { repository.upsertTask(task) }
    }

    fun deleteTask(taskId: String) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch { repository.deleteTask(taskId, pid) }
    }

    fun saveDailyNote(note: DailyNoteEntity) {
        viewModelScope.launch {
            repository.upsertDailyNote(note)
            showToast("Daily notes saved")
        }
    }

    fun saveMood(date: String, moodName: String, note: String) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.saveMood(pid, date, moodName, note)
            showToast("Mood recorded")
        }
    }

    fun saveJournal(entry: JournalEntryEntity, silent: Boolean = false) {
        viewModelScope.launch {
            repository.saveJournal(entry)
            if (!silent) showToast("Reflection saved")
        }
    }

    fun deleteJournal(entryId: String) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.deleteJournal(entryId, pid)
            showToast("Journal entry deleted")
        }
    }

    fun saveSkill(skill: SkillEntity) {
        viewModelScope.launch {
            repository.upsertSkill(skill)
            showToast("Skill saved")
        }
    }

    fun deleteSkill(skillId: String) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.deleteSkill(skillId, pid)
            showToast("Skill removed")
        }
    }

    fun saveSkillMilestone(milestone: SkillMilestoneEntity) {
        viewModelScope.launch {
            repository.upsertSkillMilestone(milestone)
            showToast("Milestone updated")
        }
    }

    fun deleteSkillMilestone(id: String) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch { repository.deleteSkillMilestone(id, pid) }
    }

    fun savePracticeSession(session: PracticeSessionEntity) {
        viewModelScope.launch {
            repository.upsertPracticeSession(session)
            showToast("Session logged")
        }
    }

    fun deletePracticeSession(id: String) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch { repository.deletePracticeSession(id, pid) }
    }

    fun saveReminder(reminder: ReminderEntity) {
        val profile = workspace.value.activeProfile ?: return
        val prefs = appPreferences.value
        viewModelScope.launch {
            repository.upsertReminder(reminder)
            reminderScheduler.schedule(
                reminder = reminder,
                profileName = profile.name,
                quietStart = prefs.quietHoursStart,
                quietEnd = prefs.quietHoursEnd,
                globalEnabled = prefs.notificationsEnabled
            )
            showToast("${reminder.title} reminder updated")
        }
    }

    fun setQuotesEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setQuotesEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        val profile = workspace.value.activeProfile
        val prefs = appPreferences.value
        viewModelScope.launch {
            preferences.setNotificationsEnabled(enabled)
            if (profile != null) {
                workspace.value.reminders.forEach { r ->
                    reminderScheduler.schedule(r, profile.name, prefs.quietHoursStart, prefs.quietHoursEnd, enabled)
                }
            }
        }
    }

    fun setQuietHours(start: Int, end: Int) {
        viewModelScope.launch { preferences.setQuietHours(start, end) }
    }

    fun setPreserveStreakOnSkipExempt(preserve: Boolean) {
        viewModelScope.launch { preferences.setPreserveStreakOnSkipExempt(preserve) }
    }

    fun updateDashboardVisibility(transform: (DashboardVisibility) -> DashboardVisibility) {
        viewModelScope.launch { preferences.updateDashboardVisibility(transform) }
    }

    fun toggleQuoteFavorite(quoteId: String, dateShown: String, currentlyFavorite: Boolean) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.toggleQuoteFavorite(pid, quoteId, dateShown, currentlyFavorite)
        }
    }

    suspend fun getCsvExport(): String? {
        val pid = workspace.value.activeProfile?.id ?: return null
        return repository.exportCsv(pid)
    }

    suspend fun getJsonExport(): String? {
        val pid = workspace.value.activeProfile?.id ?: return null
        return repository.exportJson(pid)
    }

    suspend fun getReportExport(): String? {
        val pid = workspace.value.activeProfile?.id ?: return null
        return repository.exportReport(pid, appPreferences.value.selectedYear)
    }

    fun restoreJson(jsonText: String) {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            val res = repository.restoreJson(pid, jsonText)
            res.onSuccess { count ->
                showToast("Restored $count records into ${workspace.value.activeProfile?.name}")
            }.onFailure { err ->
                showToast("Restore failed: ${err.localizedMessage ?: "Invalid backup JSON"}")
            }
        }
    }

    fun deleteAllProfileData() {
        val pid = workspace.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.resetProfileData(pid, appPreferences.value.selectedYear)
            showToast("Profile data reset cleanly")
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }
}

private data class WorkspacePartA(
    val years: List<TrackingYearEntity>,
    val habits: List<HabitEntity>,
    val versions: List<HabitVersionEntity>,
    val entries: List<DailyEntryEntity>,
    val tasks: List<DailyTaskEntity>
)

private data class WorkspacePartB(
    val notes: List<DailyNoteEntity>,
    val moods: List<MoodEntryEntity>,
    val journals: List<JournalEntryEntity>,
    val skills: List<SkillEntity>,
    val milestones: List<SkillMilestoneEntity>
)

private data class WorkspacePartC(
    val sessions: List<PracticeSessionEntity>,
    val reminders: List<ReminderEntity>,
    val achievements: List<AchievementEntity>,
    val quotes: List<QuoteBookmarkEntity>,
    val pending: Int
)
