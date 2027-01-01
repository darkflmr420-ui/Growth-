package com.example.domain

import com.example.data.local.AchievementEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitVersionEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TrackingYearEntity
import com.example.data.model.HabitLifecycleStatus
import com.example.data.model.HabitType
import com.example.data.model.ReminderType

data class QuoteItem(
    val id: String,
    val text: String,
    val author: String,
    val theme: String
)

object SeedData {
    const val PROFILE_PRIYANSH = "profile_priyansh"
    const val PROFILE_PARAMJEET = "profile_paramjeet"

    fun initialProfiles(): List<ProfileEntity> = listOf(
        ProfileEntity(
            id = PROFILE_PRIYANSH,
            name = "PRIYANSH",
            tagline = "Consistency, clarity & daily craft",
            accentColorKey = "cyan",
            avatarKey = "priyansh",
            targetYear = 2027
        ),
        ProfileEntity(
            id = PROFILE_PARAMJEET,
            name = "PARAMJEET",
            tagline = "Discipline, momentum & mastery",
            accentColorKey = "orange",
            avatarKey = "paramjeet",
            targetYear = 2027
        )
    )

    fun initialTrackingYear(profileId: String, year: Int = 2027): TrackingYearEntity =
        TrackingYearEntity(
            id = "yr_${profileId}_$year",
            profileId = profileId,
            year = year,
            isActive = true
        )

    fun initialHabitsForProfile(profileId: String, year: Int = 2027): List<HabitEntity> {
        val start = "$year-01-01"
        val prefix = "${profileId}_${year}"
        return listOf(
            HabitEntity(
                id = "${prefix}_screen_time",
                profileId = profileId,
                name = "Screen Time",
                description = "Keep non-study screen time at or below 5 hours. Exclude study usage when logging separately.",
                category = "Wellness",
                type = HabitType.NUMERIC.name,
                unit = "hrs",
                targetValue = 5.0,
                isLowerBetter = true,
                iconKey = "phone",
                colorKey = "orange",
                weekdaysMask = 127,
                startDate = start,
                sortOrder = 0,
                trackingYear = year
            ),
            HabitEntity(
                id = "${prefix}_sleep",
                profileId = profileId,
                name = "Sleep Tracking",
                description = "Flexible personal sleep goal with bedtime, wake-up time, and consistency notes.",
                category = "Wellness",
                type = HabitType.DURATION.name,
                unit = "hrs",
                targetValue = 8.0,
                isLowerBetter = false,
                iconKey = "sleep",
                colorKey = "indigo",
                weekdaysMask = 127,
                startDate = start,
                sortOrder = 1,
                trackingYear = year
            ),
            HabitEntity(
                id = "${prefix}_walking",
                profileId = profileId,
                name = "Walking",
                description = "Target 5 km daily walk. Rest or alternative movement is always respected.",
                category = "Fitness",
                type = HabitType.NUMERIC.name,
                unit = "km",
                targetValue = 5.0,
                iconKey = "walk",
                colorKey = "teal",
                weekdaysMask = 127,
                startDate = start,
                sortOrder = 2,
                trackingYear = year
            ),
            HabitEntity(
                id = "${prefix}_nutrition",
                profileId = profileId,
                name = "Nutrition",
                description = "Track added sugar, sugary drinks, highly processed foods, and mindful meal consistency.",
                category = "Wellness",
                type = HabitType.RATING.name,
                unit = "pts",
                targetValue = 4.0,
                iconKey = "nutrition",
                colorKey = "emerald",
                weekdaysMask = 127,
                startDate = start,
                sortOrder = 3,
                trackingYear = year
            ),
            HabitEntity(
                id = "${prefix}_workout",
                profileId = profileId,
                name = "Workout",
                description = "Initial target 60 minutes. Log activity type, duration, notes, or intentional recovery rest.",
                category = "Fitness",
                type = HabitType.DURATION.name,
                unit = "min",
                targetValue = 60.0,
                iconKey = "workout",
                colorKey = "cyan",
                weekdaysMask = 127,
                startDate = start,
                sortOrder = 4,
                trackingYear = year
            ),
            HabitEntity(
                id = "${prefix}_study",
                profileId = profileId,
                name = "Study",
                description = "Target 2–3 hours daily (default 150 min). Log subjects, sessions, and notes.",
                category = "Learning",
                type = HabitType.DURATION.name,
                unit = "min",
                targetValue = 150.0,
                secondaryTarget = 180.0,
                iconKey = "study",
                colorKey = "blue",
                weekdaysMask = 127,
                startDate = start,
                sortOrder = 5,
                trackingYear = year
            ),
            HabitEntity(
                id = "${prefix}_skill",
                profileId = profileId,
                name = "Learn a New Skill",
                description = "Work steadily toward meaningful skill projects and milestones by Dec 31, $year.",
                category = "Growth",
                type = HabitType.MILESTONE.name,
                unit = "steps",
                targetValue = 1.0,
                iconKey = "skill",
                colorKey = "cyan",
                weekdaysMask = 127,
                startDate = start,
                sortOrder = 6,
                trackingYear = year
            ),
            HabitEntity(
                id = "${prefix}_english",
                profileId = profileId,
                name = "Basic Spoken English",
                description = "Daily spoken English practice — speaking aloud, expressions, pronunciation, and conversation.",
                category = "Communication",
                type = HabitType.DURATION.name,
                unit = "min",
                targetValue = 30.0,
                iconKey = "mic",
                colorKey = "teal",
                weekdaysMask = 127,
                startDate = start,
                sortOrder = 7,
                trackingYear = year
            ),
            HabitEntity(
                id = "${prefix}_communication",
                profileId = profileId,
                name = "Communication Skills",
                description = "Develop fluency, vocabulary, confidence, active listening, and presentation clarity.",
                category = "Communication",
                type = HabitType.DURATION.name,
                unit = "min",
                targetValue = 20.0,
                iconKey = "forum",
                colorKey = "amber",
                weekdaysMask = 127,
                startDate = start,
                sortOrder = 8,
                trackingYear = year
            )
        )
    }

