package com.example.domain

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
import com.example.data.local.ReminderEntity
import com.example.data.local.SkillEntity
import com.example.data.local.SkillMilestoneEntity
import com.example.data.local.TrackingYearEntity
import org.json.JSONArray
import org.json.JSONObject

data class ProfileExportBundle(
    val profile: ProfileEntity,
    val years: List<TrackingYearEntity>,
    val habits: List<HabitEntity>,
    val versions: List<HabitVersionEntity>,
    val entries: List<DailyEntryEntity>,
    val tasks: List<DailyTaskEntity>,
    val notes: List<DailyNoteEntity>,
    val moods: List<MoodEntryEntity>,
    val journals: List<JournalEntryEntity>,
    val skills: List<SkillEntity>,
    val milestones: List<SkillMilestoneEntity>,
    val sessions: List<PracticeSessionEntity>,
    val reminders: List<ReminderEntity>,
    val achievements: List<AchievementEntity>
)

object BackupExportManager {

    suspend fun loadBundle(dao: ElevateDao, profileId: String): ProfileExportBundle? {
        val profile = dao.getProfilesOnce().firstOrNull { it.id == profileId } ?: return null
        return ProfileExportBundle(
            profile = profile,
            years = dao.getTrackingYearsOnce(profileId),
            habits = dao.getHabitsOnce(profileId),
            versions = dao.getHabitVersionsOnce(profileId),
            entries = dao.getAllEntriesOnce(profileId),
            tasks = dao.getAllTasksOnce(profileId),
            notes = dao.getDailyNotesOnce(profileId),
            moods = dao.getMoodsOnce(profileId),
            journals = dao.getJournalEntriesOnce(profileId),
            skills = dao.getSkillsOnce(profileId),
            milestones = dao.getSkillMilestonesOnce(profileId),
            sessions = dao.getPracticeSessionsOnce(profileId),
            reminders = dao.getRemindersOnce(profileId),
            achievements = dao.getAchievementsOnce(profileId)
        )
    }

