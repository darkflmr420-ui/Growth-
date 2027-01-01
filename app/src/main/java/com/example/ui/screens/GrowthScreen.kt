package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.JournalEntryEntity
import com.example.data.local.PracticeSessionEntity
import com.example.data.local.SkillEntity
import com.example.data.local.SkillMilestoneEntity
import com.example.domain.DateUtil
import com.example.domain.HabitCalculator
import com.example.ui.components.ElevateCard
import com.example.ui.components.MetricBadge
import com.example.ui.components.SectionHeader
import com.example.ui.state.ProfileWorkspaceState
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.resolveAccentColor

enum class GrowthSubTab(val label: String) {
    OVERVIEW("Overview"),
    SKILLS("Skills"),
    ENGLISH("English & Comm"),
    MOOD("Mood"),
    JOURNAL("Journal"),
    ACHIEVEMENTS("Achievements")
}

@Composable
fun GrowthScreen(
    workspace: ProfileWorkspaceState,
    selectedYear: Int,
    selectedDate: String,
    activeTab: GrowthSubTab,
    preserveStreakOnSkipExempt: Boolean,
    onSelectTab: (GrowthSubTab) -> Unit,
    onSaveSkill: (SkillEntity) -> Unit,
    onDeleteSkill: (String) -> Unit,
    onSaveMilestone: (SkillMilestoneEntity) -> Unit,
    onSaveSession: (PracticeSessionEntity) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSaveMood: (String, String, String) -> Unit,
    onSaveJournal: (JournalEntryEntity, Boolean) -> Unit,
    onDeleteJournal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ElevateThemeTokens.colors
    val profile = workspace.activeProfile ?: return

    Column(
        modifier = modifier.fillMaxSize().background(colors.canvas)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            Text("My Growth", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Personal development across skills, communication, mood & reflection",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GrowthSubTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { onSelectTab(tab) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }

        when (activeTab) {
            GrowthSubTab.OVERVIEW -> {
                GrowthOverviewContent(
                    workspace = workspace,
                    selectedYear = selectedYear,
                    preserveStreakOnSkipExempt = preserveStreakOnSkipExempt,
                    onJumpToTab = onSelectTab
                )
            }
            GrowthSubTab.SKILLS -> {
                SkillsModuleContent(
                    profileId = profile.id,
                    selectedYear = selectedYear,
                    skills = workspace.skills,
                    milestones = workspace.milestones,
                    sessions = workspace.sessions.filter { it.module == "SKILL" },
                    onSaveSkill = onSaveSkill,
                    onDeleteSkill = onDeleteSkill,
                    onSaveMilestone = onSaveMilestone,
                    onSaveSession = onSaveSession
                )
            }
            GrowthSubTab.ENGLISH -> {
                EnglishModuleContent(
                    profileId = profile.id,
                    selectedYear = selectedYear,
                    selectedDate = selectedDate,
                    sessions = workspace.sessions.filter {
                        it.module == "ENGLISH" || it.module == "COMMUNICATION"
                    },
                    onSaveSession = onSaveSession,
                    onDeleteSession = onDeleteSession
                )
            }
            GrowthSubTab.MOOD -> {
                MoodModuleContent(
                    selectedYear = selectedYear,
                    selectedDate = selectedDate,
                    moods = workspace.moods,
                    onSaveMood = onSaveMood
                )
            }
            GrowthSubTab.JOURNAL -> {
                JournalModuleContent(
                    profileId = profile.id,
                    selectedYear = selectedYear,
                    selectedDate = selectedDate,
                    journals = workspace.journals,
                    onSaveJournal = onSaveJournal,
                    onDeleteJournal = onDeleteJournal
                )
            }
            GrowthSubTab.ACHIEVEMENTS -> {
                AchievementsModuleContent(
                    workspace = workspace,
                    selectedYear = selectedYear,
                    preserveStreakOnSkipExempt = preserveStreakOnSkipExempt
                )
            }
        }
    }
}

@Composable
private fun GrowthOverviewContent(
    workspace: ProfileWorkspaceState,
    selectedYear: Int,
    preserveStreakOnSkipExempt: Boolean,
    onJumpToTab: (GrowthSubTab) -> Unit
) {
    val colors = ElevateThemeTokens.colors
    val realToday = DateUtil.todayIso()
    val yearHabits = workspace.habits.filter { it.trackingYear == selectedYear }
    val yearEntries = workspace.entries.filter { it.trackingYear == selectedYear }
    val yearStats = HabitCalculator.computeStatsForDates(
        yearHabits, workspace.versions, yearEntries, DateUtil.datesInYear(selectedYear), realToday
    )
    val weekStats = HabitCalculator.computeStatsForDates(
        yearHabits, workspace.versions, yearEntries, DateUtil.weekDatesContaining(DateUtil.defaultDateForYear(selectedYear)), realToday
    )
    val engMins = workspace.sessions.filter {
        it.trackingYear == selectedYear && (it.module == "ENGLISH" || it.module == "COMMUNICATION")
    }.sumOf { it.durationMinutes }
    val studyMins = workspace.sessions.filter { it.trackingYear == selectedYear && it.module == "STUDY" }
        .sumOf { it.durationMinutes }
    val completedMilestones = workspace.milestones.count { it.isCompleted }
    val unlockedCount = workspace.achievements.count { it.isUnlocked }
    val bestStreak = yearHabits.maxOfOrNull {
        HabitCalculator.computeStreakForHabit(it, workspace.versions, yearEntries, preserveStreakOnSkipExempt, realToday).bestStreak
    } ?: 0

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevateCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)) {
                Text(
                    text = "No single number defines your growth",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "ELEVATE tracks habits, skills built, conversations practiced, and reflections separately so you see real progress across every dimension.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBadge("This Week", "${weekStats.percentageInt}%", resolveAccentColor("cyan"), Modifier.weight(1f))
                    MetricBadge("$selectedYear Rate", "${yearStats.percentageInt}%", resolveAccentColor("teal"), Modifier.weight(1f))
                    MetricBadge("Best Streak", "${bestStreak}d", resolveAccentColor("orange"), Modifier.weight(1f))
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ElevateCard(modifier = Modifier.weight(1f), onClick = { onJumpToTab(GrowthSubTab.SKILLS) }) {
                    androidx.compose.material3.Icon(Icons.Outlined.Lightbulb, contentDescription = "Skills", tint = resolveAccentColor("cyan"))
                    Spacer(Modifier.height(8.dp))
                    Text("Skills", style = MaterialTheme.typography.titleSmall)
                    Text("${workspace.skills.size} tracked · $completedMilestones milestones", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
                ElevateCard(modifier = Modifier.weight(1f), onClick = { onJumpToTab(GrowthSubTab.ENGLISH) }) {
                    androidx.compose.material3.Icon(Icons.Outlined.Mic, contentDescription = "English", tint = resolveAccentColor("teal"))
                    Spacer(Modifier.height(8.dp))
                    Text("English & Comm", style = MaterialTheme.typography.titleSmall)
                    Text("${engMins / 60}h ${engMins % 60}m logged", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ElevateCard(modifier = Modifier.weight(1f), onClick = { onJumpToTab(GrowthSubTab.MOOD) }) {
                    androidx.compose.material3.Icon(Icons.Outlined.Mood, contentDescription = "Mood", tint = resolveAccentColor("amber"))
                    Spacer(Modifier.height(8.dp))
                    Text("Mood Log", style = MaterialTheme.typography.titleSmall)
                    Text("${workspace.moods.size} check-ins", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
                ElevateCard(modifier = Modifier.weight(1f), onClick = { onJumpToTab(GrowthSubTab.JOURNAL) }) {
                    androidx.compose.material3.Icon(Icons.Outlined.Book, contentDescription = "Journal", tint = resolveAccentColor("blue"))
                    Spacer(Modifier.height(8.dp))
                    Text("Journal", style = MaterialTheme.typography.titleSmall)
                    Text("${workspace.journals.size} reflections", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
            }
        }

        item {
            ElevateCard(onClick = { onJumpToTab(GrowthSubTab.ACHIEVEMENTS) }) {
                SectionHeader(
                    title = "Achievements & Study",
                    subtitle = "$unlockedCount/${workspace.achievements.size} unlocked · Study logged: ${studyMins / 60}h ${studyMins % 60}m",
                    actionLabel = "View",
                    onAction = { onJumpToTab(GrowthSubTab.ACHIEVEMENTS) }
                )
            }
        }
    }
}
