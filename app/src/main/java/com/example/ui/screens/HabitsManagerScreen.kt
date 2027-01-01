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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.data.model.EditScope
import com.example.data.model.HabitLifecycleStatus
import com.example.data.model.HabitType
import com.example.domain.DateUtil
import com.example.domain.HabitCalculator
import com.example.ui.components.ElevateCard
import com.example.ui.components.HABIT_COLOR_KEYS
import com.example.ui.components.HABIT_ICON_KEYS
import com.example.ui.components.StatusPill
import com.example.ui.components.WeekdayPickerRow
import com.example.ui.components.habitIconForKey
import com.example.ui.state.ProfileWorkspaceState
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.resolveAccentColor
import java.util.UUID

@Composable
fun HabitsManagerScreen(
    workspace: ProfileWorkspaceState,
    selectedYear: Int,
    selectedDate: String,
    onBack: () -> Unit,
    onCreateHabit: (HabitEntity) -> Unit,
    onEditHabitWithScope: (HabitEntity, EditScope, String, String?) -> Unit,
    onSetLifecycle: (HabitEntity, HabitLifecycleStatus, String) -> Unit,
    onToggleFavorite: (HabitEntity) -> Unit,
    onDeleteHabit: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = ElevateThemeTokens.colors
    val profile = workspace.activeProfile ?: return

    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var deleteConfirmHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val yearHabits = remember(workspace.habits, selectedYear) {
        workspace.habits.filter { it.trackingYear == selectedYear }
    }
    val categories = remember(yearHabits) {
        listOf("ALL") + yearHabits.map { it.category }.distinct().sorted()
    }
    val filtered = remember(yearHabits, query, statusFilter, categoryFilter) {
        yearHabits.filter { h ->
            val matchesQ = query.isBlank() ||
                h.name.contains(query, ignoreCase = true) ||
                h.category.contains(query, ignoreCase = true)
            val matchesS = when (statusFilter) {
                "FAV" -> h.isFavorite
                "ALL" -> true
                else -> h.status == statusFilter
            }
            val matchesC = categoryFilter == "ALL" || h.category == categoryFilter
            matchesQ && matchesS && matchesC
        }
    }

    Scaffold(
        containerColor = colors.canvas,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Create habit")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Master Habits ($selectedYear)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Edits use effective dates to protect history", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search habits...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL" to "All", "ACTIVE" to "Active", "PAUSED" to "Paused", "ARCHIVED" to "Archived", "FAV" to "Favorites").forEach { (k, label) ->
                            FilterChip(
                                selected = statusFilter == k,
                                onClick = { statusFilter = k },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = cat },
                                label = { Text(if (cat == "ALL") "All Categories" else cat) }
                            )
                        }
                    }
                }

                items(filtered, key = { it.id }) { habit ->
                    val accent = resolveAccentColor(habit.colorKey)
                    val lifecycle = HabitLifecycleStatus.entries.firstOrNull { it.name == habit.status }
                        ?: HabitLifecycleStatus.ACTIVE
                    ElevateCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(habitIconForKey(habit.iconKey), contentDescription = habit.name, tint = accent, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(habit.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${habit.category} · ${HabitCalculator.formatValue(habit.targetValue, habit.unit)} · ${DateUtil.formatWeekdaysMask(habit.weekdaysMask)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                            StatusPill(
                                label = lifecycle.label,
                                color = when (lifecycle) {
                                    HabitLifecycleStatus.ACTIVE -> colors.completed
                                    HabitLifecycleStatus.PAUSED -> colors.moderateProgress
                                    HabitLifecycleStatus.ARCHIVED -> colors.skipped
                                }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = { onToggleFavorite(habit) }) {
                                Icon(
                                    if (habit.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Favorite",
                                    tint = if (habit.isFavorite) MaterialTheme.colorScheme.tertiary else colors.textSubtle,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { editingHabit = habit }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit habit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = {
                                    val next = if (lifecycle == HabitLifecycleStatus.PAUSED) HabitLifecycleStatus.ACTIVE
                                    else HabitLifecycleStatus.PAUSED
                                    onSetLifecycle(habit, next, selectedDate)
                                }
                            ) {
                                Icon(
                                    if (lifecycle == HabitLifecycleStatus.PAUSED) Icons.Outlined.PlayCircleOutline
                                    else Icons.Outlined.PauseCircleOutline,
                                    contentDescription = if (lifecycle == HabitLifecycleStatus.PAUSED) "Resume" else "Pause",
                                    tint = colors.moderateProgress,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    onSetLifecycle(habit, HabitLifecycleStatus.ARCHIVED, selectedDate)
                                }
                            ) {
                                Icon(Icons.Outlined.Archive, contentDescription = "Archive", tint = colors.textMuted, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { deleteConfirmHabit = habit }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = colors.lowProgress, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        HabitFormDialog(
            title = "Create Master Habit",
            initialHabit = null,
            selectedYear = selectedYear,
            selectedDate = selectedDate,
            profileId = profile.id,
            onDismiss = { showCreateDialog = false },
            onSave = { h, _, _, _ ->
                onCreateHabit(h)
                showCreateDialog = false
            }
        )
    }

    editingHabit?.let { habit ->
        HabitFormDialog(
            title = "Edit Master Habit",
            initialHabit = habit,
            selectedYear = selectedYear,
            selectedDate = selectedDate,
            profileId = profile.id,
            onDismiss = { editingHabit = null },
            onSave = { updated, scope, from, to ->
                onEditHabitWithScope(updated, scope, from, to)
                editingHabit = null
            }
        )
    }

    deleteConfirmHabit?.let { habit ->
        AlertDialog(
            onDismissRequest = { deleteConfirmHabit = null },
            title = { Text("Delete \"${habit.name}\"?") },
            text = { Text("This deletes the habit and all its daily records for ${profile.name}. You can Archive instead to keep historical records.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteHabit(habit.id)
                        deleteConfirmHabit = null
                    }
                ) { Text("Delete", color = colors.lowProgress) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmHabit = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HabitFormDialog(
    title: String,
    initialHabit: HabitEntity?,
    selectedYear: Int,
    selectedDate: String,
    profileId: String,
    onDismiss: () -> Unit,
    onSave: (HabitEntity, EditScope, String, String?) -> Unit
) {
    var name by remember { mutableStateOf(initialHabit?.name ?: "") }
    var desc by remember { mutableStateOf(initialHabit?.description ?: "") }
    var category by remember { mutableStateOf(initialHabit?.category ?: "Growth") }
    var type by remember {
        mutableStateOf(HabitType.entries.firstOrNull { it.name == initialHabit?.type } ?: HabitType.DURATION)
    }
    var targetStr by remember { mutableStateOf((initialHabit?.targetValue ?: 30.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }) }
    var unit by remember { mutableStateOf(initialHabit?.unit ?: type.defaultUnit) }
    var lowerBetter by remember { mutableStateOf(initialHabit?.isLowerBetter ?: false) }
    var weekdaysMask by remember { mutableIntStateOf(initialHabit?.weekdaysMask ?: 127) }
    var iconKey by remember { mutableStateOf(initialHabit?.iconKey ?: "check") }
    var colorKey by remember { mutableStateOf(initialHabit?.colorKey ?: "cyan") }
    var scope by remember { mutableStateOf(EditScope.FROM_DATE_ONWARD) }
    var rangeEnd by remember { mutableStateOf(DateUtil.addDays(selectedDate, 14)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.height(420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Habit Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HabitType.entries.forEach { t ->
                                FilterChip(
                                    selected = type == t,
                                    onClick = { type = t; if (initialHabit == null) unit = t.defaultUnit },
                                    label = { Text(t.label) }
                                )
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = targetStr, onValueChange = { targetStr = it }, label = { Text("Target") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Lower value is better (e.g. Screen Time)", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = lowerBetter, onCheckedChange = { lowerBetter = it })
                        }
                    }
                    item {
                        Text("Scheduled Weekdays", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(4.dp))
                        WeekdayPickerRow(mask = weekdaysMask, onMaskChanged = { weekdaysMask = it })
                    }
                    item {
                        Text("Icon & Accent", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HABIT_ICON_KEYS.forEach { ik ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (iconKey == ik) MaterialTheme.colorScheme.primaryContainer else ElevateThemeTokens.colors.surfaceHigh)
                                        .clickable { iconKey = ik },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(habitIconForKey(ik), contentDescription = ik, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HABIT_COLOR_KEYS.forEach { ck ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(resolveAccentColor(ck))
                                        .clickable { colorKey = ck }
                                        .then(
                                            if (colorKey == ck) Modifier.padding(2.dp) else Modifier
                                        )
                                )
                            }
                        }
                    }
                    if (initialHabit != null) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("Apply Changes To:", style = MaterialTheme.typography.titleSmall)
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { scope = EditScope.FROM_DATE_ONWARD }) {
                                RadioButton(selected = scope == EditScope.FROM_DATE_ONWARD, onClick = { scope = EditScope.FROM_DATE_ONWARD })
                                Text("From ${DateUtil.prettyShortDate(selectedDate)} onward", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { scope = EditScope.DATE_RANGE }) {
                                RadioButton(selected = scope == EditScope.DATE_RANGE, onClick = { scope = EditScope.DATE_RANGE })
                                Text("Date range (${DateUtil.prettyShortDate(selectedDate)} – end)", style = MaterialTheme.typography.bodySmall)
                            }
                            if (scope == EditScope.DATE_RANGE) {
                                OutlinedTextField(value = rangeEnd, onValueChange = { rangeEnd = it }, label = { Text("End Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { scope = EditScope.ENTIRE_FUTURE }) {
                                RadioButton(selected = scope == EditScope.ENTIRE_FUTURE, onClick = { scope = EditScope.ENTIRE_FUTURE })
                                Text("Entire future schedule (history intact)", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        val h = (initialHabit ?: HabitEntity(
                            id = "hab_${profileId}_${UUID.randomUUID().toString().take(8)}",
                            profileId = profileId,
                            name = name.trim(),
                            startDate = "$selectedYear-01-01",
                            trackingYear = selectedYear
                        )).copy(
                            name = name.trim(),
                            description = desc.trim(),
                            category = category.trim().ifBlank { "General" },
                            type = type.name,
                            targetValue = targetStr.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 1.0,
                            unit = unit.trim(),
                            isLowerBetter = lowerBetter,
                            weekdaysMask = if (weekdaysMask == 0) 127 else weekdaysMask,
                            iconKey = iconKey,
                            colorKey = colorKey
                        )
                        onSave(h, scope, selectedDate, if (scope == EditScope.DATE_RANGE) rangeEnd else null)
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
