package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppPreferences
import com.example.data.local.DashboardVisibility
import com.example.data.local.ReminderEntity
import com.example.ui.components.ElevateCard
import com.example.ui.components.ProfileAvatarImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.state.ProfileWorkspaceState
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.resolveAccentColor
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SettingsScreen(
    workspace: ProfileWorkspaceState,
    prefs: AppPreferences,
    onSwitchProfile: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onQuotesToggle: (Boolean) -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onQuietHoursChange: (Int, Int) -> Unit,
    onStreakRuleToggle: (Boolean) -> Unit,
    onSaveReminder: (ReminderEntity) -> Unit,
    onDashboardChange: ((DashboardVisibility) -> DashboardVisibility) -> Unit,
    onOpenHabitsManager: () -> Unit,
    onExportCsv: suspend () -> String?,
    onExportJson: suspend () -> String?,
    onExportReport: suspend () -> String?,
    onRestoreJson: (String) -> Unit,
    onResetProfileData: () -> Unit,
    onToast: (String) -> Unit,
    onOpenCompare: () -> Unit = {},
    onCreateProfile: (name: String, tagline: String, accentKey: String, includeStarterHabits: Boolean) -> Unit = { _, _, _, _ -> },
    onDeleteProfile: (String) -> Unit = {},
    signedInName: String? = null,
    signedInEmail: String? = null,
    isSignedIn: Boolean = false,
    isCloudSyncing: Boolean = false,
    onSyncToCloud: () -> Unit = {},
    onSignInWithGoogle: () -> Unit = {},
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = ElevateThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = workspace.activeProfile ?: return
    val accent = resolveAccentColor(profile.accentColorKey)

    var showEditProfile by remember { mutableStateOf(false) }
    var showCreateProfile by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDeleteProfileConfirm by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToast("Notification permission enabled")
        else onToast("Notification permission declined — reminders stay muted")
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = onExportCsv() ?: ""
                context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
                onToast("CSV exported for ${profile.name}")
            }
        }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJson() ?: ""
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                onToast("JSON backup saved for ${profile.name}")
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) onRestoreJson(text)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineLarge)
            Text("Personalize workspace, reminders, theme & backups", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        }

        // Profile Card
        item {
            ElevateCard(borderColor = accent.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProfileAvatarImage(profile.avatarKey, profile.name, size = 54.dp, ringColor = accent, name = profile.name)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(profile.tagline.ifBlank { "Active Workspace" }, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                    TextButton(onClick = { showEditProfile = true }) { Text("Edit") }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onSwitchProfile, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Switch")
                    }
                    OutlinedButton(onClick = onOpenCompare, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Groups, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Compare")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showCreateProfile = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("New Profile")
                    }
                    OutlinedButton(onClick = onOpenHabitsManager, modifier = Modifier.weight(1f)) {
                        Text("Master Habits")
                    }
                }
                if (workspace.profiles.size > 1) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { showDeleteProfileConfirm = true }) {
                        Text("Delete ${profile.name}'s Profile", color = colors.lowProgress)
                    }
                }
            }
        }

        // Google Account & Cloud Sync
        item {
            ElevateCard(containerColor = colors.surfaceElevated) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.CloudSync,
                        contentDescription = "Google Cloud Sync",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Google Account & Cloud Sync", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = when {
                                isSignedIn && !signedInEmail.isNullOrBlank() ->
                                    "${signedInName?.takeIf { it.isNotBlank() } ?: "Signed in"} · $signedInEmail"
                                isSignedIn -> "Signed in with Google"
                                else -> "Using local mode (no account needed). Sign in anytime to sync progress across phones."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (isSignedIn) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSyncToCloud,
                            enabled = !isCloudSyncing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isCloudSyncing) "Syncing..." else "Sync Stats")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Logout, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onSignInWithGoogle,
                        modifier = Modifier.fillMaxWidth().testTag("settings_sign_in_button")
                    ) {
                        Icon(Icons.Outlined.Login, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Sign in with Google")
                    }
                }
            }
        }

        // Theme Mode
        item {
            ElevateCard {
                SectionHeader(title = "Appearance", subtitle = "Beige, sage & brown light aesthetic is the default")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        // Streak & Quotes & Dashboard Visibility
        item {
            ElevateCard {
                SectionHeader(title = "Preferences & Dashboard")
                Spacer(Modifier.height(6.dp))
                ToggleRow("Preserve streak on Skip / Exempt", prefs.preserveStreakOnSkipExempt, onStreakRuleToggle)
                ToggleRow("Daily reflective quotes", prefs.quotesEnabled, onQuotesToggle)
                ToggleRow("Show Year Progress strip", prefs.dashboard.showYearProgress) { v -> onDashboardChange { it.copy(showYearProgress = v) } }
                ToggleRow("Show Today's Tasks card", prefs.dashboard.showTasks) { v -> onDashboardChange { it.copy(showTasks = v) } }
                ToggleRow("Show Focus Snapshots", prefs.dashboard.showFocusMetrics) { v -> onDashboardChange { it.copy(showFocusMetrics = v) } }
                ToggleRow("Show Weekly Overview", prefs.dashboard.showWeeklyOverview) { v -> onDashboardChange { it.copy(showWeeklyOverview = v) } }
                ToggleRow("Show Current Streaks", prefs.dashboard.showStreaks) { v -> onDashboardChange { it.copy(showStreaks = v) } }
                ToggleRow("Show Achievements card", prefs.dashboard.showAchievements) { v -> onDashboardChange { it.copy(showAchievements = v) } }
            }
        }

        // Reminders & Quiet Hours
        item {
            ElevateCard {
                SectionHeader(title = "Reminders & Quiet Hours", subtitle = "Gentle, opt-in notifications")
                Spacer(Modifier.height(6.dp))
                ToggleRow("Enable reminders", prefs.notificationsEnabled) { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    onNotificationsToggle(enabled)
                }
                Text(
                    text = "Quiet hours: ${String.format(Locale.US, "%02d:00", prefs.quietHoursStart)} – ${String.format(Locale.US, "%02d:00", prefs.quietHoursEnd)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = colors.textMuted
                )
                Spacer(Modifier.height(8.dp))
                workspace.reminders.forEach { rem ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rem.title, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = String.format(Locale.US, "%02d:%02d daily", rem.hour, rem.minute),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = colors.textMuted
                            )
                        }
                        Switch(
                            checked = rem.isEnabled,
                            enabled = prefs.notificationsEnabled,
                            onCheckedChange = { checked ->
                                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onSaveReminder(rem.copy(isEnabled = checked))
                            }
                        )
                    }
                }
            }
        }

        // Backup, Export & Restore
        item {
            ElevateCard {
                SectionHeader(title = "Backup, Export & Restore", subtitle = "Strictly isolated to ${profile.name}")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { createCsvLauncher.launch("elevate_${profile.name.lowercase()}_${prefs.selectedYear}.csv") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("CSV")
                    }
                    OutlinedButton(
                        onClick = { createJsonLauncher.launch("elevate_${profile.name.lowercase()}_backup.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("JSON")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { restoreJsonLauncher.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Restore")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val report = onExportReport() ?: return@launch
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                context.startActivity(Intent.createChooser(send, "Share Progress Report"))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Report")
                    }
                }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { showDeleteConfirm = true }) {
                    Text("Reset / Delete ${profile.name}'s Data", color = colors.lowProgress)
                }
            }
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(profile.name) }
        var tag by remember { mutableStateOf(profile.tagline) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateProfile(name, tag)
                    showEditProfile = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Reset ${profile.name}'s Data?") },
            text = { Text("This clears all habit entries, tasks, moods, journals, skills, and sessions for ${profile.name} only. The other profile is completely untouched.") },
            confirmButton = {
                TextButton(onClick = {
                    onResetProfileData()
                    showDeleteConfirm = false
                }) { Text("Delete & Reset", color = colors.lowProgress) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showCreateProfile) {
        CreateProfileDialog(
            selectedYear = prefs.selectedYear,
            onDismiss = { showCreateProfile = false },
            onCreate = { name, tagline, accentKey, includeStarter ->
                onCreateProfile(name, tagline, accentKey, includeStarter)
                showCreateProfile = false
            }
        )
    }

    if (showDeleteProfileConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteProfileConfirm = false },
            title = { Text("Delete ${profile.name}?") },
            text = { Text("This permanently deletes the ${profile.name} profile and all of its local records. Other profiles remain completely untouched.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProfile(profile.id)
                    showDeleteProfileConfirm = false
                }) { Text("Delete Profile", color = colors.lowProgress) }
            },
            dismissButton = { TextButton(onClick = { showDeleteProfileConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
