package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.elevateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "elevate_preferences"
)

data class DashboardVisibility(
    val showYearProgress: Boolean = true,
    val showTasks: Boolean = true,
    val showFocusMetrics: Boolean = true,
    val showStreaks: Boolean = true,
    val showWeeklyOverview: Boolean = true,
    val showAchievements: Boolean = true,
    val showDailyQuote: Boolean = true
)

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val selectedProfileId: String? = null,
    val selectedYear: Int = 2027,
    val quotesEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val quietHoursStart: Int = 22,
    val quietHoursEnd: Int = 7,
    val preserveStreakOnSkipExempt: Boolean = true,
    val continueWithoutSignIn: Boolean = false,
    val dashboard: DashboardVisibility = DashboardVisibility()
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode_v2")
        val SELECTED_PROFILE_ID = stringPreferencesKey("selected_profile_id")
        val SELECTED_YEAR = intPreferencesKey("selected_year")
        val QUOTES_ENABLED = booleanPreferencesKey("quotes_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val QUIET_START = intPreferencesKey("quiet_start")
        val QUIET_END = intPreferencesKey("quiet_end")
        val STREAK_GRACE = booleanPreferencesKey("streak_grace")
        val CONTINUE_WITHOUT_SIGN_IN = booleanPreferencesKey("continue_without_sign_in")

        val SHOW_YEAR = booleanPreferencesKey("dash_year")
        val SHOW_TASKS = booleanPreferencesKey("dash_tasks")
        val SHOW_FOCUS = booleanPreferencesKey("dash_focus")
        val SHOW_STREAKS = booleanPreferencesKey("dash_streaks")
        val SHOW_WEEKLY = booleanPreferencesKey("dash_weekly")
        val SHOW_ACHIEVEMENTS = booleanPreferencesKey("dash_achievements")
        val SHOW_QUOTE = booleanPreferencesKey("dash_quote")
    }

    val preferencesFlow: Flow<AppPreferences> = context.elevateDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeStr } ?: ThemeMode.LIGHT
        AppPreferences(
            themeMode = themeMode,
            selectedProfileId = prefs[Keys.SELECTED_PROFILE_ID],
            selectedYear = prefs[Keys.SELECTED_YEAR] ?: 2027,
            quotesEnabled = prefs[Keys.QUOTES_ENABLED] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            quietHoursStart = prefs[Keys.QUIET_START] ?: 22,
            quietHoursEnd = prefs[Keys.QUIET_END] ?: 7,
            preserveStreakOnSkipExempt = prefs[Keys.STREAK_GRACE] ?: true,
            continueWithoutSignIn = prefs[Keys.CONTINUE_WITHOUT_SIGN_IN] ?: false,
            dashboard = DashboardVisibility(
                showYearProgress = prefs[Keys.SHOW_YEAR] ?: true,
                showTasks = prefs[Keys.SHOW_TASKS] ?: true,
                showFocusMetrics = prefs[Keys.SHOW_FOCUS] ?: true,
                showStreaks = prefs[Keys.SHOW_STREAKS] ?: true,
                showWeeklyOverview = prefs[Keys.SHOW_WEEKLY] ?: true,
                showAchievements = prefs[Keys.SHOW_ACHIEVEMENTS] ?: true,
                showDailyQuote = prefs[Keys.SHOW_QUOTE] ?: true
            )
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.elevateDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSelectedProfile(profileId: String?) {
        context.elevateDataStore.edit {
            if (profileId == null) it.remove(Keys.SELECTED_PROFILE_ID)
            else it[Keys.SELECTED_PROFILE_ID] = profileId
        }
    }

    suspend fun setSelectedYear(year: Int) {
        context.elevateDataStore.edit { it[Keys.SELECTED_YEAR] = year }
    }

    suspend fun setQuotesEnabled(enabled: Boolean) {
        context.elevateDataStore.edit { it[Keys.QUOTES_ENABLED] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.elevateDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setQuietHours(startHour: Int, endHour: Int) {
        context.elevateDataStore.edit {
            it[Keys.QUIET_START] = startHour.coerceIn(0, 23)
            it[Keys.QUIET_END] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun setPreserveStreakOnSkipExempt(preserve: Boolean) {
        context.elevateDataStore.edit { it[Keys.STREAK_GRACE] = preserve }
    }

    suspend fun setContinueWithoutSignIn(enabled: Boolean) {
        context.elevateDataStore.edit { it[Keys.CONTINUE_WITHOUT_SIGN_IN] = enabled }
    }

    suspend fun updateDashboardVisibility(transform: (DashboardVisibility) -> DashboardVisibility) {
        context.elevateDataStore.edit { prefs ->
            val current = DashboardVisibility(
                showYearProgress = prefs[Keys.SHOW_YEAR] ?: true,
                showTasks = prefs[Keys.SHOW_TASKS] ?: true,
                showFocusMetrics = prefs[Keys.SHOW_FOCUS] ?: true,
                showStreaks = prefs[Keys.SHOW_STREAKS] ?: true,
                showWeeklyOverview = prefs[Keys.SHOW_WEEKLY] ?: true,
                showAchievements = prefs[Keys.SHOW_ACHIEVEMENTS] ?: true,
                showDailyQuote = prefs[Keys.SHOW_QUOTE] ?: true
            )
            val updated = transform(current)
            prefs[Keys.SHOW_YEAR] = updated.showYearProgress
            prefs[Keys.SHOW_TASKS] = updated.showTasks
            prefs[Keys.SHOW_FOCUS] = updated.showFocusMetrics
            prefs[Keys.SHOW_STREAKS] = updated.showStreaks
            prefs[Keys.SHOW_WEEKLY] = updated.showWeeklyOverview
            prefs[Keys.SHOW_ACHIEVEMENTS] = updated.showAchievements
            prefs[Keys.SHOW_QUOTE] = updated.showDailyQuote
        }
    }
}
