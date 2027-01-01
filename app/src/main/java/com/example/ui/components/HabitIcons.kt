package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.MoodBad
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.SentimentNeutral
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SentimentVeryDissatisfied
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.MoodType

fun habitIconForKey(key: String): ImageVector = when (key.lowercase()) {
    "phone", "screen" -> Icons.Outlined.PhoneAndroid
    "sleep", "bed" -> Icons.Outlined.Bedtime
    "walk", "walking" -> Icons.Outlined.DirectionsWalk
    "nutrition", "food" -> Icons.Outlined.Restaurant
    "workout", "fitness" -> Icons.Outlined.FitnessCenter
    "study", "book" -> Icons.Outlined.MenuBook
    "skill", "bulb" -> Icons.Outlined.Lightbulb
    "mic", "english" -> Icons.Outlined.Mic
    "forum", "communication" -> Icons.Outlined.Forum
    "water" -> Icons.Outlined.WaterDrop
    "journal" -> Icons.Outlined.Book
    "star" -> Icons.Outlined.Star
    "growth" -> Icons.Outlined.AutoGraph
    "flag" -> Icons.Outlined.Flag
    "streak", "flame" -> Icons.Outlined.LocalFireDepartment
    "trophy" -> Icons.Outlined.EmojiEvents
    "calendar" -> Icons.Outlined.CalendarMonth
    "mind" -> Icons.Outlined.Psychology
    else -> Icons.Outlined.CheckCircle
}

fun moodIconFor(mood: MoodType): ImageVector = when (mood) {
    MoodType.VERY_HAPPY -> Icons.Outlined.SentimentVerySatisfied
    MoodType.ENERGETIC -> Icons.Outlined.Bolt
    MoodType.HAPPY -> Icons.Outlined.SentimentSatisfied
    MoodType.NEUTRAL -> Icons.Outlined.SentimentNeutral
    MoodType.TIRED -> Icons.Outlined.Bedtime
    MoodType.UNMOTIVATED -> Icons.Outlined.MoodBad
    MoodType.STRESSED -> Icons.Outlined.Thunderstorm
    MoodType.SAD -> Icons.Outlined.SentimentDissatisfied
}

val HABIT_ICON_KEYS = listOf(
    "check", "phone", "sleep", "walk", "nutrition",
    "workout", "study", "skill", "mic", "forum", "water", "star"
)

val HABIT_COLOR_KEYS = listOf(
    "cyan", "teal", "orange", "blue", "emerald", "indigo", "rose", "lime"
)
