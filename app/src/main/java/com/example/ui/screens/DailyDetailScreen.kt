package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyNoteEntity
import com.example.data.local.DailyTaskEntity
import com.example.data.model.DailyHabitStatus
import com.example.data.model.MoodType
import com.example.domain.DateUtil
import com.example.domain.HabitCalculator
import com.example.domain.ResolvedDailyHabit
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.ElevateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.habitIconForKey
import com.example.ui.state.ProfileWorkspaceState
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.resolveAccentColor
import java.util.UUID

@Composable
fun DailyDetailScreen(
    workspace: ProfileWorkspaceState,
    date: String,
    onDateChange: (String) -> Unit,
    onBack: () -> Unit,
    onSaveEntry: (habitId: String, date: String, status: DailyHabitStatus, value: Double?, targetOverride: Double?, unitOverride: String?, note: String, replacement: String) -> Unit,
    onRemoveOccurrence: (habitId: String, date: String) -> Unit,
    onSaveTask: (DailyTaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSaveDailyNote: (DailyNoteEntity) -> Unit,
    onOpenJournalForDate: (String) -> Unit,
    onOpenMoodForDate: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = ElevateThemeTokens.colors
    val profile = workspace.activeProfile ?: return
    val year = DateUtil.yearOf(date)
    val realToday = remember { DateUtil.todayIso() }

    val habits = remember(workspace.habits, year) {
        workspace.habits.filter { it.trackingYear == year }
    }
    val entryMap = remember(workspace.entries) {
        workspace.entries.associateBy { it.habitId to it.date }
    }
    val resolvedList = remember(habits, workspace.versions, entryMap, date, realToday) {
        habits.map { h ->
            HabitCalculator.resolveDailyHabit(h, workspace.versions, entryMap[h.id to date], date, realToday)
        }
    }
    val stats = remember(resolvedList) { HabitCalculator.computeStats(resolvedList) }
    val tasks = remember(workspace.tasks, date) { workspace.tasks.filter { it.date == date } }
    val existingNote = remember(workspace.dailyNotes, date) {
        workspace.dailyNotes.firstOrNull { it.date == date }
    }
    val existingMood = remember(workspace.moods, date) {
        workspace.moods.firstOrNull { it.date == date }
    }

    var editingHabit by remember { mutableStateOf<ResolvedDailyHabit?>(null) }
    var noteDraft by remember(existingNote, date) { mutableStateOf(existingNote?.note ?: "") }
    var bedtimeDraft by remember(existingNote, date) { mutableStateOf(existingNote?.sleepBedtime ?: "") }
    var wakeDraft by remember(existingNote, date) { mutableStateOf(existingNote?.sleepWakeTime ?: "") }
    var studyScreenExclDraft by remember(existingNote, date) {
        mutableStateOf(
            if ((existingNote?.studyExcludedScreenHours ?: 0.0) > 0.0)
                existingNote!!.studyExcludedScreenHours.toString() else ""
        )
    }
    var sugarDraft by remember(existingNote, date) { mutableStateOf(existingNote?.nutritionAddedSugar ?: "") }
    var sugaryDrinksDraft by remember(existingNote, date) {
        mutableStateOf((existingNote?.nutritionSugaryDrinks ?: 0).takeIf { it > 0 }?.toString() ?: "")
    }
    var newTaskTitle by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(colors.canvas)) {
        // Top Header with prev/next date controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onDateChange(DateUtil.addDays(date, -1)) }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Previous day", modifier = Modifier.size(18.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = DateUtil.prettyDate(date),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = DateUtil.dayName(date) + if (DateUtil.isFutureRelativeToToday(date, realToday)) " · Future" else "",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = colors.textMuted
                    )
                }
                IconButton(onClick = { onDateChange(DateUtil.addDays(date, 1)) }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Next day", modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(48.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Daily summary card
            item {
                ElevateCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedProgressRing(
                            progress = stats.percentage / 100f,
                            size = 80.dp,
                            strokeWidth = 7.dp,
                            centerSubtitle = "${stats.completed}/${stats.eligible}"
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Date-Independent Record",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Changes here affect only ${DateUtil.prettyShortDate(date)}. Past and future dates stay untouched.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill("Skipped: ${stats.skipped}", colors.skipped)
                                StatusPill("Exempt: ${stats.exempted}", colors.modified)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onOpenMoodForDate(date) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Mood, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            val moodLabel = existingMood?.let { m ->
                                MoodType.entries.firstOrNull { it.name == m.mood }?.label
                            } ?: "Log Mood"
                            Text(moodLabel, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenJournalForDate(date) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Book, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Journal", maxLines = 1)
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Scheduled & Logged Habits",
                    subtitle = "Tap any habit to customize target, value, replacement, or status"
                )
            }

            items(resolvedList, key = { it.effective.habit.id }) { resolved ->
                val habit = resolved.effective.habit
                val accent = resolveAccentColor(habit.colorKey)
                val statusColor = when (resolved.status) {
                    DailyHabitStatus.COMPLETED -> colors.completed
                    DailyHabitStatus.MODIFIED -> colors.modified
                    DailyHabitStatus.INCOMPLETE -> colors.lowProgress
                    DailyHabitStatus.SKIPPED, DailyHabitStatus.EXEMPTED -> colors.skipped
                    else -> colors.textMuted
                }
                ElevateCard(
                    onClick = { editingHabit = resolved },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            habitIconForKey(habit.iconKey),
                            contentDescription = resolved.effective.name,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(resolved.effective.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${HabitCalculator.formatValue(resolved.currentValue, resolved.unitForDate)} / ${HabitCalculator.formatValue(resolved.targetForDate, resolved.unitForDate)}" +
                                    if (!resolved.entry?.replacementTitle.isNullOrBlank()) " · Alt: ${resolved.entry?.replacementTitle}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                            if (!resolved.entry?.note.isNullOrBlank()) {
                                Text(
                                    text = resolved.entry?.note ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSubtle
                                )
                            }
                        }
                        StatusPill(resolved.status.label, statusColor)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Outlined.Tune, contentDescription = "Customize", tint = colors.textSubtle, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // One-time tasks for this date
            item {
                ElevateCard {
                    SectionHeader(title = "One-Time Tasks", subtitle = "Specific to ${DateUtil.prettyShortDate(date)}")
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newTaskTitle,
                            onValueChange = { newTaskTitle = it },
                            placeholder = { Text("Add task for this day") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (newTaskTitle.isNotBlank()) {
                                    onSaveTask(
                                        DailyTaskEntity(
                                            id = "task_${UUID.randomUUID().toString().take(10)}",
                                            profileId = profile.id,
                                            trackingYear = year,
                                            date = date,
                                            title = newTaskTitle.trim()
                                        )
                                    )
                                    newTaskTitle = ""
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add task", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    tasks.forEach { task ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = task.isCompleted,
                                onCheckedChange = { onSaveTask(task.copy(isCompleted = it)) }
                            )
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = colors.textSubtle, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Sleep / Screen time / Nutrition / Daily Note extras
            item {
                ElevateCard {
                    SectionHeader(
                        title = "Daily Wellness & Notes",
                        subtitle = "Optional sleep schedule, screen-time study exclusion & nutrition details"
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bedtimeDraft,
                            onValueChange = { bedtimeDraft = it },
                            label = { Text("Bedtime") },
                            placeholder = { Text("23:00") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = wakeDraft,
                            onValueChange = { wakeDraft = it },
                            label = { Text("Wake-up") },
                            placeholder = { Text("07:00") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = studyScreenExclDraft,
                            onValueChange = { studyScreenExclDraft = it },
                            label = { Text("Study screen hrs") },
                            placeholder = { Text("Excluded") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sugaryDrinksDraft,
                            onValueChange = { sugaryDrinksDraft = it },
                            label = { Text("Sugary drinks") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = sugarDraft,
                        onValueChange = { sugarDraft = it },
                        label = { Text("Added sugar / processed food note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        label = { Text("General daily note") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable {
                                onSaveDailyNote(
                                    DailyNoteEntity(
                                        id = existingNote?.id ?: "dn_${profile.id}_$date",
                                        profileId = profile.id,
                                        trackingYear = year,
                                        date = date,
                                        note = noteDraft.trim(),
                                        studyExcludedScreenHours = studyScreenExclDraft.toDoubleOrNull() ?: 0.0,
                                        sleepBedtime = bedtimeDraft.trim(),
                                        sleepWakeTime = wakeDraft.trim(),
                                        nutritionAddedSugar = sugarDraft.trim(),
                                        nutritionSugaryDrinks = sugaryDrinksDraft.toIntOrNull() ?: 0
                                    )
                                )
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save Daily Notes",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    editingHabit?.let { resolved ->
        var selStatus by remember(resolved) { mutableStateOf(resolved.status) }
        var valueStr by remember(resolved) {
            mutableStateOf(resolved.currentValue?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "")
        }
        var targetStr by remember(resolved) {
            mutableStateOf(
                if (resolved.targetForDate % 1.0 == 0.0) resolved.targetForDate.toInt().toString()
                else resolved.targetForDate.toString()
            )
        }
        var replacementStr by remember(resolved) { mutableStateOf(resolved.entry?.replacementTitle ?: "") }
        var noteStr by remember(resolved) { mutableStateOf(resolved.entry?.note ?: "") }

        AlertDialog(
            onDismissRequest = { editingHabit = null },
            title = { Text("${resolved.effective.name} · ${DateUtil.prettyShortDate(date)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            DailyHabitStatus.COMPLETED,
                            DailyHabitStatus.INCOMPLETE,
                            DailyHabitStatus.SKIPPED,
                            DailyHabitStatus.EXEMPTED,
                            DailyHabitStatus.MODIFIED
                        ).forEach { st ->
                            FilterChip(
                                selected = selStatus == st,
                                onClick = { selStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = valueStr,
                        onValueChange = { valueStr = it },
                        label = { Text("Recorded value (${resolved.unitForDate.ifBlank { "count" }})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetStr,
                        onValueChange = { targetStr = it },
                        label = { Text("Target for this date only") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = replacementStr,
                        onValueChange = { replacementStr = it },
                        label = { Text("Temporary replacement (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteStr,
                        onValueChange = { noteStr = it },
                        label = { Text("Date-specific note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = {
                            onRemoveOccurrence(resolved.effective.habit.id, date)
                            editingHabit = null
                        }
                    ) {
                        Text("Remove from this date only", color = colors.lowProgress)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveEntry(
                            resolved.effective.habit.id,
                            date,
                            selStatus,
                            valueStr.toDoubleOrNull(),
                            targetStr.toDoubleOrNull(),
                            resolved.unitForDate.ifBlank { null },
                            noteStr.trim(),
                            replacementStr.trim()
                        )
                        editingHabit = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingHabit = null }) { Text("Cancel") }
            }
        )
    }
}