    fun exportToCsv(bundle: ProfileExportBundle): String {
        val habitNames = bundle.habits.associate { it.id to it.name }
        val sb = StringBuilder()
        sb.appendLine("Profile,Year,Date,Habit,Status,Value,TargetOverride,Unit,Note,Replacement")
        for (e in bundle.entries.sortedWith(compareBy({ it.date }, { it.habitId }))) {
            val hName = escapeCsv(habitNames[e.habitId] ?: e.habitId)
            sb.appendLine(
                listOf(
                    escapeCsv(bundle.profile.name),
                    e.trackingYear.toString(),
                    e.date,
                    hName,
                    e.status,
                    e.value?.toString() ?: "",
                    e.targetOverride?.toString() ?: "",
                    escapeCsv(e.unitOverride ?: ""),
                    escapeCsv(e.note),
                    escapeCsv(e.replacementTitle)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun exportToReportText(bundle: ProfileExportBundle, year: Int): String {
        val dates = DateUtil.datesInYear(year)
        val entriesYear = bundle.entries.filter { it.trackingYear == year }
        val stats = HabitCalculator.computeStatsForDates(
            bundle.habits.filter { it.trackingYear == year },
            bundle.versions,
            entriesYear,
            dates
        )
        val studyMins = bundle.sessions.filter { it.trackingYear == year && it.module == "STUDY" }.sumOf { it.durationMinutes }
        val englishMins = bundle.sessions.filter { it.trackingYear == year && (it.module == "ENGLISH" || it.module == "COMMUNICATION") }.sumOf { it.durationMinutes }
        val walkKm = bundle.sessions.filter { it.trackingYear == year && it.module == "WALKING" }.sumOf { it.distanceKm }
        return buildString {
            appendLine("ELEVATE $year — PERSONAL PROGRESS REPORT")
            appendLine("Profile: ${bundle.profile.name}")
            appendLine("Generated: ${DateUtil.todayIso()}")
            appendLine("----------------------------------------")
            appendLine("Eligible Entries: ${stats.eligible}")
            appendLine("Completed: ${stats.completed} (${stats.percentageInt}%)")
            appendLine("Skipped: ${stats.skipped} | Exempted: ${stats.exempted}")
            appendLine("Study Logged: ${studyMins / 60}h ${studyMins % 60}m")
            appendLine("English & Communication: ${englishMins / 60}h ${englishMins % 60}m")
            appendLine("Walking Logged: ${String.format(java.util.Locale.US, "%.1f", walkKm)} km")
            appendLine("Skills Tracked: ${bundle.skills.size}")
            appendLine("Journal Entries: ${bundle.journals.count { it.trackingYear == year }}")
            appendLine("Achievements Unlocked: ${bundle.achievements.count { it.isUnlocked }} / ${bundle.achievements.size}")
        }
    }

    fun exportToJson(bundle: ProfileExportBundle): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("profileId", bundle.profile.id)
        root.put("profileName", bundle.profile.name)

        root.put("years", JSONArray().apply {
            bundle.years.forEach { y ->
                put(JSONObject().apply {
                    put("id", y.id); put("year", y.year); put("isActive", y.isActive)
                })
            }
        })
        root.put("habits", JSONArray().apply {
            bundle.habits.forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id); put("name", h.name); put("description", h.description)
                    put("category", h.category); put("type", h.type); put("unit", h.unit)
                    put("targetValue", h.targetValue); put("isLowerBetter", h.isLowerBetter)
                    put("iconKey", h.iconKey); put("colorKey", h.colorKey)
                    put("weekdaysMask", h.weekdaysMask); put("startDate", h.startDate)
                    put("endDate", h.endDate ?: JSONObject.NULL); put("status", h.status)
                    put("isFavorite", h.isFavorite); put("sortOrder", h.sortOrder)
                    put("trackingYear", h.trackingYear)
                })
            }
        })
        root.put("entries", JSONArray().apply {
            bundle.entries.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("habitId", e.habitId); put("trackingYear", e.trackingYear)
                    put("date", e.date); put("status", e.status)
                    put("value", e.value ?: JSONObject.NULL)
                    put("targetOverride", e.targetOverride ?: JSONObject.NULL)
                    put("unitOverride", e.unitOverride ?: JSONObject.NULL)
                    put("note", e.note); put("replacementTitle", e.replacementTitle)
                    put("sessionCount", e.sessionCount)
                })
            }
        })
        root.put("tasks", JSONArray().apply {
            bundle.tasks.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("trackingYear", t.trackingYear); put("date", t.date)
                    put("title", t.title); put("notes", t.notes); put("isCompleted", t.isCompleted)
                })
            }
        })
        root.put("moods", JSONArray().apply {
            bundle.moods.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("trackingYear", m.trackingYear); put("date", m.date)
                    put("mood", m.mood); put("note", m.note)
                })
            }
        })
        root.put("journals", JSONArray().apply {
            bundle.journals.forEach { j ->
                put(JSONObject().apply {
                    put("id", j.id); put("trackingYear", j.trackingYear); put("date", j.date)
                    put("wentWell", j.wentWell); put("couldImprove", j.couldImprove)
                    put("learned", j.learned); put("gratefulFor", j.gratefulFor)
                    put("tomorrowFocus", j.tomorrowFocus); put("freeformText", j.freeformText)
                })
            }
        })
        root.put("skills", JSONArray().apply {
            bundle.skills.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("name", s.name); put("description", s.description)
                    put("startingProficiency", s.startingProficiency); put("goal", s.goal)
                    put("resources", s.resources); put("targetYear", s.targetYear)
                    put("finalAssessment", s.finalAssessment); put("colorKey", s.colorKey)
                })
            }
        })
        root.put("sessions", JSONArray().apply {
            bundle.sessions.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("module", s.module); put("trackingYear", s.trackingYear)
                    put("date", s.date); put("durationMinutes", s.durationMinutes)
                    put("distanceKm", s.distanceKm); put("subjectOrSkill", s.subjectOrSkill)
                    put("subCategory", s.subCategory); put("notes", s.notes)
                    put("vocabularyAdded", s.vocabularyAdded)
                    put("expressionsLearned", s.expressionsLearned)
                })
            }
        })
        return root.toString(2)
    }

    suspend fun restoreFromJson(dao: ElevateDao, targetProfileId: String, jsonText: String): Result<Int> {
        return try {
            val root = JSONObject(jsonText)
            var restored = 0
            root.optJSONArray("habits")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val endOpt = if (o.isNull("endDate")) null else o.optString("endDate").takeIf { it.isNotBlank() }
                    dao.upsertHabit(
                        HabitEntity(
                            id = o.getString("id"),
                            profileId = targetProfileId,
                            name = o.getString("name"),
                            description = o.optString("description"),
                            category = o.optString("category", "General"),
                            type = o.optString("type", "YES_NO"),
                            unit = o.optString("unit", ""),
                            targetValue = o.optDouble("targetValue", 1.0),
                            isLowerBetter = o.optBoolean("isLowerBetter", false),
                            iconKey = o.optString("iconKey", "check"),
                            colorKey = o.optString("colorKey", "cyan"),
                            weekdaysMask = o.optInt("weekdaysMask", 127),
                            startDate = o.optString("startDate", "2027-01-01"),
                            endDate = endOpt,
                            status = o.optString("status", "ACTIVE"),
                            isFavorite = o.optBoolean("isFavorite", false),
                            sortOrder = o.optInt("sortOrder", i),
                            trackingYear = o.optInt("trackingYear", 2027),
                            pendingSync = true
                        )
                    )
                    restored++
                }
            }
            root.optJSONArray("entries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertDailyEntry(
                        DailyEntryEntity(
                            id = o.getString("id"),
                            profileId = targetProfileId,
                            habitId = o.getString("habitId"),
                            trackingYear = o.optInt("trackingYear", 2027),
                            date = o.getString("date"),
                            status = o.getString("status"),
                            value = if (o.isNull("value")) null else o.optDouble("value"),
                            targetOverride = if (o.isNull("targetOverride")) null else o.optDouble("targetOverride"),
                            unitOverride = if (o.isNull("unitOverride")) null else o.optString("unitOverride"),
                            note = o.optString("note"),
                            replacementTitle = o.optString("replacementTitle"),
                            sessionCount = o.optInt("sessionCount", 0),
                            pendingSync = true
                        )
                    )
                    restored++
                }
            }
            root.optJSONArray("tasks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertTask(
                        DailyTaskEntity(
                            id = o.getString("id"),
                            profileId = targetProfileId,
                            trackingYear = o.optInt("trackingYear", 2027),
                            date = o.getString("date"),
                            title = o.getString("title"),
                            notes = o.optString("notes"),
                            isCompleted = o.optBoolean("isCompleted", false),
                            pendingSync = true
                        )
                    )
                    restored++
                }
            }
            root.optJSONArray("moods")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertMood(
                        MoodEntryEntity(
                            id = o.getString("id"),
                            profileId = targetProfileId,
                            trackingYear = o.optInt("trackingYear", 2027),
                            date = o.getString("date"),
                            mood = o.getString("mood"),
                            note = o.optString("note"),
                            pendingSync = true
                        )
                    )
                    restored++
                }
            }
            root.optJSONArray("journals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertJournalEntry(
                        JournalEntryEntity(
                            id = o.getString("id"),
                            profileId = targetProfileId,
                            trackingYear = o.optInt("trackingYear", 2027),
                            date = o.getString("date"),
                            wentWell = o.optString("wentWell"),
                            couldImprove = o.optString("couldImprove"),
                            learned = o.optString("learned"),
                            gratefulFor = o.optString("gratefulFor"),
                            tomorrowFocus = o.optString("tomorrowFocus"),
                            freeformText = o.optString("freeformText"),
                            pendingSync = true
                        )
                    )
                    restored++
                }
            }
            root.optJSONArray("sessions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertPracticeSession(
                        PracticeSessionEntity(
                            id = o.getString("id"),
                            profileId = targetProfileId,
                            module = o.getString("module"),
                            trackingYear = o.optInt("trackingYear", 2027),
                            date = o.getString("date"),
                            durationMinutes = o.optInt("durationMinutes", 0),
                            distanceKm = o.optDouble("distanceKm", 0.0),
                            subjectOrSkill = o.optString("subjectOrSkill"),
                            subCategory = o.optString("subCategory"),
                            notes = o.optString("notes"),
                            vocabularyAdded = o.optString("vocabularyAdded"),
                            expressionsLearned = o.optString("expressionsLearned"),
                            pendingSync = true
                        )
                    )
                    restored++
                }
            }
            Result.success(restored)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun escapeCsv(raw: String): String {
        val clean = raw.replace("\n", " ").replace("\r", " ")
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else clean
    }
}
