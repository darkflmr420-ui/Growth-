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
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MoodType
import com.example.domain.DateUtil
import com.example.domain.HabitCalculator
import com.example.ui.components.ChartDatum
import com.example.ui.components.ElevateCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HorizontalProgressBarRow
import com.example.ui.components.InteractiveBarChart
import com.example.ui.components.InteractiveLineChart
import com.example.ui.components.MetricBadge
import com.example.ui.components.SectionHeader
import com.example.ui.state.ProfileWorkspaceState
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.resolveAccentColor

enum class AnalyticsTab(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    BY_HABIT("By Habit")
}

@Composable
fun AnalyticsScreen(
    workspace: ProfileWorkspaceState,
    selectedYear: Int,
    selectedDate: String,
    preserveStreakOnSkipExempt: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = ElevateThemeTokens.colors
    val realToday = remember { DateUtil.todayIso() }
    var activeTab by remember { mutableStateOf(AnalyticsTab.MONTHLY) }
    var selectedMonth by remember(selectedDate) { mutableIntStateOf(DateUtil.monthOf(selectedDate)) }

    val yearHabits = remember(workspace.habits, selectedYear) {
        workspace.habits.filter { it.trackingYear == selectedYear }
    }
    val yearEntries = remember(workspace.entries, selectedYear) {
        workspace.entries.filter { it.trackingYear == selectedYear }
    }
    val yearSessions = remember(workspace.sessions, selectedYear) {
        workspace.sessions.filter { it.trackingYear == selectedYear }
    }
    val yearMoods = remember(workspace.moods, selectedYear) {
        workspace.moods.filter { it.trackingYear == selectedYear }
    }
    var selectedHabitId by remember(yearHabits) { mutableStateOf(yearHabits.firstOrNull()?.id ?: "") }

    // Total annual entries formula (NEVER averaging monthly percentages!)
    val annualStats = remember(yearHabits, workspace.versions, yearEntries, selectedYear, realToday) {
        HabitCalculator.computeStatsForDates(
            yearHabits, workspace.versions, yearEntries, DateUtil.datesInYear(selectedYear), realToday
        )
    }
    val studyMinsTotal = remember(yearSessions, yearEntries) {
        yearSessions.filter { it.module == "STUDY" }.sumOf { it.durationMinutes } +
            yearEntries.filter { it.habitId.contains("study") && it.value != null }.sumOf { (it.value ?: 0.0).toInt() }
    }
    val walkKmTotal = remember(yearSessions, yearEntries) {
        yearSessions.filter { it.module == "WALKING" }.sumOf { it.distanceKm } +
            yearEntries.filter { it.habitId.contains("walking") && it.value != null }.sumOf { it.value ?: 0.0 }
    }
    val workoutMinsTotal = remember(yearSessions, yearEntries) {
        yearSessions.filter { it.module == "WORKOUT" }.sumOf { it.durationMinutes } +
            yearEntries.filter { it.habitId.contains("workout") && it.value != null }.sumOf { (it.value ?: 0.0).toInt() }
    }
    val engMinsTotal = remember(yearSessions, yearEntries) {
        yearSessions.filter { it.module == "ENGLISH" || it.module == "COMMUNICATION" }.sumOf { it.durationMinutes } +
            yearEntries.filter { (it.habitId.contains("english") || it.habitId.contains("communication")) && it.value != null }.sumOf { (it.value ?: 0.0).toInt() }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Analytics", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Computed from real stored records · $selectedYear",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnalyticsTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) }
                    )
                }
            }
        }

        // Honest rule notice
        item {
            ElevateCard(contentPadding = PaddingValues(12.dp), containerColor = colors.surfaceElevated) {
                Text(
                    text = "Calculation Formula: Completed ÷ Eligible × 100. Skipped (${annualStats.skipped}) and exempted (${annualStats.exempted}) entries are excluded from the denominator. Future dates are never counted incomplete.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        }

        when (activeTab) {
            AnalyticsTab.DAILY -> {
                val map = yearEntries.associateBy { it.habitId to it.date }
                val stats = HabitCalculator.computeStatsForDate(yearHabits, workspace.versions, map, selectedDate, realToday)
                item {
                    ElevateCard {
                        SectionHeader(title = "Daily Breakdown · ${DateUtil.prettyDate(selectedDate)}")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBadge("Rate", "${stats.percentageInt}%", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricBadge("Done/Elig", "${stats.completed}/${stats.eligible}", colors.completed, Modifier.weight(1f))
                            MetricBadge("Skip/Ex", "${stats.skipped + stats.exempted}", colors.modified, Modifier.weight(1f))
                        }
                    }
                }
                item {
                    ElevateCard {
                        SectionHeader(title = "Habit Comparison")
                        Spacer(Modifier.height(10.dp))
                        yearHabits.forEach { h ->
                            val r = HabitCalculator.resolveDailyHabit(h, workspace.versions, map[h.id to selectedDate], selectedDate, realToday)
                            HorizontalProgressBarRow(
                                label = h.name,
                                valueText = "${HabitCalculator.formatValue(r.currentValue, r.unitForDate)} / ${HabitCalculator.formatValue(r.targetForDate, r.unitForDate)}",
                                fraction = r.progressFraction,
                                color = resolveAccentColor(h.colorKey)
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }

            AnalyticsTab.WEEKLY -> {
                val weekDates = DateUtil.weekDatesContaining(selectedDate)
                val map = yearEntries.associateBy { it.habitId to it.date }
                val weekStats = HabitCalculator.computeStatsForDates(yearHabits, workspace.versions, yearEntries, weekDates, realToday)
                val chartData = weekDates.map { iso ->
                    val s = HabitCalculator.computeStatsForDate(yearHabits, workspace.versions, map, iso, realToday)
                    ChartDatum(
                        label = DateUtil.dayShortName(iso),
                        value = s.percentage,
                        detail = "${s.completed}/${s.eligible} eligible"
                    )
                }
                item {
                    ElevateCard {
                        SectionHeader(title = "Weekly Completion Rate", subtitle = "Tap bars to inspect each day")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBadge("Rate", "${weekStats.percentageInt}%", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricBadge("Completed", "${weekStats.completed}", colors.completed, Modifier.weight(1f))
                            MetricBadge("Eligible", "${weekStats.eligible}", colors.modified, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        InteractiveBarChart(data = chartData, maxValueOverride = 100f)
                    }
                }
            }

            AnalyticsTab.MONTHLY -> {
                item {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..12).forEach { m ->
                            FilterChip(
                                selected = selectedMonth == m,
                                onClick = { selectedMonth = m },
                                label = { Text(DateUtil.monthShortName(m)) }
                            )
                        }
                    }
                }
                val mDates = DateUtil.datesInMonth(selectedYear, selectedMonth)
                val mStats = HabitCalculator.computeStatsForDates(yearHabits, workspace.versions, yearEntries, mDates, realToday)
                val habitRates = yearHabits.map { h ->
                    val st = HabitCalculator.computeStatsForDates(listOf(h), workspace.versions, yearEntries, mDates, realToday)
                    Triple(h, st, resolveAccentColor(h.colorKey))
                }.sortedByDescending { it.second.percentage }

                item {
                    ElevateCard {
                        SectionHeader(title = "${DateUtil.monthName(selectedMonth)} $selectedYear Summary")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBadge("Monthly Rate", "${mStats.percentageInt}%", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricBadge("Done/Elig", "${mStats.completed}/${mStats.eligible}", colors.completed, Modifier.weight(1f))
                            MetricBadge("Exclusions", "${mStats.skipped + mStats.exempted}", colors.modified, Modifier.weight(1f))
                        }
                    }
                }
                if (yearEntries.isEmpty() && yearSessions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.AutoGraph,
                            title = "No records logged yet",
                            message = "Start completing habits or logging sessions to see live charts, rankings, and trends built from your real data."
                        )
                    }
                } else {
                    item {
                        ElevateCard {
                            SectionHeader(title = "Habit Consistency Ranking", subtitle = "Best performing to needs attention")
                            Spacer(Modifier.height(10.dp))
                            habitRates.forEach { (h, st, col) ->
                                HorizontalProgressBarRow(
                                    label = h.name,
                                    valueText = "${st.percentageInt}% (${st.completed}/${st.eligible})",
                                    fraction = st.percentage / 100f,
                                    color = col
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                    }
                }
                item {
                    val mMoods = yearMoods.filter { DateUtil.monthOf(it.date) == selectedMonth }
                    if (mMoods.isNotEmpty()) {
                        ElevateCard {
                            SectionHeader(title = "Mood Distribution")
                            Spacer(Modifier.height(10.dp))
                            MoodType.entries.forEach { mt ->
                                val cnt = mMoods.count { it.mood == mt.name }
                                if (cnt > 0) {
                                    HorizontalProgressBarRow(
                                        label = mt.label,
                                        valueText = "$cnt days",
                                        fraction = cnt.toFloat() / mMoods.size,
                                        color = resolveAccentColor(mt.colorKey)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                        }
                    }
                }
            }

            AnalyticsTab.YEARLY -> {
                val monthlyChart = (1..12).map { m ->
                    val st = HabitCalculator.computeStatsForDates(
                        yearHabits, workspace.versions, yearEntries, DateUtil.datesInMonth(selectedYear, m), realToday
                    )
                    ChartDatum(
                        label = DateUtil.monthShortName(m),
                        value = st.percentage,
                        detail = "${st.completed}/${st.eligible}"
                    )
                }
                item {
                    ElevateCard {
                        SectionHeader(
                            title = "$selectedYear Full-Year Overview",
                            subtitle = "Total eligible entries: ${annualStats.eligible}"
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBadge("Annual Rate", "${annualStats.percentageInt}%", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricBadge("Completed", "${annualStats.completed}", colors.completed, Modifier.weight(1f))
                            MetricBadge("Skipped/Ex", "${annualStats.skipped + annualStats.exempted}", colors.modified, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        InteractiveLineChart(data = monthlyChart, maxValueOverride = 100f)
                    }
                }
                item {
                    ElevateCard {
                        SectionHeader(title = "Cumulative Annual Totals")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBadge("Study", "${studyMinsTotal / 60}h ${studyMinsTotal % 60}m", resolveAccentColor("blue"), Modifier.weight(1f))
                            MetricBadge("Walking", "${String.format(java.util.Locale.US, "%.1f", walkKmTotal)} km", resolveAccentColor("teal"), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBadge("Workout", "${workoutMinsTotal / 60}h ${workoutMinsTotal % 60}m", resolveAccentColor("cyan"), Modifier.weight(1f))
                            MetricBadge("English/Comm", "${engMinsTotal / 60}h ${engMinsTotal % 60}m", resolveAccentColor("amber"), Modifier.weight(1f))
                        }
                    }
                }
            }

            AnalyticsTab.BY_HABIT -> {
                item {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        yearHabits.forEach { h ->
                            FilterChip(
                                selected = selectedHabitId == h.id,
                                onClick = { selectedHabitId = h.id },
                                label = { Text(h.name) }
                            )
                        }
                    }
                }
                val h = yearHabits.firstOrNull { it.id == selectedHabitId }
                if (h != null) {
                    val streak = HabitCalculator.computeStreakForHabit(
                        h, workspace.versions, yearEntries, preserveStreakOnSkipExempt, realToday
                    )
                    val mData = (1..12).map { m ->
                        val st = HabitCalculator.computeStatsForDates(
                            listOf(h), workspace.versions, yearEntries, DateUtil.datesInMonth(selectedYear, m), realToday
                        )
                        ChartDatum(DateUtil.monthShortName(m), st.percentage, "${st.completed}/${st.eligible}")
                    }
                    val loggedVals = yearEntries.filter { it.habitId == h.id && it.value != null }.mapNotNull { it.value }
                    val avgVal = if (loggedVals.isEmpty()) null else loggedVals.average()
                    item {
                        ElevateCard {
                            Text(h.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricBadge("Current", "${streak.currentStreak}d", resolveAccentColor(h.colorKey), Modifier.weight(1f))
                                MetricBadge("Best", "${streak.bestStreak}d", colors.completed, Modifier.weight(1f))
                                MetricBadge("Total", "${streak.totalCompletions}", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Average logged value: ${HabitCalculator.formatValue(avgVal, h.unit)} (Target: ${HabitCalculator.formatValue(h.targetValue, h.unit)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                            Spacer(Modifier.height(12.dp))
                            InteractiveBarChart(data = mData, maxValueOverride = 100f, accentColor = resolveAccentColor(h.colorKey))
                        }
                    }
                }
            }
        }
    }
}
