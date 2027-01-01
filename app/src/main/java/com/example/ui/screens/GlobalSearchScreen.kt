package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.ElevateCard
import com.example.ui.components.StatusPill
import com.example.ui.state.ProfileWorkspaceState
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.resolveAccentColor

private data class SearchResultItem(
    val id: String,
    val typeLabel: String,
    val title: String,
    val subtitle: String,
    val colorKey: String,
    val onClick: () -> Unit
)

@Composable
fun GlobalSearchScreen(
    workspace: ProfileWorkspaceState,
    onBack: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenDate: (String) -> Unit,
    onOpenSkills: () -> Unit,
    onOpenJournalDate: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = ElevateThemeTokens.colors
    var query by remember { mutableStateOf("") }

    val results = remember(query, workspace) {
        if (query.isBlank()) emptyList()
        else {
            val q = query.trim()
            val out = mutableListOf<SearchResultItem>()
            workspace.habits.filter {
                it.name.contains(q, true) || it.category.contains(q, true) || it.description.contains(q, true)
            }.forEach { h ->
                out.add(SearchResultItem("h_${h.id}", "Habit", h.name, "${h.category} · ${h.trackingYear}", h.colorKey, onOpenHabits))
            }
            workspace.tasks.filter { it.title.contains(q, true) || it.date.contains(q) }.forEach { t ->
                out.add(SearchResultItem("t_${t.id}", "Task", t.title, t.date, "blue") { onOpenDate(t.date) })
            }
            workspace.journals.filter {
                !it.isPrivacyHidden && (it.wentWell.contains(q, true) || it.learned.contains(q, true) || it.freeformText.contains(q, true) || it.date.contains(q))
            }.forEach { j ->
                out.add(SearchResultItem("j_${j.id}", "Journal", j.date, j.wentWell.ifBlank { j.freeformText }.take(60), "teal") { onOpenJournalDate(j.date) })
            }
            workspace.skills.filter { it.name.contains(q, true) || it.goal.contains(q, true) }.forEach { s ->
                out.add(SearchResultItem("s_${s.id}", "Skill", s.name, s.goal, s.colorKey, onOpenSkills))
            }
            if (Regex("""^\d{4}-\d{2}-\d{2}$""").matches(q)) {
                out.add(SearchResultItem("d_$q", "Date", "Open $q", "View independent daily record", "orange") { onOpenDate(q) })
            }
            out
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.canvas)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text("Global Search", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search habits, tasks, journal, skills, or YYYY-MM-DD") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(results, key = { it.id }) { item ->
                ElevateCard(onClick = item.onClick, contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1)
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(item.typeLabel, resolveAccentColor(item.colorKey))
                    }
                }
            }
        }
    }
}
