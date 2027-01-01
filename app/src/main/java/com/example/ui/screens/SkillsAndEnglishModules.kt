package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PracticeSessionEntity
import com.example.data.local.SkillEntity
import com.example.data.local.SkillMilestoneEntity
import com.example.domain.DateUtil
import com.example.ui.components.ChartDatum
import com.example.ui.components.ElevateCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InteractiveBarChart
import com.example.ui.components.MetricBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.resolveAccentColor
import java.util.UUID

@Composable
fun SkillsModuleContent(
    profileId: String,
    selectedYear: Int,
    skills: List<SkillEntity>,
    milestones: List<SkillMilestoneEntity>,
    sessions: List<PracticeSessionEntity>,
    onSaveSkill: (SkillEntity) -> Unit,
    onDeleteSkill: (String) -> Unit,
    onSaveMilestone: (SkillMilestoneEntity) -> Unit,
    onSaveSession: (PracticeSessionEntity) -> Unit
) {
    val colors = ElevateThemeTokens.colors
    var showAddSkill by remember { mutableStateOf(false) }
    var milestoneTargetSkill by remember { mutableStateOf<SkillEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Skill Timeline · $selectedYear", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = { showAddSkill = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Skill")
                }
            }
        }

        if (skills.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Lightbulb,
                    title = "Build a skill by Dec 31, $selectedYear",
                    message = "Add Programming, Design, Writing, Public Speaking, or any custom skill with a Jan–Dec milestone timeline and projects.",
                    actionLabel = "Create First Skill",
                    onAction = { showAddSkill = true }
                )
            }
        } else {
            items(skills, key = { it.id }) { skill ->
                val skillMilestones = milestones.filter { it.skillId == skill.id }.sortedBy { it.monthIndex }
                val completed = skillMilestones.count { it.isCompleted }
                val accent = resolveAccentColor(skill.colorKey)

                ElevateCard(borderColor = accent.copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(skill.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${skill.startingProficiency} → ${skill.goal.ifBlank { "Mastery goal" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                        StatusPill("$completed/${skillMilestones.size} done", accent)
                        IconButton(onClick = { onDeleteSkill(skill.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete skill", tint = colors.textSubtle, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (skill.resources.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Resources: ${skill.resources}", style = MaterialTheme.typography.labelSmall, color = colors.textSubtle)
                    }
                    Spacer(Modifier.height(10.dp))
                    // Jan..Dec mini timeline bar
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..12).forEach { m ->
                            val monthDone = skillMilestones.any { it.monthIndex == m && it.isCompleted }
                            val hasMilestone = skillMilestones.any { it.monthIndex == m }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            monthDone -> colors.completed
                                            hasMilestone -> accent.copy(alpha = 0.25f)
                                            else -> colors.emptyCell
                                        }
                                    )
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = DateUtil.monthShortName(m).take(1),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = if (monthDone) androidx.compose.ui.graphics.Color(0xFFFFFDFA) else colors.textMuted
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    skillMilestones.forEach { ms ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSaveMilestone(
                                        ms.copy(
                                            isCompleted = !ms.isCompleted,
                                            completedDate = if (!ms.isCompleted) DateUtil.todayIso() else null
                                        )
                                    )
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (ms.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = ms.title,
                                tint = if (ms.isCompleted) colors.completed else colors.textSubtle,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${DateUtil.monthShortName(ms.monthIndex)} · ${ms.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                if (ms.projectNote.isNotBlank()) {
                                    Text("Built: ${ms.projectNote}", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { milestoneTargetSkill = skill }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Milestone")
                        }
                        TextButton(
                            onClick = {
                                onSaveSession(
                                    PracticeSessionEntity(
                                        id = "ses_${UUID.randomUUID().toString().take(8)}",
                                        profileId = profileId,
                                        module = "SKILL",
                                        referenceId = skill.id,
                                        trackingYear = selectedYear,
                                        date = DateUtil.defaultDateForYear(selectedYear),
                                        durationMinutes = 30,
                                        subjectOrSkill = skill.name,
                                        notes = "30m practice session"
                                    )
                                )
                            }
                        ) {
                            Text("+30m Session")
                        }
                    }
                }
            }
        }
    }

    if (showAddSkill) {
        var name by remember { mutableStateOf("") }
        var goal by remember { mutableStateOf("") }
        var startLevel by remember { mutableStateOf("Beginner") }
        var resources by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSkill = false },
            title = { Text("New Skill") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Skill Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = startLevel, onValueChange = { startLevel = it }, label = { Text("Starting Proficiency") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("Personal Goal by Dec 31") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = resources, onValueChange = { resources = it }, label = { Text("Resources / Courses") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onSaveSkill(
                            SkillEntity(
                                id = "skill_${UUID.randomUUID().toString().take(8)}",
                                profileId = profileId,
                                name = name.trim(),
                                startingProficiency = startLevel.trim().ifBlank { "Beginner" },
                                goal = goal.trim(),
                                resources = resources.trim(),
                                targetYear = selectedYear
                            )
                        )
                        showAddSkill = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddSkill = false }) { Text("Cancel") } }
        )
    }

    milestoneTargetSkill?.let { skill ->
        var title by remember { mutableStateOf("") }
        var monthIdx by remember { mutableIntStateOf(1) }
        var projectNote by remember { mutableStateOf("") }
        var capabilityNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { milestoneTargetSkill = null },
            title = { Text("Add Milestone · ${skill.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Milestone Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..12).forEach { m ->
                            FilterChip(selected = monthIdx == m, onClick = { monthIdx = m }, label = { Text(DateUtil.monthShortName(m)) })
                        }
                    }
                    OutlinedTextField(value = projectNote, onValueChange = { projectNote = it }, label = { Text("What you built / practiced") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = capabilityNote, onValueChange = { capabilityNote = it }, label = { Text("What you can now do") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        onSaveMilestone(
                            SkillMilestoneEntity(
                                id = "ms_${UUID.randomUUID().toString().take(8)}",
                                skillId = skill.id,
                                profileId = profileId,
                                title = title.trim(),
                                monthIndex = monthIdx,
                                projectNote = projectNote.trim(),
                                capabilityNote = capabilityNote.trim()
                            )
                        )
                        milestoneTargetSkill = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { milestoneTargetSkill = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun EnglishModuleContent(
    profileId: String,
    selectedYear: Int,
    selectedDate: String,
    sessions: List<PracticeSessionEntity>,
    onSaveSession: (PracticeSessionEntity) -> Unit,
    onDeleteSession: (String) -> Unit
) {
    val colors = ElevateThemeTokens.colors
    var showLogDialog by remember { mutableStateOf(false) }
    val yearSessions = sessions.filter { it.trackingYear == selectedYear }
    val totalMins = yearSessions.sumOf { it.durationMinutes }
    val speakingMins = yearSessions.filter { it.subCategory == "Speaking" || it.subCategory == "Conversation" }.sumOf { it.durationMinutes }
    val listeningMins = yearSessions.filter { it.subCategory == "Listening" }.sumOf { it.durationMinutes }
    val vocabCount = yearSessions.count { it.vocabularyAdded.isNotBlank() }

    val monthlyBars = (1..12).map { m ->
        val mins = yearSessions.filter { DateUtil.monthOf(it.date) == m }.sumOf { it.durationMinutes }
        ChartDatum(DateUtil.monthShortName(m), mins.toFloat(), "$mins min")
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevateCard {
                SectionHeader(
                    title = "English & Communication",
                    subtitle = "$selectedYear practice totals",
                    actionLabel = "Log Session",
                    onAction = { showLogDialog = true }
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBadge("Total", "${totalMins / 60}h ${totalMins % 60}m", resolveAccentColor("teal"), Modifier.weight(1f))
                    MetricBadge("Speaking", "${speakingMins}m", resolveAccentColor("cyan"), Modifier.weight(1f))
                    MetricBadge("Listen", "${listeningMins}m", resolveAccentColor("amber"), Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Text("Vocabulary logs recorded: $vocabCount", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Spacer(Modifier.height(12.dp))
                InteractiveBarChart(data = monthlyBars, unitSuffix = "m", accentColor = resolveAccentColor("teal"))
            }
        }

        if (yearSessions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Mic,
                    title = "Log your first English practice",
                    message = "Track Speaking, Conversation, Pronunciation, Listening, Reading, Writing, Fluency, and Presentation sessions.",
                    actionLabel = "Log Practice Session",
                    onAction = { showLogDialog = true }
                )
            }
        } else {
            items(yearSessions, key = { it.id }) { ses ->
                ElevateCard(contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ses.subCategory.ifBlank { ses.module }} · ${ses.durationMinutes} min", style = MaterialTheme.typography.titleSmall)
                            Text(DateUtil.prettyDate(ses.date), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            if (ses.notes.isNotBlank()) Text(ses.notes, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            if (ses.vocabularyAdded.isNotBlank()) Text("Vocab: ${ses.vocabularyAdded}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            if (ses.expressionsLearned.isNotBlank()) Text("Expressions: ${ses.expressionsLearned}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        IconButton(onClick = { onDeleteSession(ses.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete session", tint = colors.textSubtle, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        val cats = listOf("Speaking", "Conversation", "Pronunciation", "Listening", "Reading", "Writing", "Fluency", "Presentation")
        var subCat by remember { mutableStateOf("Speaking") }
        var minutesStr by remember { mutableStateOf("20") }
        var vocab by remember { mutableStateOf("") }
        var expressions by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var confidence by remember { mutableIntStateOf(3) }

        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("Log Practice · ${DateUtil.prettyShortDate(selectedDate)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cats.forEach { c ->
                            FilterChip(selected = subCat == c, onClick = { subCat = c }, label = { Text(c) })
                        }
                    }
                    OutlinedTextField(value = minutesStr, onValueChange = { minutesStr = it.filter { ch -> ch.isDigit() } }, label = { Text("Duration (minutes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vocab, onValueChange = { vocab = it }, label = { Text("New vocabulary (optional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = expressions, onValueChange = { expressions = it }, label = { Text("Expressions learned") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Topic") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Confidence:", style = MaterialTheme.typography.labelSmall)
                        (1..5).forEach { r ->
                            FilterChip(selected = confidence == r, onClick = { confidence = r }, label = { Text("$r") })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val module = if (subCat in listOf("Fluency", "Presentation")) "COMMUNICATION" else "ENGLISH"
                    onSaveSession(
                        PracticeSessionEntity(
                            id = "eng_${UUID.randomUUID().toString().take(8)}",
                            profileId = profileId,
                            module = module,
                            trackingYear = DateUtil.yearOf(selectedDate),
                            date = selectedDate,
                            durationMinutes = minutesStr.toIntOrNull()?.coerceAtLeast(1) ?: 15,
                            subCategory = subCat,
                            notes = notes.trim(),
                            vocabularyAdded = vocab.trim(),
                            expressionsLearned = expressions.trim(),
                            confidenceRating = confidence
                        )
                    )
                    showLogDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLogDialog = false }) { Text("Cancel") } }
        )
    }
}
