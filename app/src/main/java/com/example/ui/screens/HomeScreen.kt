package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppPreferences
import com.example.data.local.DailyTaskEntity
import com.example.data.local.HabitEntity
import com.example.data.model.DailyHabitStatus
import com.example.domain.DateUtil
import com.example.domain.HabitCalculator
import com.example.domain.ResolvedDailyHabit
import com.example.domain.SeedData
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.ElevateCard
import com.example.ui.components.MetricBadge
import com.example.ui.components.ProfileAvatarImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.habitIconForKey
import com.example.ui.state.ProfileWorkspaceState
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.resolveAccentColor
import java.util.UUID

@Composable
fun HomeScreen(
    workspace: ProfileWorkspaceState,
    prefs: AppPreferences,
    activeDate: String,
    onSwitchProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHabitsManager: () -> Unit,
    onOpenDailyDetail: (String) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenGrowth: () -> Unit,
    onQuickToggleHabit: (HabitEntity, DailyHabitStatus, Double, String) -> Unit,
    onSaveTask: (DailyTaskEntity) -> Unit,
    onToggleQuoteFavorite: (String, String, Boolean) -> Unit,
    onOpenCompare: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = ElevateThemeTokens.colors
    val context = LocalContext.current
    val profile = workspace.activeProfile ?: return
    val accent = resolveAccentColor(profile.accentColorKey)
    val year = prefs.selectedYear
    val realToday = remember { DateUtil.todayIso() }
    val yearProgress = remember(year, realToday) { DateUtil.yearProgressInfo(year, realToday) }

    val yearHabits = remember(workspace.habits, year) {
        workspace.habits.filter { it.trackingYear == year }
    }
    val entryMap = remember(workspace.entries) {
        workspace.entries.associateBy { it.habitId to it.date }
    }

    val resolvedToday = remember(yearHabits, workspace.versions, entryMap, activeDate, realToday) {
        yearHabits.map { h ->
            HabitCalculator.resolveDailyHabit(h, workspace.versions, entryMap[h.id to activeDate], activeDate, realToday)
        }
    }
    val scheduledToday = remember(resolvedToday) {
        resolvedToday.filter { it.isScheduled || it.entry != null }
    }
    val dailyStats = remember(resolvedToday) { HabitCalculator.computeStats(resolvedToday) }

    val tasksToday = remember(workspace.tasks, activeDate) {
        workspace.tasks.filter { it.date == activeDate }
    }

    val topStreaks = remember(yearHabits, workspace.versions, workspace.entries, prefs.preserveStreakOnSkipExempt, realToday) {
        yearHabits.map { h ->
            HabitCalculator.computeStreakForHabit(h, workspace.versions, workspace.entries, prefs.preserveStreakOnSkipExempt, realToday)
        }.sortedByDescending { it.currentStreak }.take(3)
    }

    val weekDates = remember(activeDate) { DateUtil.weekDatesContaining(activeDate) }
    val quote = remember(activeDate) { SeedData.quoteForDate(activeDate) }
    val quoteFav = remember(workspace.quoteBookmarks, quote.id) {
        workspace.quoteBookmarks.any { it.quoteId == quote.id && it.isFavorite }
    }

    // Mini focus summaries for today
    val studyEntry = scheduledToday.firstOrNull { it.effective.habit.id.contains("study") }
    val walkEntry = scheduledToday.firstOrNull { it.effective.habit.id.contains("walking") }
    val workoutEntry = scheduledToday.firstOrNull { it.effective.habit.id.contains("workout") }
    val engEntry = scheduledToday.firstOrNull { it.effective.habit.id.contains("english") }
    val unlockedAchievements = remember(workspace.achievements) {
        workspace.achievements.filter { it.isUnlocked }.take(3)
    }

    var showAddTaskDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSwitchProfile() }
                        .padding(vertical = 4.dp)
                ) {
                    ProfileAvatarImage(
                        avatarKey = profile.avatarKey,
                        contentDescription = profile.name,
                        size = 44.dp,
                        ringColor = accent,
                        name = profile.name
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Hi, ${profile.name}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = "Switch profile",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "${DateUtil.dayName(activeDate)} · ${DateUtil.prettyDate(activeDate)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = colors.textMuted
                        )
                    }
                }
                Row {
                    IconButton(onClick = onOpenCompare, modifier = Modifier.testTag("home_compare_button")) {
                        Icon(Icons.Outlined.Groups, contentDescription = "Compare profiles", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("home_search_button")) {
                        Icon(Icons.Outlined.Search, contentDescription = "Global search", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("home_settings_button")) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        // Daily Progress Hero Card
        item {
            ElevateCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = accent.copy(alpha = 0.35f),
                onClick = { onOpenDailyDetail(activeDate) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedProgressRing(
                        progress = dailyStats.percentage / 100f,
                        size = 112.dp,
                        strokeWidth = 10.dp,
                        primaryColor = accent,
                        secondaryColor = MaterialTheme.colorScheme.secondary,
                        centerSubtitle = "${dailyStats.completed}/${dailyStats.eligible}"
                    )
                    Spacer(Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(
                            label = if (DateUtil.isFutureRelativeToToday(activeDate, realToday)) "PLANNING $year"
                            else "DAILY FOCUS",
                            color = accent
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${dailyStats.percentageInt}% complete",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        val remaining = (dailyStats.eligible - dailyStats.completed).coerceAtLeast(0)
                        Text(
                            text = "$remaining remaining · ${dailyStats.skipped + dailyStats.exempted} skipped/exempt",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Tap to open full day editor →",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Year Progress Strip
        if (prefs.dashboard.showYearProgress) {
            item {
                ElevateCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$year Progress",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = yearProgress.statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { yearProgress.fraction },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = colors.outlineSubtle
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${yearProgress.daysCompleted} elapsed",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        Text(
                            text = "${yearProgress.daysRemaining} remaining",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }
            }
        }

        // Today's Habits Section Header
        item {
            SectionHeader(
                title = "Today's Habits",
                subtitle = "${scheduledToday.size} scheduled on ${DateUtil.prettyShortDate(activeDate)}",
                actionLabel = "Manage",
                onAction = onOpenHabitsManager
            )
        }

        // Habit Checklist Items
        items(scheduledToday, key = { it.effective.habit.id }) { resolved ->
            DashboardHabitRow(
                resolved = resolved,
                onToggle = {
                    onQuickToggleHabit(
                        resolved.effective.habit,
                        resolved.status,
                        resolved.targetForDate,
                        resolved.unitForDate
                    )
                },
                onEdit = { onOpenDailyDetail(activeDate) }
            )
        }

        // Focus Mini Metrics (Study, Walking, Workout, English)
        if (prefs.dashboard.showFocusMetrics) {
            item {
                SectionHeader(
                    title = "Focus Snapshots",
                    subtitle = "Quick view of your key pillars",
                    actionLabel = "Analytics",
                    onAction = onOpenAnalytics
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricBadge(
                        label = "Study",
                        value = HabitCalculator.formatValue(studyEntry?.currentValue, studyEntry?.unitForDate ?: "min"),
                        accent = resolveAccentColor("blue"),
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadge(
                        label = "Walking",
                        value = HabitCalculator.formatValue(walkEntry?.currentValue, walkEntry?.unitForDate ?: "km"),
                        accent = resolveAccentColor("teal"),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricBadge(
                        label = "Workout",
                        value = HabitCalculator.formatValue(workoutEntry?.currentValue, workoutEntry?.unitForDate ?: "min"),
                        accent = resolveAccentColor("cyan"),
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadge(
                        label = "English",
                        value = HabitCalculator.formatValue(engEntry?.currentValue, engEntry?.unitForDate ?: "min"),
                        accent = resolveAccentColor("amber"),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Today's Tasks
        if (prefs.dashboard.showTasks) {
            item {
                ElevateCard {
                    SectionHeader(
                        title = "Today's Tasks",
                        subtitle = "${tasksToday.count { it.isCompleted }}/${tasksToday.size} completed",
                        actionLabel = "Add",
                        onAction = { showAddTaskDialog = true }
                    )
                    Spacer(Modifier.height(8.dp))
                    if (tasksToday.isEmpty()) {
                        Text(
                            text = "No one-time tasks added for this day yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSubtle
                        )
                    } else {
                        tasksToday.forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSaveTask(task.copy(isCompleted = !task.isCompleted)) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = task.isCompleted,
                                    onCheckedChange = { onSaveTask(task.copy(isCompleted = it)) }
                                )
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (task.isCompleted) colors.textMuted else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Weekly Overview Strip
        if (prefs.dashboard.showWeeklyOverview) {
            item {
                ElevateCard {
                    SectionHeader(
                        title = "Weekly Overview",
                        subtitle = "Tap any day to inspect or edit"
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        weekDates.forEach { iso ->
                            val stats = HabitCalculator.computeStatsForDate(
                                yearHabits, workspace.versions, entryMap, iso, realToday
                            )
                            val tileColor = when {
                                stats.eligible > 0 && stats.percentage >= 100f -> colors.completed
                                stats.percentage >= 70f -> colors.highProgress
                                stats.percentage >= 40f -> colors.moderateProgress
                                stats.completed > 0 -> colors.lowProgress
                                else -> colors.emptyCell
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (iso == activeDate) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else colors.surfaceElevated
                                    )
                                    .border(
                                        if (iso == activeDate) 1.dp else 0.dp,
                                        if (iso == activeDate) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onOpenDailyDetail(iso) }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = DateUtil.dayShortName(iso).take(1),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier.size(18.dp).clip(CircleShape).background(tileColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = DateUtil.dayOf(iso).toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = if (stats.completed > 0) Color(0xFFFFFDFA) else colors.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Streaks Card
        if (prefs.dashboard.showStreaks) {
            item {
                ElevateCard(onClick = onOpenGrowth) {
                    SectionHeader(
                        title = "Current Streaks",
                        subtitle = if (prefs.preserveStreakOnSkipExempt) "Skipped & exempted keep rhythm" else "Strict consecutive days",
                        actionLabel = "Growth",
                        onAction = onOpenGrowth
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        topStreaks.forEach { s ->
                            val col = resolveAccentColor(s.colorKey)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                                    .padding(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.LocalFireDepartment,
                                        contentDescription = "Streak",
                                        tint = col,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${s.currentStreak}d",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = s.habitName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Achievements
        if (prefs.dashboard.showAchievements && unlockedAchievements.isNotEmpty()) {
            item {
                ElevateCard(onClick = onOpenGrowth) {
                    SectionHeader(title = "Recent Achievements", actionLabel = "View all", onAction = onOpenGrowth)
                    Spacer(Modifier.height(8.dp))
                    unlockedAchievements.forEach { ach ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.EmojiEvents,
                                contentDescription = ach.title,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ach.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(ach.description, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                        }
                    }
                }
            }
        }

        // Daily Quote (subtle, compact, non-intrusive)
        if (prefs.quotesEnabled && prefs.dashboard.showDailyQuote) {
            item {
                ElevateCard(
                    containerColor = colors.surfaceElevated.copy(alpha = 0.7f),
                    borderColor = colors.outlineSubtle,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DAILY REFLECTION",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "\"${quote.text}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onToggleQuoteFavorite(quote.id, activeDate, quoteFav) }
                            ) {
                                Icon(
                                    imageVector = if (quoteFav) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorite quote",
                                    tint = if (quoteFav) MaterialTheme.colorScheme.tertiary else colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "\"${quote.text}\" — ELEVATE $year")
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share daily note"))
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.Share,
                                    contentDescription = "Share quote",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTaskDialog) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("Add Task · ${DateUtil.prettyShortDate(activeDate)}") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("One-time task") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveTask(
                                DailyTaskEntity(
                                    id = "task_${UUID.randomUUID().toString().take(10)}",
                                    profileId = profile.id,
                                    trackingYear = DateUtil.yearOf(activeDate),
                                    date = activeDate,
                                    title = title.trim()
                                )
                            )
                            showAddTaskDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DashboardHabitRow(
    resolved: ResolvedDailyHabit,
    onToggle: () -> Unit,
    onEdit: () -> Unit
) {
    val colors = ElevateThemeTokens.colors
    val habit = resolved.effective.habit
    val accent = resolveAccentColor(habit.colorKey)
    val isDone = resolved.status == DailyHabitStatus.COMPLETED
    val checkBg by animateColorAsState(
        targetValue = when (resolved.status) {
            DailyHabitStatus.COMPLETED -> colors.completed
            DailyHabitStatus.SKIPPED, DailyHabitStatus.EXEMPTED -> colors.skipped
            DailyHabitStatus.MODIFIED -> colors.modified
            DailyHabitStatus.INCOMPLETE -> colors.lowProgress.copy(alpha = 0.25f)
            else -> Color.Transparent
        },
        label = "check_bg"
    )

    ElevateCard(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        borderColor = if (isDone) colors.completed.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = habitIconForKey(habit.iconKey),
                    contentDescription = resolved.effective.name,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = resolved.effective.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val targetPrefix = if (habit.isLowerBetter) "≤ " else ""
                val valText = if (resolved.currentValue != null) {
                    "${HabitCalculator.formatValue(resolved.currentValue, resolved.unitForDate)} / $targetPrefix${HabitCalculator.formatValue(resolved.targetForDate, resolved.unitForDate)}"
                } else {
                    "Target: $targetPrefix${HabitCalculator.formatValue(resolved.targetForDate, resolved.unitForDate)}"
                }
                Text(
                    text = "$valText · ${resolved.status.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDone) colors.completed else colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Outlined.Edit,
                    contentDescription = "Edit ${resolved.effective.name}",
                    tint = colors.textSubtle,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(checkBg)
                    .border(
                        width = 1.5.dp,
                        color = if (isDone) colors.completed else colors.textSubtle.copy(alpha = 0.6f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = "Completed",
                        tint = Color(0xFFFFFDFA),
                        modifier = Modifier.size(18.dp)
                    )
                } else if (resolved.status == DailyHabitStatus.SKIPPED || resolved.status == DailyHabitStatus.EXEMPTED || resolved.status == DailyHabitStatus.MODIFIED) {
                    Text(
                        text = resolved.status.shortCode,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
