package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.DailyHabitStatus
import com.example.domain.DateUtil
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutGoogle
import kotlinx.coroutines.launch
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DailyDetailScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.GrowthScreen
import com.example.ui.screens.GrowthSubTab
import com.example.ui.screens.HabitsManagerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileComparisonScreen
import com.example.ui.screens.ProfileSelectScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.ElevateViewModel
import com.example.ui.theme.ElevateTheme
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class PrimaryTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    CALENDAR("Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    ANALYTICS("Analytics", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    GROWTH("Growth", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

sealed interface AppOverlay {
    data object None : AppOverlay
    data class DailyDetail(val date: String) : AppOverlay
    data object HabitsManager : AppOverlay
    data object GlobalSearch : AppOverlay
    data object ProfileComparison : AppOverlay
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as ElevateApplication).container
        setContent {
            val rootScope = rememberCoroutineScope()
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            val prefsFlowState by appContainer.preferences.preferencesFlow.collectAsStateWithLifecycle(initialValue = null)
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            val loadedPrefs = prefsFlowState
            val skipSignIn = loadedPrefs?.continueWithoutSignIn == true

            if (loadedPrefs == null) {
                // Brief frame while DataStore reads preference
                ElevateTheme(themeMode = ThemeMode.LIGHT) {
                    Box(modifier = Modifier.fillMaxSize().background(ElevateThemeTokens.colors.canvas))
                }
            } else if (currentUser == null && !skipSignIn) {
                ElevateTheme(themeMode = loadedPrefs.themeMode) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                            rootScope.launch { appContainer.preferences.setContinueWithoutSignIn(false) }
                        },
                        onContinueWithoutSignIn = {
                            rootScope.launch { appContainer.preferences.setContinueWithoutSignIn(true) }
                        },
                        allowAutoSignIn = false
                    )
                }
            } else {
                val user = currentUser
                val sessionKey = user?.uid ?: "local_guest"
                val isSignedIn = user != null
                key(sessionKey) {
                    val viewModel: ElevateViewModel = viewModel(
                        key = sessionKey,
                        factory = viewModelFactory {
                            initializer {
                                ElevateViewModel(
                                    repository = appContainer.repository,
                                    preferences = appContainer.preferences,
                                    reminderScheduler = appContainer.reminderScheduler,
                                    cloudRepository = if (isSignedIn) appContainer.cloudRepository else null
                                )
                            }
                        }
                    )
                    if (user != null) {
                        LaunchedEffect(user.uid) {
                            appContainer.preferences.setContinueWithoutSignIn(false)
                            viewModel.ensureCloudAccount(
                                displayName = user.displayName ?: user.email ?: "ELEVATE Member",
                                email = user.email,
                                photoUrl = user.photoUrl?.toString()
                            )
                        }
                    }
                    ElevateAppRoot(
                        viewModel = viewModel,
                        signedInName = user?.displayName,
                        signedInEmail = user?.email,
                        isSignedIn = isSignedIn,
                        onSignedOutClearSkip = {
                            rootScope.launch { appContainer.preferences.setContinueWithoutSignIn(false) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ElevateAppRoot(
    viewModel: ElevateViewModel,
    signedInName: String? = null,
    signedInEmail: String? = null,
    isSignedIn: Boolean = false,
    onSignedOutClearSkip: () -> Unit = {}
) {
    val context = LocalContext.current
    val appScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val prefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val summaries by viewModel.profileSummaries.collectAsStateWithLifecycle()
    val importedSnapshots by viewModel.importedSnapshots.collectAsStateWithLifecycle()
    val cloudCards by viewModel.cloudCommunityCards.collectAsStateWithLifecycle()
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsStateWithLifecycle()
    val cloudError by viewModel.cloudError.collectAsStateWithLifecycle()
    val workspace by viewModel.workspace.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()

    val combinedExternalSnapshots = remember(cloudCards, importedSnapshots) {
        cloudCards + importedSnapshots
    }
    val handleSignOut: () -> Unit = {
        onSignedOutClearSkip()
        signOutGoogle(credentialManager, appScope)
    }
    val handleSignInWithGoogle: () -> Unit = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { viewModel.showToast("Signed in with Google") },
            onAuthError = { msg -> viewModel.showToast(msg) },
            scope = appScope,
            onAuthCancelled = { viewModel.showToast("Sign-in cancelled") }
        )
    }

    ElevateTheme(themeMode = prefs.themeMode) {
        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(toastMsg) {
            toastMsg?.let {
                snackbarHostState.showSnackbar(it)
                viewModel.clearToast()
            }
        }

        val reducedMotion = ElevateThemeTokens.reducedMotion
        val activeProfile = workspace.activeProfile
        var showCompareFromPicker by remember { mutableStateOf(false) }

        if (activeProfile == null) {
            if (showCompareFromPicker) {
                ProfileComparisonScreen(
                    summaries = summaries,
                    importedSnapshots = combinedExternalSnapshots,
                    activeProfileId = null,
                    selectedYear = prefs.selectedYear,
                    onBack = { showCompareFromPicker = false },
                    onOpenProfile = { id ->
                        showCompareFromPicker = false
                        viewModel.selectProfile(id)
                    },
                    onBuildShareSnapshot = { viewModel.buildSnapshotShareJson(it) },
                    onImportSnapshotJson = { viewModel.importFriendSnapshotJson(it) },
                    onRemoveImportedSnapshot = { viewModel.removeImportedSnapshot(it) },
                    isCloudSyncing = isCloudSyncing,
                    cloudError = cloudError,
                    onSyncToCloud = { viewModel.syncProfilesToCloud("community") },
                    isSignedIn = isSignedIn,
                    onSignInWithGoogle = handleSignInWithGoogle
                )
            } else {
                ProfileSelectScreen(
                    profiles = profiles,
                    summaries = summaries,
                    selectedYear = prefs.selectedYear,
                    themeMode = prefs.themeMode,
                    onToggleTheme = {
                        val next = if (prefs.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                        viewModel.setThemeMode(next)
                    },
                    onSelectProfile = { viewModel.selectProfile(it) },
                    onCreateProfile = { name, tagline, accentKey, includeStarter ->
                        viewModel.createProfile(name, tagline, accentKey, includeStarter, autoOpen = true)
                    },
                    onOpenCompare = {
                        viewModel.refreshSummaries()
                        showCompareFromPicker = true
                    },
                    signedInName = signedInName,
                    signedInEmail = signedInEmail,
                    isSignedIn = isSignedIn,
                    onSignInWithGoogle = handleSignInWithGoogle,
                    onSignOut = handleSignOut
                )
            }
        } else {
            var currentTab by remember { mutableStateOf(PrimaryTab.HOME) }
            var growthTab by remember { mutableStateOf(GrowthSubTab.OVERVIEW) }
            var overlay by remember { mutableStateOf<AppOverlay>(AppOverlay.None) }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ElevateThemeTokens.colors.canvas)
                    .statusBarsPadding()
            ) {
                val isWideScreen = maxWidth >= 840.dp

                val mainContent: @Composable () -> Unit = {
                    AnimatedContent(
                        targetState = overlay to currentTab,
                        transitionSpec = {
                            if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            else (fadeIn(tween(180)) + slideInHorizontally { it / 16 }) togetherWith
                                (fadeOut(tween(140)) + slideOutHorizontally { -it / 16 })
                        },
                        label = "screen_nav",
                        modifier = Modifier.fillMaxSize()
                    ) { (ov, tab) ->
                        when (ov) {
                            is AppOverlay.DailyDetail -> {
                                DailyDetailScreen(
                                    workspace = workspace,
                                    date = ov.date,
                                    onDateChange = {
                                        viewModel.setSelectedDate(it)
                                        overlay = AppOverlay.DailyDetail(it)
                                    },
                                    onBack = { overlay = AppOverlay.None },
                                    onSaveEntry = { hId, d, st, v, tOv, uOv, n, rep ->
                                        viewModel.saveDailyEntry(hId, d, st, v, tOv, uOv, n, rep)
                                    },
                                    onRemoveOccurrence = { hId, d -> viewModel.removeDailyOccurrence(hId, d) },
                                    onSaveTask = { viewModel.saveTask(it) },
                                    onDeleteTask = { viewModel.deleteTask(it) },
                                    onSaveDailyNote = { viewModel.saveDailyNote(it) },
                                    onOpenJournalForDate = { d ->
                                        viewModel.setSelectedDate(d)
                                        overlay = AppOverlay.None
                                        growthTab = GrowthSubTab.JOURNAL
                                        currentTab = PrimaryTab.GROWTH
                                    },
                                    onOpenMoodForDate = { d ->
                                        viewModel.setSelectedDate(d)
                                        overlay = AppOverlay.None
                                        growthTab = GrowthSubTab.MOOD
                                        currentTab = PrimaryTab.GROWTH
                                    }
                                )
                            }
                            AppOverlay.HabitsManager -> {
                                HabitsManagerScreen(
                                    workspace = workspace,
                                    selectedYear = prefs.selectedYear,
                                    selectedDate = selectedDate,
                                    onBack = { overlay = AppOverlay.None },
                                    onCreateHabit = { viewModel.createHabit(it) },
                                    onEditHabitWithScope = { h, scope, from, to ->
                                        viewModel.editHabitWithScope(h, scope, from, to)
                                    },
                                    onSetLifecycle = { h, st, eff -> viewModel.setHabitLifecycle(h, st, eff) },
                                    onToggleFavorite = { viewModel.toggleHabitFavorite(it) },
                                    onDeleteHabit = { viewModel.deleteHabit(it) }
                                )
                            }
                            AppOverlay.GlobalSearch -> {
                                GlobalSearchScreen(
                                    workspace = workspace,
                                    onBack = { overlay = AppOverlay.None },
                                    onOpenHabits = { overlay = AppOverlay.HabitsManager },
                                    onOpenDate = { d ->
                                        viewModel.setSelectedDate(d)
                                        overlay = AppOverlay.DailyDetail(d)
                                    },
                                    onOpenSkills = {
                                        overlay = AppOverlay.None
                                        growthTab = GrowthSubTab.SKILLS
                                        currentTab = PrimaryTab.GROWTH
                                    },
                                    onOpenJournalDate = { d ->
                                        viewModel.setSelectedDate(d)
                                        overlay = AppOverlay.None
                                        growthTab = GrowthSubTab.JOURNAL
                                        currentTab = PrimaryTab.GROWTH
                                    }
                                )
                            }
                            AppOverlay.ProfileComparison -> {
                                ProfileComparisonScreen(
                                    summaries = summaries,
                                    importedSnapshots = combinedExternalSnapshots,
                                    activeProfileId = activeProfile.id,
                                    selectedYear = prefs.selectedYear,
                                    onBack = { overlay = AppOverlay.None },
                                    onOpenProfile = { id ->
                                        overlay = AppOverlay.None
                                        viewModel.selectProfile(id)
                                    },
                                    onBuildShareSnapshot = { viewModel.buildSnapshotShareJson(it) },
                                    onImportSnapshotJson = { viewModel.importFriendSnapshotJson(it) },
                                    onRemoveImportedSnapshot = { viewModel.removeImportedSnapshot(it) },
                                    isCloudSyncing = isCloudSyncing,
                                    cloudError = cloudError,
                                    onSyncToCloud = { viewModel.syncProfilesToCloud("community") },
                                    isSignedIn = isSignedIn,
                                    onSignInWithGoogle = handleSignInWithGoogle
                                )
                            }
                            AppOverlay.None -> {
                                when (tab) {
                                    PrimaryTab.HOME -> HomeScreen(
                                        workspace = workspace,
                                        prefs = prefs,
                                        activeDate = selectedDate,
                                        onSwitchProfile = { viewModel.switchToProfilePicker() },
                                        onOpenSettings = { currentTab = PrimaryTab.SETTINGS },
                                        onOpenSearch = { overlay = AppOverlay.GlobalSearch },
                                        onOpenHabitsManager = { overlay = AppOverlay.HabitsManager },
                                        onOpenDailyDetail = { d ->
                                            viewModel.setSelectedDate(d)
                                            overlay = AppOverlay.DailyDetail(d)
                                        },
                                        onOpenAnalytics = { currentTab = PrimaryTab.ANALYTICS },
                                        onOpenGrowth = { currentTab = PrimaryTab.GROWTH },
                                        onQuickToggleHabit = { habit, st, target, unit ->
                                            viewModel.quickToggleHabitComplete(habit, selectedDate, st, target, unit)
                                        },
                                        onSaveTask = { viewModel.saveTask(it) },
                                        onToggleQuoteFavorite = { qid, d, fav -> viewModel.toggleQuoteFavorite(qid, d, fav) },
                                        onOpenCompare = {
                                            viewModel.refreshSummaries()
                                            overlay = AppOverlay.ProfileComparison
                                        }
                                    )
                                    PrimaryTab.CALENDAR -> CalendarScreen(
                                        workspace = workspace,
                                        selectedYear = prefs.selectedYear,
                                        selectedDate = selectedDate,
                                        onSelectYear = { viewModel.setSelectedYear(it) },
                                        onCreateYear = { yr, ids -> viewModel.createNewYear(yr, ids) },
                                        onSelectDate = { viewModel.setSelectedDate(it) },
                                        onOpenDailyDetail = { d ->
                                            viewModel.setSelectedDate(d)
                                            overlay = AppOverlay.DailyDetail(d)
                                        },
                                        onQuickToggleCell = { habit, iso ->
                                            val existing = workspace.entries.firstOrNull { it.habitId == habit.id && it.date == iso }
                                            val curStatus = existing?.let { e ->
                                                DailyHabitStatus.entries.firstOrNull { it.name == e.status }
                                            } ?: DailyHabitStatus.NO_RECORD
                                            viewModel.quickToggleHabitComplete(habit, iso, curStatus, habit.targetValue, habit.unit)
                                        }
                                    )
                                    PrimaryTab.ANALYTICS -> AnalyticsScreen(
                                        workspace = workspace,
                                        selectedYear = prefs.selectedYear,
                                        selectedDate = selectedDate,
                                        preserveStreakOnSkipExempt = prefs.preserveStreakOnSkipExempt
                                    )
                                    PrimaryTab.GROWTH -> GrowthScreen(
                                        workspace = workspace,
                                        selectedYear = prefs.selectedYear,
                                        selectedDate = selectedDate,
                                        activeTab = growthTab,
                                        preserveStreakOnSkipExempt = prefs.preserveStreakOnSkipExempt,
                                        onSelectTab = { growthTab = it },
                                        onSaveSkill = { viewModel.saveSkill(it) },
                                        onDeleteSkill = { viewModel.deleteSkill(it) },
                                        onSaveMilestone = { viewModel.saveSkillMilestone(it) },
                                        onSaveSession = { viewModel.savePracticeSession(it) },
                                        onDeleteSession = { viewModel.deletePracticeSession(it) },
                                        onSaveMood = { d, m, n -> viewModel.saveMood(d, m, n) },
                                        onSaveJournal = { j, silent -> viewModel.saveJournal(j, silent) },
                                        onDeleteJournal = { viewModel.deleteJournal(it) }
                                    )
                                    PrimaryTab.SETTINGS -> SettingsScreen(
                                        workspace = workspace,
                                        prefs = prefs,
                                        onSwitchProfile = { viewModel.switchToProfilePicker() },
                                        onUpdateProfile = { n, t -> viewModel.updateProfileInfo(n, t) },
                                        onThemeChange = { viewModel.setThemeMode(it) },
                                        onQuotesToggle = { viewModel.setQuotesEnabled(it) },
                                        onNotificationsToggle = { viewModel.setNotificationsEnabled(it) },
                                        onQuietHoursChange = { s, e -> viewModel.setQuietHours(s, e) },
                                        onStreakRuleToggle = { viewModel.setPreserveStreakOnSkipExempt(it) },
                                        onSaveReminder = { viewModel.saveReminder(it) },
                                        onDashboardChange = { viewModel.updateDashboardVisibility(it) },
                                        onOpenHabitsManager = { overlay = AppOverlay.HabitsManager },
                                        onExportCsv = { viewModel.getCsvExport() },
                                        onExportJson = { viewModel.getJsonExport() },
                                        onExportReport = { viewModel.getReportExport() },
                                        onRestoreJson = { viewModel.restoreJson(it) },
                                        onResetProfileData = { viewModel.deleteAllProfileData() },
                                        onToast = { viewModel.showToast(it) },
                                        onOpenCompare = {
                                            viewModel.refreshSummaries()
                                            overlay = AppOverlay.ProfileComparison
                                        },
                                        onCreateProfile = { name, tagline, accentKey, includeStarter ->
                                            viewModel.createProfile(name, tagline, accentKey, includeStarter, autoOpen = true)
                                        },
                                        onDeleteProfile = { viewModel.deleteProfile(it) },
                                        signedInName = signedInName,
                                        signedInEmail = signedInEmail,
                                        isSignedIn = isSignedIn,
                                        isCloudSyncing = isCloudSyncing,
                                        onSyncToCloud = { viewModel.syncProfilesToCloud("community") },
                                        onSignInWithGoogle = handleSignInWithGoogle,
                                        onSignOut = handleSignOut
                                    )
                                }
                            }
                        }
                    }
                }

                if (isWideScreen) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            PrimaryTab.entries.forEach { tab ->
                                val selected = overlay == AppOverlay.None && currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { overlay = AppOverlay.None; currentTab = tab },
                                    icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Scaffold(
                                containerColor = ElevateThemeTokens.colors.canvas,
                                snackbarHost = { SnackbarHost(snackbarHostState) }
                            ) { inner ->
                                Box(modifier = Modifier.padding(inner)) { mainContent() }
                            }
                        }
                    }
                } else {
                    Scaffold(
                        containerColor = ElevateThemeTokens.colors.canvas,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (overlay == AppOverlay.None) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    PrimaryTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                                unselectedIconColor = ElevateThemeTokens.colors.textMuted,
                                                unselectedTextColor = ElevateThemeTokens.colors.textMuted
                                            ),
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())) {
                            mainContent()
                        }
                    }
                }
            }
        }
    }
}
