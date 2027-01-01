package com.example.domain

import com.example.data.local.DailyEntryEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitVersionEntity
import com.example.data.model.DailyHabitStatus
import com.example.data.model.HabitLifecycleStatus
import kotlin.math.roundToInt

data class EffectiveHabitState(
    val habit: HabitEntity,
    val name: String,
    val targetValue: Double,
    val unit: String,
    val weekdaysMask: Int,
    val lifecycleStatus: HabitLifecycleStatus
)

data class ResolvedDailyHabit(
    val effective: EffectiveHabitState,
    val entry: DailyEntryEntity?,
    val status: DailyHabitStatus,
    val isScheduled: Boolean,
    val isFuture: Boolean,
    val targetForDate: Double,
    val unitForDate: String,
    val currentValue: Double?,
    val progressFraction: Float
)

data class CompletionStats(
    val completed: Int = 0,
    val incomplete: Int = 0,
    val skipped: Int = 0,
    val exempted: Int = 0,
    val modified: Int = 0,
    val noRecord: Int = 0,
    val futureCount: Int = 0,
    val eligible: Int = 0
) {
    /** Completed eligible entries / Total eligible entries * 100. Skipped & exempted excluded. */
    val percentage: Float
        get() = if (eligible <= 0) 0f else (completed.toFloat() / eligible.toFloat()) * 100f

    val percentageInt: Int get() = percentage.roundToInt()

    val hasData: Boolean get() = eligible > 0 || skipped > 0 || exempted > 0
}

data class HabitStreakInfo(
    val habitId: String,
    val habitName: String,
    val colorKey: String,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCompletions: Int
)

object HabitCalculator {

    fun resolveEffectiveHabit(
        habit: HabitEntity,
        versions: List<HabitVersionEntity>,
        date: String
    ): EffectiveHabitState {
        val applicable = versions
            .filter {
                it.habitId == habit.id &&
                    it.effectiveFromDate <= date &&
                    (it.effectiveToDate == null || date <= it.effectiveToDate)
            }
            .maxWithOrNull(compareBy({ it.effectiveFromDate }, { it.revision }))

        val lifecycleStr = applicable?.status ?: habit.status
        val lifecycle = HabitLifecycleStatus.entries.firstOrNull { it.name == lifecycleStr }
            ?: HabitLifecycleStatus.ACTIVE

        return EffectiveHabitState(
            habit = habit,
            name = applicable?.name ?: habit.name,
            targetValue = applicable?.targetValue ?: habit.targetValue,
            unit = applicable?.unit ?: habit.unit,
            weekdaysMask = applicable?.weekdaysMask ?: habit.weekdaysMask,
            lifecycleStatus = lifecycle
        )
    }

    fun resolveDailyHabit(
        habit: HabitEntity,
        versions: List<HabitVersionEntity>,
        entry: DailyEntryEntity?,
        date: String,
        today: String = DateUtil.todayIso()
    ): ResolvedDailyHabit {
        val eff = resolveEffectiveHabit(habit, versions, date)
        val isBeforeStart = date < habit.startDate
        val isAfterEnd = habit.endDate != null && date > habit.endDate
        val isPaused = eff.lifecycleStatus == HabitLifecycleStatus.PAUSED
        val isArchived = eff.lifecycleStatus == HabitLifecycleStatus.ARCHIVED
        val isWeekday = DateUtil.isDateScheduled(eff.weekdaysMask, date)
        val isFuture = DateUtil.isFutureRelativeToToday(date, today)

        val scheduledByRule = !isBeforeStart && !isAfterEnd && isWeekday &&
            (!isPaused || entry != null) && (!isArchived || entry != null)

        val rawStatus = entry?.let {
            DailyHabitStatus.entries.firstOrNull { s -> s.name == it.status }
        }

        val effectiveStatus = when {
            rawStatus != null -> rawStatus
            !scheduledByRule -> DailyHabitStatus.NOT_SCHEDULED
            else -> DailyHabitStatus.NO_RECORD
        }

        val target = entry?.targetOverride ?: eff.targetValue
        val unit = entry?.unitOverride ?: eff.unit
        val current = entry?.value

        val progress = when {
            effectiveStatus == DailyHabitStatus.COMPLETED -> 1f
            effectiveStatus == DailyHabitStatus.SKIPPED ||
                effectiveStatus == DailyHabitStatus.EXEMPTED ||
                effectiveStatus == DailyHabitStatus.NOT_SCHEDULED -> 0f
            current != null && target > 0.0 -> {
                if (habit.isLowerBetter) {
                    if (current <= target) 1f else (target / current).toFloat().coerceIn(0f, 0.95f)
                } else {
                    (current / target).toFloat().coerceIn(0f, 1f)
                }
            }
            else -> 0f
        }

        return ResolvedDailyHabit(
            effective = eff,
            entry = entry,
            status = effectiveStatus,
            isScheduled = scheduledByRule && effectiveStatus != DailyHabitStatus.NOT_SCHEDULED,
            isFuture = isFuture,
            targetForDate = target,
            unitForDate = unit,
            currentValue = current,
            progressFraction = progress
        )
    }

