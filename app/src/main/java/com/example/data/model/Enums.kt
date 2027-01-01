package com.example.data.model

enum class HabitType(val label: String, val defaultUnit: String) {
    YES_NO("Yes / No", ""),
    NUMERIC("Numeric Target", "units"),
    DURATION("Duration", "min"),
    MULTI_SESSION("Multiple Sessions", "sessions"),
    RATING("Rating (1–5)", "pts"),
    MILESTONE("Milestone", "steps")
}

enum class HabitLifecycleStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    ARCHIVED("Archived")
}

enum class DailyHabitStatus(val label: String, val shortCode: String) {
    COMPLETED("Completed", "✓"),
    INCOMPLETE("Incomplete", "×"),
    SKIPPED("Skipped", "S"),
    EXEMPTED("Exempted", "E"),
    MODIFIED("Modified", "M"),
    NOT_SCHEDULED("Not Scheduled", "—"),
    NO_RECORD("No Record", "·")
}

enum class MoodType(val label: String, val score: Int, val colorKey: String) {
    VERY_HAPPY("Very Happy", 5, "emerald"),
    ENERGETIC("Energetic", 5, "cyan"),
    HAPPY("Happy", 4, "teal"),
    NEUTRAL("Neutral", 3, "blue"),
    TIRED("Tired", 2, "amber"),
    UNMOTIVATED("Unmotivated", 2, "orange"),
    STRESSED("Stressed", 1, "rose"),
    SAD("Sad", 1, "indigo")
}

enum class PracticeModule(val label: String) {
    STUDY("Study"),
    WALKING("Walking"),
    WORKOUT("Workout"),
    SKILL("Skill Learning"),
    ENGLISH("Spoken English"),
    COMMUNICATION("Communication")
}

enum class ReminderType(val label: String, val defaultHour: Int, val defaultMinute: Int) {
    STUDY("Study Session", 9, 0),
    WALKING("Daily Walk", 7, 30),
    WORKOUT("Workout", 18, 0),
    SKILL("Skill Practice", 19, 30),
    ENGLISH("English Speaking", 20, 15),
    REFLECTION("Evening Reflection", 21, 30),
    REVIEW("Daily Progress Review", 22, 0)
}

enum class EditScope {
    FROM_DATE_ONWARD,
    DATE_RANGE,
    ENTIRE_FUTURE
}
