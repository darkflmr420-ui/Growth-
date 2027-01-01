package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.model.MoodType
import com.example.domain.DateUtil
import com.example.domain.HabitCalculator
import com.example.ui.components.ChartDatum
import com.example.ui.components.ElevateCard
import com.example.ui.components.HorizontalProgressBarRow
import com.example.ui.components.InteractiveLineChart
import com.example.ui.components.MetricBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.habitIconForKey
import com.example.ui.components.moodIconFor
import com.example.ui.state.ProfileWorkspaceState
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.resolveAccentColor
import kotlinx.coroutines.delay

@Composable
fun MoodModuleContent(
    selectedYear: Int,
    selectedDate: String,
    moods: List<MoodEntryEntity>,
    onSaveMood: (String, String, String) -> Unit
) {
    val colors = ElevateThemeTokens.colors
    val existing = moods.firstOrNull { it.date == selectedDate }
    var selectedMood by remember(existing, selectedDate) {
        mutableStateOf(
            existing?.let { e -> MoodType.entries.firstOrNull { it.name == e.mood } }
        )
    }
    var note by remember(existing, selectedDate) { mutableStateOf(existing?.note ?: "") }
    val yearMoods = moods.filter { it.trackingYear == selectedYear }

    val monthlyTrend = (1..12).map { m ->
        val mList = yearMoods.filter { DateUtil.monthOf(it.date) == m }
        val avg = if (mList.isEmpty()) 0f else mList.map { e ->
            (MoodType.entries.firstOrNull { it.name == e.mood }?.score ?: 3).toFloat()
        }.average().toFloat()
        ChartDatum(DateUtil.monthShortName(m), avg, "${mList.size} logs")
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevateCard {
                SectionHeader(
                    title = "How are you feeling?",
                    subtitle = "Private & optional check-in for ${DateUtil.prettyDate(selectedDate)}"
                )
                Spacer(Modifier.height(10.dp))
                val chunked = MoodType.entries.chunked(2)
                chunked.forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { mt ->
                            val isSel = selectedMood == mt
                            val col = resolveAccentColor(mt.colorKey)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) col.copy(alpha = 0.2f) else colors.surfaceElevated)
                                    .border(
                                        if (isSel) 1.5.dp else 1.dp,
                                        if (isSel) col else colors.outlineSubtle,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedMood = mt }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(moodIconFor(mt), contentDescription = mt.label, tint = col, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(mt.label, style = MaterialTheme.typography.bodySmall, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional context note") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        selectedMood?.let { onSaveMood(selectedDate, it.name, note.trim()) }
                    },
                    enabled = selectedMood != null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Mood Check-in")
                }
            }
        }

        if (yearMoods.isNotEmpty()) {
            item {
                ElevateCard {
                    SectionHeader(title = "$selectedYear Mood Distribution", subtitle = "Patterns are observational, not medical advice")
                    Spacer(Modifier.height(10.dp))
                    MoodType.entries.forEach { mt ->
                        val c = yearMoods.count { it.mood == mt.name }
                        if (c > 0) {
                            HorizontalProgressBarRow(
                                label = mt.label,
                                valueText = "$c",
                                fraction = c.toFloat() / yearMoods.size,
                                color = resolveAccentColor(mt.colorKey)
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    InteractiveLineChart(data = monthlyTrend, maxValueOverride = 5f, unitSuffix = "/5", accentColor = resolveAccentColor("teal"))
                }
            }
        }
    }
}

@Composable
fun JournalModuleContent(
    profileId: String,
    selectedYear: Int,
    selectedDate: String,
    journals: List<JournalEntryEntity>,
    onSaveJournal: (JournalEntryEntity, Boolean) -> Unit,
    onDeleteJournal: (String) -> Unit
) {
    val colors = ElevateThemeTokens.colors
    val existing = journals.firstOrNull { it.date == selectedDate }
    var wentWell by remember(selectedDate, existing?.id) { mutableStateOf(existing?.wentWell ?: "") }
    var couldImprove by remember(selectedDate, existing?.id) { mutableStateOf(existing?.couldImprove ?: "") }
    var learned by remember(selectedDate, existing?.id) { mutableStateOf(existing?.learned ?: "") }
    var gratefulFor by remember(selectedDate, existing?.id) { mutableStateOf(existing?.gratefulFor ?: "") }
    var tomorrowFocus by remember(selectedDate, existing?.id) { mutableStateOf(existing?.tomorrowFocus ?: "") }
    var freeform by remember(selectedDate, existing?.id) { mutableStateOf(existing?.freeformText ?: "") }
    var privacyHidden by remember(selectedDate, existing?.id) { mutableStateOf(existing?.isPrivacyHidden ?: false) }
    var search by remember { mutableStateOf("") }

    // Auto-save debounce when user edits
    LaunchedEffect(wentWell, couldImprove, learned, gratefulFor, tomorrowFocus, freeform, privacyHidden) {
        val hasContent = listOf(wentWell, couldImprove, learned, gratefulFor, tomorrowFocus, freeform).any { it.isNotBlank() }
        if (!hasContent) return@LaunchedEffect
        delay(1200)
        onSaveJournal(
            JournalEntryEntity(
                id = existing?.id ?: "jrn_${profileId}_$selectedDate",
                profileId = profileId,
                trackingYear = DateUtil.yearOf(selectedDate),
                date = selectedDate,
                wentWell = wentWell,
                couldImprove = couldImprove,
                learned = learned,
                gratefulFor = gratefulFor,
                tomorrowFocus = tomorrowFocus,
                freeformText = freeform,
                isPrivacyHidden = privacyHidden
            ),
            true
        )
    }

    val history = journals.filter {
        search.isBlank() ||
            it.date.contains(search) ||
            it.wentWell.contains(search, ignoreCase = true) ||
            it.learned.contains(search, ignoreCase = true) ||
            it.freeformText.contains(search, ignoreCase = true)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevateCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Reflection · ${DateUtil.prettyDate(selectedDate)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Auto-saves privately to this profile", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                    IconButton(onClick = { privacyHidden = !privacyHidden }) {
                        Icon(
                            if (privacyHidden) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = "Toggle privacy mask",
                            tint = if (privacyHidden) MaterialTheme.colorScheme.tertiary else colors.textMuted
                        )
                    }
                }
                if (privacyHidden) {
                    Spacer(Modifier.height(8.dp))
                    Text("Journal content hidden for privacy. Tap the lock icon to reveal and edit.", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                } else {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = wentWell, onValueChange = { wentWell = it }, label = { Text("1. What went well today?") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = couldImprove, onValueChange = { couldImprove = it }, label = { Text("2. What could I improve?") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = learned, onValueChange = { learned = it }, label = { Text("3. What did I learn?") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = gratefulFor, onValueChange = { gratefulFor = it }, label = { Text("4. What am I grateful for?") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = tomorrowFocus, onValueChange = { tomorrowFocus = it }, label = { Text("5. What is my focus for tomorrow?") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = freeform, onValueChange = { freeform = it }, label = { Text("Freeform reflection") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveJournal(
                                JournalEntryEntity(
                                    id = existing?.id ?: "jrn_${profileId}_$selectedDate",
                                    profileId = profileId,
                                    trackingYear = DateUtil.yearOf(selectedDate),
                                    date = selectedDate,
                                    wentWell = wentWell.trim(),
                                    couldImprove = couldImprove.trim(),
                                    learned = learned.trim(),
                                    gratefulFor = gratefulFor.trim(),
                                    tomorrowFocus = tomorrowFocus.trim(),
                                    freeformText = freeform.trim(),
                                    isPrivacyHidden = privacyHidden
                                ),
                                false
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Reflection") }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search journal history...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(history, key = { it.id }) { j ->
            ElevateCard(contentPadding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(DateUtil.prettyDate(j.date), style = MaterialTheme.typography.titleSmall, fontFamily = MonoFontFamily)
                        val snippet = if (j.isPrivacyHidden) "Hidden entry" else listOf(j.wentWell, j.learned, j.freeformText).firstOrNull { it.isNotBlank() } ?: "Empty reflection"
                        Text(snippet, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 2)
                    }
                    IconButton(onClick = { onDeleteJournal(j.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete journal", tint = colors.textSubtle, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsModuleContent(
    workspace: ProfileWorkspaceState,
    selectedYear: Int,
    preserveStreakOnSkipExempt: Boolean
) {
    val colors = ElevateThemeTokens.colors
    val realToday = DateUtil.todayIso()
    val yearHabits = workspace.habits.filter { it.trackingYear == selectedYear }
    val yearEntries = workspace.entries.filter { it.trackingYear == selectedYear }
    val streaks = yearHabits.map {
        HabitCalculator.computeStreakForHabit(it, workspace.versions, yearEntries, preserveStreakOnSkipExempt, realToday)
    }.sortedByDescending { it.currentStreak }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevateCard {
                SectionHeader(
                    title = "Consistency Streaks",
                    subtitle = if (preserveStreakOnSkipExempt) "Skipped & exempted preserve your rhythm" else "Strict consecutive completions"
                )
                Spacer(Modifier.height(10.dp))
                streaks.take(4).forEach { s ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.habitName, style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill("Now ${s.currentStreak}d", resolveAccentColor(s.colorKey))
                            StatusPill("Best ${s.bestStreak}d", colors.textMuted)
                        }
                    }
                }
            }
        }

        items(workspace.achievements, key = { it.id }) { ach ->
            val unlocked = ach.isUnlocked
            ElevateCard(
                borderColor = if (unlocked) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f) else colors.outlineSubtle,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (unlocked) MaterialTheme.colorScheme.tertiaryContainer
                                else colors.surfaceElevated
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            habitIconForKey(ach.iconKey),
                            contentDescription = ach.title,
                            tint = if (unlocked) MaterialTheme.colorScheme.tertiary else colors.textSubtle,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ach.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(ach.description, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        if (unlocked && ach.unlockedDate != null) {
                            Text("Unlocked ${DateUtil.prettyDate(ach.unlockedDate)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                    if (unlocked) {
                        Icon(Icons.Outlined.EmojiEvents, contentDescription = "Unlocked", tint = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }
    }
}
