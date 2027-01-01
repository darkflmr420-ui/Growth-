package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.ElevateCard
import com.example.ui.components.ProfileAvatarImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.state.ProfileSummary
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.resolveAccentColor
import java.util.Locale

enum class CompareMetricFilter(val label: String) {
    OVERVIEW("Overview"),
    HABITS("Habits"),
    FOCUS("Focus"),
    GROWTH("Growth")
}

@Composable
fun ProfileComparisonScreen(
    summaries: List<ProfileSummary>,
    importedSnapshots: List<ProfileSummary>,
    activeProfileId: String?,
    selectedYear: Int,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onBuildShareSnapshot: (ProfileSummary) -> String,
    onImportSnapshotJson: (String) -> Unit,
    onRemoveImportedSnapshot: (String) -> Unit,
    isCloudSyncing: Boolean = false,
    cloudError: String? = null,
    onSyncToCloud: () -> Unit = {},
    isSignedIn: Boolean = false,
    onSignInWithGoogle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val colors = ElevateThemeTokens.colors
    val context = LocalContext.current
    val allProfiles = remember(summaries, importedSnapshots) { summaries + importedSnapshots }

    var filter by remember { mutableStateOf(CompareMetricFilter.OVERVIEW) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showSharePicker by remember { mutableStateOf(false) }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                onImportSnapshotJson(content)
            }
        }
    }

    val shareSnapshot: (ProfileSummary) -> Unit = { target ->
        val json = onBuildShareSnapshot(target)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${target.profile.name} — ELEVATE $selectedYear Snapshot")
            putExtra(Intent.EXTRA_TEXT, json)
        }
        context.startActivity(Intent.createChooser(send, "Share ${target.profile.name}'s Snapshot"))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("compare_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Profile Progress",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Compare $selectedYear milestones across profiles",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            val active = summaries.firstOrNull { it.profile.id == activeProfileId }
                            if (active != null) shareSnapshot(active)
                            else if (summaries.size == 1) shareSnapshot(summaries.first())
                            else showSharePicker = true
                        },
                        modifier = Modifier.testTag("compare_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share snapshot",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CompareMetricFilter.entries) { item ->
                        FilterChip(
                            selected = filter == item,
                            onClick = { filter = item },
                            label = { Text(item.label) }
                        )
                    }
                }
            }

            // Side-by-side overview cards
            if (allProfiles.isNotEmpty() && (filter == CompareMetricFilter.OVERVIEW || filter == CompareMetricFilter.HABITS)) {
                item {
                    SectionHeader(
                        title = "At a Glance",
                        subtitle = "${summaries.size} on this device" +
                            if (importedSnapshots.isNotEmpty()) " · ${importedSnapshots.size} imported" else ""
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(allProfiles, key = { it.profile.id }) { summary ->
                            val accent = resolveAccentColor(summary.profile.accentColorKey)
                            ElevateCard(
                                modifier = Modifier
                                    .width(205.dp)
                                    .testTag("compare_card_${summary.profile.name.lowercase()}"),
                                borderColor = accent.copy(alpha = 0.42f),
                                onClick = if (!summary.isImportedSnapshot) {
                                    { onOpenProfile(summary.profile.id) }
                                } else null,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        ProfileAvatarImage(
                                            avatarKey = summary.profile.avatarKey,
                                            contentDescription = summary.profile.name,
                                            size = 38.dp,
                                            ringColor = accent,
                                            name = summary.profile.name
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = summary.profile.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (summary.isImportedSnapshot) {
                                                Text(
                                                    text = "Snapshot",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textSubtle
                                                )
                                            }
                                        }
                                    }
                                    if (summary.isImportedSnapshot) {
                                        IconButton(onClick = { onRemoveImportedSnapshot(summary.profile.id) }) {
                                            Icon(
                                                Icons.Outlined.Close,
                                                contentDescription = "Remove snapshot",
                                                tint = colors.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AnimatedProgressRing(
                                        progress = summary.yearlyStats.percentage / 100f,
                                        size = 62.dp,
                                        strokeWidth = 6.dp,
                                        primaryColor = accent,
                                        secondaryColor = MaterialTheme.colorScheme.secondary,
                                        centerTitle = "${summary.yearlyStats.percentageInt}%"
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Today ${summary.dailyStats.percentageInt}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = MonoFontFamily,
                                            color = accent
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Outlined.LocalFireDepartment,
                                                contentDescription = "Best streak",
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                text = "${summary.bestStreak}d best",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = MonoFontFamily,
                                                color = colors.textMuted
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Outlined.EmojiEvents,
                                                contentDescription = "Achievements",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                text = "${summary.achievementsUnlocked}/${summary.achievementsTotal}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = MonoFontFamily,
                                                color = colors.textMuted
                                            )
                                        }
                                    }
                                }
                                if (!summary.isImportedSnapshot) {
                                    Spacer(Modifier.height(10.dp))
                                    StatusPill(
                                        label = if (summary.profile.id == activeProfileId) "ACTIVE" else "OPEN PROFILE",
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Head-to-head metric bars
            if (filter == CompareMetricFilter.OVERVIEW || filter == CompareMetricFilter.HABITS) {
                item {
                    ComparisonBarCard(
                        title = "Today's Completion",
                        subtitle = "Completed vs eligible habits today",
                        summaries = allProfiles,
                        valueProvider = { it.dailyStats.percentage.toDouble() },
                        maxOverride = 100.0,
                        labelFormatter = { s -> "${s.dailyStats.percentageInt}% (${s.dailyStats.completed}/${s.dailyStats.eligible})" }
                    )
                }
                item {
                    ComparisonBarCard(
                        title = "$selectedYear Yearly Completion",
                        subtitle = "Full-year consistency rate",
                        summaries = allProfiles,
                        valueProvider = { it.yearlyStats.percentage.toDouble() },
                        maxOverride = 100.0,
                        labelFormatter = { s -> "${s.yearlyStats.percentageInt}% (${s.yearlyStats.completed}/${s.yearlyStats.eligible})" }
                    )
                }
                item {
                    ComparisonBarCard(
                        title = "Best Streak",
                        subtitle = "Longest consecutive habit streak",
                        summaries = allProfiles,
                        valueProvider = { it.bestStreak.toDouble() },
                        labelFormatter = { s -> "${s.bestStreak}d (now ${s.topCurrentStreak}d)" }
                    )
                }
            }

            if (filter == CompareMetricFilter.OVERVIEW || filter == CompareMetricFilter.FOCUS) {
                item {
                    ComparisonBarCard(
                        title = "Study Time",
                        subtitle = "Logged sessions & study habit minutes",
                        summaries = allProfiles,
                        valueProvider = { it.studyMinutes / 60.0 },
                        labelFormatter = { s -> String.format(Locale.US, "%.1f hrs", s.studyMinutes / 60.0) }
                    )
                }
                item {
                    ComparisonBarCard(
                        title = "Walking Distance",
                        subtitle = "Combined walking logs",
                        summaries = allProfiles,
                        valueProvider = { it.walkingKm },
                        labelFormatter = { s -> String.format(Locale.US, "%.1f km", s.walkingKm) }
                    )
                }
                item {
                    ComparisonBarCard(
                        title = "Workout Time",
                        subtitle = "Combined physical training",
                        summaries = allProfiles,
                        valueProvider = { it.workoutMinutes / 60.0 },
                        labelFormatter = { s -> String.format(Locale.US, "%.1f hrs", s.workoutMinutes / 60.0) }
                    )
                }
                item {
                    ComparisonBarCard(
                        title = "English & Communication",
                        subtitle = "Practice & speaking sessions",
                        summaries = allProfiles,
                        valueProvider = { it.englishMinutes / 60.0 },
                        labelFormatter = { s -> String.format(Locale.US, "%.1f hrs", s.englishMinutes / 60.0) }
                    )
                }
            }

            if (filter == CompareMetricFilter.OVERVIEW || filter == CompareMetricFilter.GROWTH) {
                item {
                    ComparisonBarCard(
                        title = "Skill Milestones Completed",
                        subtitle = "Achieved milestones across 2027 skills",
                        summaries = allProfiles,
                        valueProvider = { it.milestonesCompleted.toDouble() },
                        labelFormatter = { s -> "${s.milestonesCompleted} done · ${s.skillsCount} skills" }
                    )
                }
                item {
                    ComparisonBarCard(
                        title = "Achievements Unlocked",
                        subtitle = "Badges earned through real progress",
                        summaries = allProfiles,
                        valueProvider = { it.achievementsUnlocked.toDouble() },
                        labelFormatter = { s -> "${s.achievementsUnlocked}/${s.achievementsTotal}" }
                    )
                }
                item {
                    ElevateCard(
                        containerColor = colors.surfaceElevated,
                        borderColor = colors.outlineSubtle
                    ) {
                        SectionHeader(
                            title = "Journal Privacy",
                            subtitle = "Personal reflections are never shared in snapshots"
                        )
                        Spacer(Modifier.height(6.dp))
                        summaries.forEach { s ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(s.profile.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${s.journalCount} private entries",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = MonoFontFamily,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }
            }

            // Share & Import across phones
            item {
                ElevateCard(
                    containerColor = colors.surfaceElevated.copy(alpha = 0.85f),
                    borderColor = MaterialTheme.colorScheme.outline
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CloudSync,
                            contentDescription = "Google Cloud Sync",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Google Cloud Comparison",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tap Sync Now to publish your non-private progress stats so friends signed in with Google can view them live. Private journals are never uploaded.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                            if (!cloudError.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = cloudError,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.lowProgress
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (isSignedIn) {
                        Button(
                            onClick = onSyncToCloud,
                            enabled = !isCloudSyncing,
                            modifier = Modifier.fillMaxWidth().testTag("sync_cloud_button")
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isCloudSyncing) "Syncing..." else "Sync My Progress to Cloud")
                        }
                    } else {
                        Button(
                            onClick = onSignInWithGoogle,
                            modifier = Modifier.fillMaxWidth().testTag("compare_sign_in_button")
                        ) {
                            Icon(Icons.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign in with Google to Sync")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val active = summaries.firstOrNull { it.profile.id == activeProfileId }
                                if (active != null) shareSnapshot(active)
                                else if (summaries.size == 1) shareSnapshot(summaries.first())
                                else showSharePicker = true
                            },
                            modifier = Modifier.weight(1f).testTag("share_snapshot_btn")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share File")
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.weight(1f).testTag("import_snapshot_btn")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Snapshot")
                        }
                    }
                }
            }
        }
    }

    if (showSharePicker) {
        AlertDialog(
            onDismissRequest = { showSharePicker = false },
            title = { Text("Share Profile Snapshot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Choose which profile's summary stats to share (no private journal text is included).",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    summaries.forEach { s ->
                        OutlinedButton(
                            onClick = {
                                showSharePicker = false
                                shareSnapshot(s)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${s.profile.name} (${s.yearlyStats.percentageInt}% year)")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSharePicker = false }) { Text("Close") }
            }
        )
    }

    if (showImportDialog) {
        var rawJson by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Friend Snapshot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste a friend's ELEVATE snapshot JSON message or pick a saved file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    OutlinedTextField(
                        value = rawJson,
                        onValueChange = { rawJson = it },
                        label = { Text("Snapshot JSON") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            importFileLauncher.launch(arrayOf("application/json", "text/*"))
                            showImportDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Snapshot File")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (rawJson.isNotBlank()) {
                            onImportSnapshotJson(rawJson)
                            showImportDialog = false
                        }
                    }
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ComparisonBarCard(
    title: String,
    subtitle: String,
    summaries: List<ProfileSummary>,
    valueProvider: (ProfileSummary) -> Double,
    labelFormatter: (ProfileSummary) -> String,
    maxOverride: Double? = null
) {
    val colors = ElevateThemeTokens.colors
    val maxValue = maxOverride ?: (summaries.maxOfOrNull { valueProvider(it) }?.takeIf { it > 0.0 } ?: 1.0)
    ElevateCard {
        SectionHeader(title = title, subtitle = subtitle)
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            summaries.forEach { summary ->
                val accent = resolveAccentColor(summary.profile.accentColorKey)
                val fraction = (valueProvider(summary) / maxValue).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = summary.profile.name + if (summary.isImportedSnapshot) " (Snapshot)" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = labelFormatter(summary),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = MonoFontFamily,
                            color = accent
                        )
                    }
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = accent,
                        trackColor = colors.surfaceHigh
                    )
                }
            }
        }
    }
}
