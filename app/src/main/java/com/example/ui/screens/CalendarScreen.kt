package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.data.model.DailyHabitStatus
import com.example.data.model.MoodType
import com.example.domain.DateUtil
import com.example.domain.HabitCalculator
import com.example.ui.components.ElevateCard
import com.example.ui.components.HeatmapLegendRow
import com.example.ui.components.MetricBadge
import com.example.ui.components.MindFormHabitGrid
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.state.ProfileWorkspaceState
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.MonoFontFamily

enum class CalendarMode(val label: String) {
    YEARLY_GRID("Yearly Grid"),
    MONTHLY("Monthly"),
    WEEKLY("Weekly"),
    DAILY("Daily")
}

@Composable
fun CalendarScreen(
    workspace: ProfileWorkspaceState,
    selectedYear: Int,
    selectedDate: String,
    onSelectYear: (Int) -> Unit,
    onCreateYear: (Int, Set<String>) -> Unit,
    onSelectDate: (String) -> Unit,
    onOpenDailyDetail: (String) -> Unit,
    onQuickToggleCell: (HabitEntity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ElevateThemeTokens.colors
    val realToday = remember { DateUtil.todayIso() }
    var mode by remember { mutableStateOf(CalendarMode.YEARLY_GRID) }
    var focusedMonth by remember(selectedYear, selectedDate) {
        mutableIntStateOf(
            if (DateUtil.yearOf(selectedDate) == selectedYear) DateUtil.monthOf(selectedDate) else 1
        )
    }
    var showCreateYearDialog by remember { mutableStateOf(false) }

    val yearHabits = remember(workspace.habits, selectedYear) {
        workspace.habits.filter { it.trackingYear == selectedYear }
    }
    val yearEntries = remember(workspace.entries, selectedYear) {
        workspace.entries.filter { it.trackingYear == selectedYear }
    }
    val entryMap = remember(yearEntries) {
        yearEntries.associateBy { it.habitId to it.date }
    }
    val availableYears = remember(workspace.trackingYears, selectedYear) {
        (workspace.trackingYears.map { it.year } + selectedYear).distinct().sorted()
    }
    val selectedDayStats = remember(yearHabits, workspace.versions, entryMap, selectedDate, realToday) {
        HabitCalculator.computeStatsForDate(yearHabits, workspace.versions, entryMap, selectedDate, realToday)
    }
    val selectedDayMood = remember(workspace.moods, selectedDate) {
        workspace.moods.firstOrNull { it.date == selectedDate }
    }
    val selectedDayNote = remember(workspace.dailyNotes, selectedDate) {
        workspace.dailyNotes.firstOrNull { it.date == selectedDate }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header & Year Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Habit Calendar",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "MindForm yearly matrix & daily logs",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showCreateYearDialog = true }) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = "Create tracking year",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableYears.forEach { yr ->
                    FilterChip(
                        selected = yr == selectedYear,
                        onClick = { onSelectYear(yr) },
                        label = { Text(yr.toString(), fontFamily = MonoFontFamily) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalendarMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = { Text(m.label) }
                    )
                }
            }
        }

        // Main view content
        when (mode) {
            CalendarMode.YEARLY_GRID -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = focusedMonth == 0,
                            onClick = { focusedMonth = 0 },
                            label = { Text("All 12M") }
                        )
                        (1..12).forEach { m ->
                            FilterChip(
                                selected = focusedMonth == m,
                                onClick = { focusedMonth = m },
                                label = { Text(DateUtil.monthShortName(m)) }
                            )
                        }
                    }
                }
                item {
                    MindFormHabitGrid(
                        year = selectedYear,
                        monthFilter = if (focusedMonth == 0) null else focusedMonth,
                        habits = yearHabits,
                        versions = workspace.versions,
                        entries = yearEntries,
                        selectedDate = selectedDate,
                        onSelectDate = { onSelectDate(it) },
                        onCellTap = { habit, iso ->
                            onSelectDate(iso)
                            onQuickToggleCell(habit, iso)
                        }
                    )
                }
                item {
                    Text(
                        text = "Tip: Tap any square to toggle Completed/Incomplete, or tap a date number to inspect details below.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSubtle
                    )
                }
            }

            CalendarMode.MONTHLY -> {
                item {
                    val m = if (focusedMonth in 1..12) focusedMonth else 1
                    ElevateCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { focusedMonth = if (m <= 1) 12 else m - 1 }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Previous month")
                            }
                            Text(
                                text = "${DateUtil.monthName(m)} $selectedYear",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { focusedMonth = if (m >= 12) 1 else m + 1 }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Next month")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DateUtil.DAY_SHORT.forEach { d ->
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Text(d.take(2), style = MaterialTheme.typography.labelSmall, color = colors.textSubtle)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val firstIso = DateUtil.format(selectedYear, m, 1)
                        val offset = DateUtil.weekdayIndexMon0(firstIso)
                        val daysCount = DateUtil.daysInMonth(selectedYear, m)
                        val totalCells = offset + daysCount
                        val rows = (totalCells + 6) / 7
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - offset + 1
                                    if (dayNum in 1..daysCount) {
                                        val iso = DateUtil.format(selectedYear, m, dayNum)
                                        val st = HabitCalculator.computeStatsForDate(
                                            yearHabits, workspace.versions, entryMap, iso, realToday
                                        )
                                        val bg = when {
                                            st.eligible > 0 && st.percentage >= 100f -> colors.completed.copy(alpha = 0.85f)
                                            st.percentage >= 70f -> colors.highProgress.copy(alpha = 0.75f)
                                            st.percentage >= 40f -> colors.moderateProgress.copy(alpha = 0.75f)
                                            st.completed > 0 -> colors.lowProgress.copy(alpha = 0.7f)
                                            st.modified > 0 -> colors.modified.copy(alpha = 0.7f)
                                            else -> colors.emptyCell
                                        }
                                        val isSel = iso == selectedDate
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .padding(vertical = 2.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(bg)
                                                .then(
                                                    if (isSel) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                                    else Modifier
                                                )
                                                .clickable {
                                                    onSelectDate(iso)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (st.completed > 0) Color(0xFFFFFDFA) else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (st.eligible > 0 && st.completed > 0) {
                                                    Text(
                                                        text = "${st.percentageInt}%",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontFamily = MonoFontFamily,
                                                        color = Color(0xFFFFFDFA)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        HeatmapLegendRow()
                    }
                }
            }

            CalendarMode.WEEKLY -> {
                val weekDates = DateUtil.weekDatesContaining(selectedDate)
                items(weekDates) { iso ->
                    val st = HabitCalculator.computeStatsForDate(
                        yearHabits, workspace.versions, entryMap, iso, realToday
                    )
                    ElevateCard(
                        onClick = { onOpenDailyDetail(iso) },
                        borderColor = if (iso == selectedDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${DateUtil.dayName(iso)}, ${DateUtil.prettyShortDate(iso)}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${st.completed}/${st.eligible} completed · ${st.skipped} skipped · ${st.exempted} exempt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                            StatusPill(
                                label = "${st.percentageInt}%",
                                color = if (st.percentage >= 80f) colors.completed
                                else if (st.percentage >= 40f) colors.moderateProgress
                                else colors.textMuted
                            )
                        }
                    }
                }
            }

            CalendarMode.DAILY -> {
                item {
                    ElevateCard(onClick = { onOpenDailyDetail(selectedDate) }) {
                        SectionHeader(
                            title = DateUtil.prettyDate(selectedDate),
                            subtitle = DateUtil.dayName(selectedDate),
                            actionLabel = "Full Editor",
                            onAction = { onOpenDailyDetail(selectedDate) }
                        )
                        Spacer(Modifier.height(10.dp))
                        yearHabits.forEach { habit ->
                            val resolved = HabitCalculator.resolveDailyHabit(
                                habit, workspace.versions, entryMap[habit.id to selectedDate], selectedDate, realToday
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(resolved.effective.name, style = MaterialTheme.typography.bodyMedium)
                                StatusPill(
                                    label = resolved.status.label,
                                    color = when (resolved.status) {
                                        DailyHabitStatus.COMPLETED -> colors.completed
                                        DailyHabitStatus.SKIPPED, DailyHabitStatus.EXEMPTED -> colors.skipped
                                        DailyHabitStatus.MODIFIED -> colors.modified
                                        DailyHabitStatus.INCOMPLETE -> colors.lowProgress
                                        else -> colors.textMuted
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Date Snapshot Card
        item {
            ElevateCard(
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                onClick = { onOpenDailyDetail(selectedDate) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Selected: ${DateUtil.prettyDate(selectedDate)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = DateUtil.dayName(selectedDate) + (selectedDayMood?.let { m ->
                                " · Mood: ${MoodType.entries.firstOrNull { it.name == m.mood }?.label ?: m.mood}"
                            } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    Icon(Icons.Outlined.EditCalendar, contentDescription = "Edit date", tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBadge("Rate", "${selectedDayStats.percentageInt}%", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MetricBadge("Done", "${selectedDayStats.completed}/${selectedDayStats.eligible}", colors.completed, Modifier.weight(1f))
                    MetricBadge("Skip/Ex", "${selectedDayStats.skipped + selectedDayStats.exempted}", colors.modified, Modifier.weight(1f))
                }
                if (!selectedDayNote?.note.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Note: ${selectedDayNote?.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }
        }
    }

    if (showCreateYearDialog) {
        val suggestedYear = (availableYears.maxOrNull() ?: 2027) + 1
        var newYearStr by remember { mutableStateOf(suggestedYear.toString()) }
        var selectedHabitIds by remember(yearHabits) { mutableStateOf(yearHabits.map { it.id }.toSet()) }

        AlertDialog(
            onDismissRequest = { showCreateYearDialog = false },
            title = { Text("Create Tracking Year") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newYearStr,
                        onValueChange = { newYearStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Year (e.g. 2028)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Select master habits to copy (past daily completion history is NOT copied):",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    yearHabits.take(6).forEach { h ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedHabitIds = if (h.id in selectedHabitIds) selectedHabitIds - h.id
                                else selectedHabitIds + h.id
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = h.id in selectedHabitIds,
                                onCheckedChange = { checked ->
                                    selectedHabitIds = if (checked) selectedHabitIds + h.id else selectedHabitIds - h.id
                                }
                            )
                            Text(h.name, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val yr = newYearStr.toIntOrNull()
                        if (yr != null && yr in 2025..2100) {
                            onCreateYear(yr, selectedHabitIds)
                            showCreateYearDialog = false
                        }
                    }
                ) { Text("Create Year") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateYearDialog = false }) { Text("Cancel") }
            }
        )
    }
}
