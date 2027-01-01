package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ProfileEntity
import com.example.domain.CompletionStats
import com.example.domain.SeedData
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.ElevateCard
import com.example.ui.components.ProfileAvatarImage
import com.example.ui.state.ProfileSummary
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PROFILE_ACCENT_OPTIONS
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.resolveAccentColor

@Composable
fun ProfileSelectScreen(
    profiles: List<ProfileEntity>,
    summaries: List<ProfileSummary>,
    selectedYear: Int,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: (name: String, tagline: String, accentKey: String, includeStarterHabits: Boolean) -> Unit,
    onOpenCompare: () -> Unit,
    signedInName: String? = null,
    signedInEmail: String? = null,
    isSignedIn: Boolean = false,
    onSignInWithGoogle: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val colors = ElevateThemeTokens.colors
    val displayProfiles = profiles.ifEmpty { SeedData.initialProfiles() }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_sage_beige_1798773664987)
    } else null

    var showCreateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Top bar with subtle brand label & theme toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ELEVATE $selectedYear",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (themeMode == ThemeMode.LIGHT) Icons.Outlined.DarkMode
                            else Icons.Outlined.LightMode,
                            contentDescription = "Switch theme",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (isSignedIn) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("picker_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Logout,
                                contentDescription = "Sign out of Google",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onSignInWithGoogle,
                            modifier = Modifier.testTag("picker_sign_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Login,
                                contentDescription = "Sign in with Google",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (isSignedIn && (!signedInEmail.isNullOrBlank() || !signedInName.isNullOrBlank())) {
                Text(
                    text = "Signed in as ${signedInName?.takeIf { it.isNotBlank() } ?: signedInEmail}" +
                        if (!signedInEmail.isNullOrBlank() && !signedInName.isNullOrBlank()) " · $signedInEmail" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            } else {
                Text(
                    text = "Using locally without sign-in · Tap login icon anytime to sync",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }

            Spacer(Modifier.height(12.dp))

            // Light Aesthetic Editorial Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_sage_beige_1798773664987,
                    contentDescription = "ELEVATE 2027 editorial growth banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x28F5F1E9), Color(0xDCF5F1E9))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Choose your workspace",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color(0xFF2B231D)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Separate habits, study logs, mood & journals — with side-by-side progress comparison.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF5D5045)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Quick Action Bar: Create Profile & Compare All
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.weight(1f).testTag("create_profile_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Profile")
                }
                OutlinedButton(
                    onClick = onOpenCompare,
                    modifier = Modifier.weight(1f).testTag("compare_profiles_button")
                ) {
                    Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Compare All")
                }
            }

            Spacer(Modifier.height(18.dp))

            // Profile Cards
            displayProfiles.forEach { profile ->
                val summary = summaries.firstOrNull { it.profile.id == profile.id }
                val accent = resolveAccentColor(profile.accentColorKey)
                val dailyStats = summary?.dailyStats ?: CompletionStats()
                val yearlyStats = summary?.yearlyStats ?: CompletionStats()

                ElevateCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .testTag("profile_card_${profile.name.lowercase()}"),
                    onClick = { onSelectProfile(profile.id) },
                    borderColor = accent.copy(alpha = 0.42f),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatarImage(
                            avatarKey = profile.avatarKey,
                            contentDescription = "${profile.name} avatar",
                            size = 64.dp,
                            ringColor = accent,
                            name = profile.name
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = profile.tagline.ifBlank { "Personal $selectedYear tracker" },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Today: ${dailyStats.percentageInt}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                                Text(
                                    text = "Year: ${yearlyStats.percentageInt}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted
                                )
                            }
                        }
                        AnimatedProgressRing(
                            progress = yearlyStats.percentage / 100f,
                            size = 56.dp,
                            strokeWidth = 5.dp,
                            primaryColor = accent,
                            secondaryColor = MaterialTheme.colorScheme.secondary,
                            centerTitle = "${yearlyStats.percentageInt}%"
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = "Isolated data",
                                tint = colors.textSubtle,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Private local profile storage",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSubtle
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = "Open ${profile.name}",
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            ElevateCard(
                containerColor = colors.surfaceElevated.copy(alpha = 0.75f),
                borderColor = colors.outlineSubtle,
                contentPadding = PaddingValues(14.dp)
            ) {
                Text(
                    text = "Offline-first local profiles",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Anyone can create their own profile on this device. Tap Compare All to view progress side by side or share a stats snapshot with a friend on another phone (private journals stay excluded).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateProfileDialog(
            selectedYear = selectedYear,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, tagline, accentKey, includeStarter ->
                onCreateProfile(name, tagline, accentKey, includeStarter)
                showCreateDialog = false
            }
        )
    }
}

@Composable
fun CreateProfileDialog(
    selectedYear: Int,
    onDismiss: () -> Unit,
    onCreate: (name: String, tagline: String, accentKey: String, includeStarterHabits: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var selectedAccent by remember { mutableStateOf("sage") }
    var includeStarterHabits by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Your Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    placeholder = { Text("e.g. Aarav, Meera") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_profile_name_input")
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Short goal or tagline (optional)") },
                    placeholder = { Text("My $selectedYear growth journey") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Accent palette",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElevateThemeTokens.colors.textMuted
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PROFILE_ACCENT_OPTIONS) { (key, label) ->
                            val swatch = resolveAccentColor(key)
                            val isSelected = selectedAccent == key
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .then(
                                        if (isSelected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { selectedAccent = key },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = "Selected $label",
                                        tint = Color(0xFFFFFDFA),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { includeStarterHabits = !includeStarterHabits },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Start with 9 core habits",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Study, walking, workout, English & more",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElevateThemeTokens.colors.textMuted
                        )
                    }
                    Switch(
                        checked = includeStarterHabits,
                        onCheckedChange = { includeStarterHabits = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, tagline, selectedAccent, includeStarterHabits) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_profile_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