    /**
     * Computes stats across a list of resolved daily habit instances.
     * Rules strictly enforced:
     * - Skipped & exempted entries are excluded from denominator.
     * - Paused / archived without explicit entries are NOT_SCHEDULED (excluded).
     * - Future dates WITHOUT explicit entries are NOT counted as incomplete.
     * - Explicit completions or explicit logs on future dates ARE counted.
     */
    fun computeStats(items: List<ResolvedDailyHabit>): CompletionStats {
        var completed = 0
        var incomplete = 0
        var skipped = 0
        var exempted = 0
        var modified = 0
        var noRecord = 0
        var futureCount = 0
        var eligible = 0

        for (item in items) {
            when (item.status) {
                DailyHabitStatus.NOT_SCHEDULED -> Unit
                DailyHabitStatus.SKIPPED -> skipped++
                DailyHabitStatus.EXEMPTED -> exempted++
                DailyHabitStatus.COMPLETED -> {
                    completed++
                    eligible++
                }
                DailyHabitStatus.MODIFIED -> {
                    modified++
                    eligible++
                    if (item.progressFraction >= 1f) completed++
                }
                DailyHabitStatus.INCOMPLETE -> {
                    incomplete++
                    eligible++
                }
                DailyHabitStatus.NO_RECORD -> {
                    if (item.isFuture) {
                        futureCount++
                    } else if (item.isScheduled) {
                        noRecord++
                        eligible++
                    }
                }
            }
        }
        return CompletionStats(
            completed = completed,
            incomplete = incomplete,
            skipped = skipped,
            exempted = exempted,
            modified = modified,
            noRecord = noRecord,
            futureCount = futureCount,
            eligible = eligible
        )
    }

    fun computeStatsForDate(
        habits: List<HabitEntity>,
        versions: List<HabitVersionEntity>,
        entriesByHabitAndDate: Map<Pair<String, String>, DailyEntryEntity>,
        date: String,
        today: String = DateUtil.todayIso()
    ): CompletionStats {
        val resolved = habits.map { habit ->
            resolveDailyHabit(
                habit = habit,
                versions = versions,
                entry = entriesByHabitAndDate[habit.id to date],
                date = date,
                today = today
            )
        }
        return computeStats(resolved)
    }

    fun computeStatsForDates(
        habits: List<HabitEntity>,
        versions: List<HabitVersionEntity>,
        entries: List<DailyEntryEntity>,
        dates: List<String>,
        today: String = DateUtil.todayIso()
    ): CompletionStats {
        val map = entries.associateBy { it.habitId to it.date }
        val resolved = ArrayList<ResolvedDailyHabit>(dates.size * habits.size)
        for (d in dates) {
            for (h in habits) {
                resolved.add(resolveDailyHabit(h, versions, map[h.id to d], d, today))
            }
        }
        return computeStats(resolved)
    }

    fun computeStreakForHabit(
        habit: HabitEntity,
        versions: List<HabitVersionEntity>,
        entries: List<DailyEntryEntity>,
        preserveOnSkipExempt: Boolean,
        endDate: String = DateUtil.todayIso()
    ): HabitStreakInfo {
        val habitEntries = entries.filter { it.habitId == habit.id }.associateBy { it.date }
        val totalCompletions = habitEntries.values.count {
            it.status == DailyHabitStatus.COMPLETED.name
        }

        // Gather all relevant dates from min(startDate, earliestEntry) up to max(endDate, latestEntry)
        val earliestEntry = habitEntries.keys.minOrNull()
        val latestEntry = habitEntries.keys.maxOrNull()
        val startScan = when {
            earliestEntry != null && earliestEntry < habit.startDate -> earliestEntry
            else -> habit.startDate
        }
        val endScan = when {
            latestEntry != null && latestEntry > endDate -> latestEntry
            else -> endDate
        }
        if (startScan > endScan) {
            return HabitStreakInfo(habit.id, habit.name, habit.colorKey, 0, 0, totalCompletions)
        }

        var cursor = startScan
        var running = 0
        var best = 0
        var safety = 0
        while (cursor <= endScan && safety < 1500) {
            val resolved = resolveDailyHabit(habit, versions, habitEntries[cursor], cursor, endDate)
            when (resolved.status) {
                DailyHabitStatus.COMPLETED -> {
                    running++
                    if (running > best) best = running
                }
                DailyHabitStatus.SKIPPED, DailyHabitStatus.EXEMPTED -> {
                    if (!preserveOnSkipExempt) running = 0
                }
                DailyHabitStatus.NOT_SCHEDULED -> Unit
                DailyHabitStatus.MODIFIED -> {
                    if (resolved.progressFraction >= 1f) {
                        running++
                        if (running > best) best = running
                    } else if (!preserveOnSkipExempt) {
                        running = 0
                    }
                }
                DailyHabitStatus.INCOMPLETE -> running = 0
                DailyHabitStatus.NO_RECORD -> {
                    // Only break streak on past days before cursor == today
                    if (!resolved.isFuture && cursor < endDate) running = 0
                }
            }
            cursor = DateUtil.addDays(cursor, 1)
            safety++
        }

        return HabitStreakInfo(
            habitId = habit.id,
            habitName = habit.name,
            colorKey = habit.colorKey,
            currentStreak = running,
            bestStreak = best,
            totalCompletions = totalCompletions
        )
    }

    fun formatValue(value: Double?, unit: String): String {
        if (value == null) return "—"
        val numStr = if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(java.util.Locale.US, "%.1f", value)
        return if (unit.isBlank()) numStr else "$numStr $unit"
    }
}