    fun initialVersionsForHabits(habits: List<HabitEntity>): List<HabitVersionEntity> =
        habits.map { habit ->
            HabitVersionEntity(
                id = "ver_${habit.id}_1",
                habitId = habit.id,
                profileId = habit.profileId,
                effectiveFromDate = habit.startDate,
                effectiveToDate = habit.endDate,
                name = habit.name,
                targetValue = habit.targetValue,
                unit = habit.unit,
                weekdaysMask = habit.weekdaysMask,
                status = HabitLifecycleStatus.ACTIVE.name,
                revision = 1
            )
        }

    fun initialReminders(profileId: String): List<ReminderEntity> =
        ReminderType.entries.map { type ->
            ReminderEntity(
                id = "rem_${profileId}_${type.name}",
                profileId = profileId,
                type = type.name,
                title = type.label,
                hour = type.defaultHour,
                minute = type.defaultMinute,
                weekdaysMask = 127,
                isEnabled = false
            )
        }

    fun initialAchievements(profileId: String): List<AchievementEntity> = listOf(
        AchievementEntity(
            id = "ach_${profileId}_first_check",
            profileId = profileId,
            code = "FIRST_COMPLETION",
            title = "First Step Logged",
            description = "Completed your very first habit entry.",
            iconKey = "flag"
        ),
        AchievementEntity(
            id = "ach_${profileId}_streak_7",
            profileId = profileId,
            code = "STREAK_7",
            title = "Seven-Day Rhythm",
            description = "Maintained a 7-day consistency streak on any habit.",
            iconKey = "streak"
        ),
        AchievementEntity(
            id = "ach_${profileId}_streak_30",
            profileId = profileId,
            code = "STREAK_30",
            title = "Thirty-Day Momentum",
            description = "Sustained a 30-day streak with grace and steadiness.",
            iconKey = "flame"
        ),
        AchievementEntity(
            id = "ach_${profileId}_study_10h",
            profileId = profileId,
            code = "STUDY_10H",
            title = "Deep Focus 10h",
            description = "Logged 10 total hours of study sessions.",
            iconKey = "study"
        ),
        AchievementEntity(
            id = "ach_${profileId}_english_5h",
            profileId = profileId,
            code = "ENGLISH_5H",
            title = "Confident Voice",
            description = "Practiced 5 hours of spoken English & communication.",
            iconKey = "mic"
        ),
        AchievementEntity(
            id = "ach_${profileId}_first_milestone",
            profileId = profileId,
            code = "FIRST_MILESTONE",
            title = "Skill Milestone",
            description = "Completed your first skill-building milestone.",
            iconKey = "skill"
        ),
        AchievementEntity(
            id = "ach_${profileId}_journal_5",
            profileId = profileId,
            code = "JOURNAL_5",
            title = "Reflective Mind",
            description = "Saved 5 private daily journal reflections.",
            iconKey = "journal"
        ),
        AchievementEntity(
            id = "ach_${profileId}_completions_100",
            profileId = profileId,
            code = "COMPLETIONS_100",
            title = "Century of Effort",
            description = "Logged 100 total completed habit entries.",
            iconKey = "trophy"
        ),
        AchievementEntity(
            id = "ach_${profileId}_walk_50km",
            profileId = profileId,
            code = "WALK_50KM",
            title = "50 km Trail",
            description = "Recorded 50 km of cumulative walking distance.",
            iconKey = "walk"
        ),
        AchievementEntity(
            id = "ach_${profileId}_month_80",
            profileId = profileId,
            code = "MONTH_80",
            title = "Strong Month",
            description = "Reached 80% completion across at least 20 eligible entries in a month.",
            iconKey = "calendar"
        )
    )

