package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyEntryEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitVersionEntity
import com.example.data.model.DailyHabitStatus
import com.example.domain.DateUtil
import com.example.domain.HabitCalculator
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.resolveAccentColor

/**
 * Signature MindForm-inspired yearly habit matrix adapted cleanly for mobile touch.
 * Left column pins habit icon/name; right region scrolls smoothly across days/months.
 */
@Composable
fun MindFormHabitGrid(
    year: Int,
    monthFilter: Int?, // null = full year 365/366 days, 1..12 = focused month
    habits: List<HabitEntity>,
    versions: List<HabitVersionEntity>,
    entries: List<DailyEntryEntity>,
    selectedDate: String,
    onSelectDate: (String) -> Unit,
    onCellTap: (HabitEntity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ElevateThemeTokens.colors
    val scrollState = rememberScrollState()
    val entryMap = remember(entries) { entries.associateBy { it.habitId to it.date } }
    val realToday = remember { DateUtil.todayIso() }

    val dates = remember(year, monthFilter) {
        if (monthFilter == null) DateUtil.datesInYear(year)
        else DateUtil.datesInMonth(year, monthFilter)
    }

    val cellSize = 26.dp
    val cellGap = 3.dp
    val habitColWidth = 128.dp

    val monthGroups = remember(dates) {
        dates.groupBy { DateUtil.monthOf(it) }.entries.sortedBy { it.key }
    }

    ElevateCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Pinned Habit Name Column
            Column(modifier = Modifier.width(habitColWidth)) {
                // Header spacer matching month + day rows
                Box(
                    modifier = Modifier.height(40.dp).fillMaxWidth(),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(
                        text = "HABIT",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = colors.textSubtle,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                habits.forEach { habit ->
                    val accent = resolveAccentColor(habit.colorKey)
                    Row(
                        modifier = Modifier
                            .height(cellSize + cellGap)
                            .fillMaxWidth()
                            .padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = habitIconForKey(habit.iconKey),
                            contentDescription = habit.name,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Scrollable Day Matrix
            Column(modifier = Modifier.weight(1f).horizontalScroll(scrollState)) {
                // Month labels
                Row {
                    monthGroups.forEach { (monthIdx, monthDates) ->
                        val width = (cellSize + cellGap) * monthDates.size
                        Box(
                            modifier = Modifier.width(width).height(18.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = DateUtil.monthShortName(monthIdx).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                // Day numbers
                Row(modifier = Modifier.height(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    dates.forEach { iso ->
                        val dayNum = DateUtil.dayOf(iso)
                        val isSel = iso == selectedDate
                        Box(
                            modifier = Modifier
                                .width(cellSize + cellGap)
                                .height(20.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    else Color.Transparent
                                )
                                .clickable { onSelectDate(iso) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayNum.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                fontSize = 9.sp,
                                color = if (isSel) MaterialTheme.colorScheme.primary
                                else colors.textMuted
                            )
                        }
                    }
                }
                // Rows per habit
                habits.forEach { habit ->
                    Row(modifier = Modifier.height(cellSize + cellGap), verticalAlignment = Alignment.CenterVertically) {
                        dates.forEach { iso ->
                            val resolved = HabitCalculator.resolveDailyHabit(
                                habit = habit,
                                versions = versions,
                                entry = entryMap[habit.id to iso],
                                date = iso,
                                today = realToday
                            )
                            val (bgColor, labelColor, symbol) = when (resolved.status) {
                                DailyHabitStatus.COMPLETED -> Triple(colors.completed, Color(0xFFFFFDFA), "✓")
                                DailyHabitStatus.MODIFIED -> Triple(colors.modified, Color(0xFFFFFDFA), "M")
                                DailyHabitStatus.SKIPPED -> Triple(colors.skipped, MaterialTheme.colorScheme.onSurface, "S")
                                DailyHabitStatus.EXEMPTED -> Triple(colors.skipped.copy(alpha = 0.7f), MaterialTheme.colorScheme.onSurface, "E")
                                DailyHabitStatus.INCOMPLETE -> Triple(colors.lowProgress.copy(alpha = 0.9f), Color(0xFFFFFDFA), "×")
                                DailyHabitStatus.NOT_SCHEDULED -> Triple(Color.Transparent, colors.textSubtle, "")
                                DailyHabitStatus.NO_RECORD -> {
                                    if (resolved.progressFraction >= 0.75f) Triple(colors.highProgress, Color(0xFFFFFDFA), "•")
                                    else if (resolved.progressFraction >= 0.4f) Triple(colors.moderateProgress, Color(0xFF2B231D), "•")
                                    else if (resolved.progressFraction > 0f) Triple(colors.lowProgress.copy(alpha = 0.65f), Color.White, "•")
                                    else Triple(colors.emptyCell, colors.textSubtle, "")
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .padding(1.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(bgColor)
                                    .then(
                                        if (iso == selectedDate) Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(5.dp)
                                        ) else if (resolved.status == DailyHabitStatus.NOT_SCHEDULED) Modifier.border(
                                            0.5.dp,
                                            colors.outlineSubtle,
                                            RoundedCornerShape(5.dp)
                                        ) else Modifier
                                    )
                                    .clickable { onCellTap(habit, iso) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (symbol.isNotEmpty()) {
                                    Text(
                                        text = symbol,
                                        fontSize = 9.sp,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = labelColor
                                    )
                                }
                            }
                            Spacer(Modifier.width(cellGap))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        HeatmapLegendRow()
    }
}

@Composable
fun HeatmapLegendRow(modifier: Modifier = Modifier) {
    val colors = ElevateThemeTokens.colors
    val items = listOf(
        Triple("Done ✓", colors.completed, "Completed"),
        Triple("High", colors.highProgress, "High progress"),
        Triple("Mid", colors.moderateProgress, "Moderate"),
        Triple("Low ×", colors.lowProgress, "Low or incomplete"),
        Triple("Mod M", colors.modified, "Modified"),
        Triple("S/E", colors.skipped, "Skipped or exempted"),
        Triple("None", colors.emptyCell, "No record")
    )
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (label, color, _) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        }
    }
}