    // Original reflective quotes (no copyrighted collections)
    val ORIGINAL_QUOTES: List<QuoteItem> = listOf(
        QuoteItem("q1", "Small promises kept daily quietly build a different year.", "Elevate Daily Note", "Consistency"),
        QuoteItem("q2", "Rest is part of the rhythm, never a reversal of progress.", "Elevate Daily Note", "Balance"),
        QuoteItem("q3", "Clarity arrives when you measure effort honestly instead of judging yourself.", "Elevate Daily Note", "Mindset"),
        QuoteItem("q4", "Speak the sentence even if it feels imperfect; fluency follows repetition.", "Elevate Daily Note", "Communication"),
        QuoteItem("q5", "One focused hour of building teaches more than ten hours of planning.", "Elevate Daily Note", "Skill"),
        QuoteItem("q6", "Protect your mornings and the rest of the day finds its posture.", "Elevate Daily Note", "Focus"),
        QuoteItem("q7", "You do not need an extraordinary day to make meaningful progress.", "Elevate Daily Note", "Habits"),
        QuoteItem("q8", "Direction matters more than speed; check your compass gently each week.", "Elevate Daily Note", "Growth"),
        QuoteItem("q9", "Every logged session is quiet evidence that you are showing up.", "Elevate Daily Note", "Momentum"),
        QuoteItem("q10", "Listen with patience, write with honesty, and refine one idea at a time.", "Elevate Daily Note", "Craft"),
        QuoteItem("q11", "Your future confidence is assembled from today's modest repetitions.", "Elevate Daily Note", "Discipline"),
        QuoteItem("q12", "Track patterns to learn from them, not to punish a single tired afternoon.", "Elevate Daily Note", "Perspective")
    )

    fun quoteForDate(isoDate: String): QuoteItem {
        val doy = DateUtil.dayOfYear(isoDate)
        return ORIGINAL_QUOTES[doy % ORIGINAL_QUOTES.size]
    }
}
