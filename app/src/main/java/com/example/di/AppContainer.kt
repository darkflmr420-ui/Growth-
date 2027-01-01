package com.example.di

import android.content.Context
import com.example.data.ElevateRepository
import com.example.data.cloud.CloudProgressRepository
import com.example.data.local.ElevateDatabase
import com.example.data.local.PreferencesRepository
import com.example.reminders.ReminderScheduler

class AppContainer(context: Context) {
    private val database: ElevateDatabase = ElevateDatabase.getInstance(context)
    val repository: ElevateRepository = ElevateRepository(database.elevateDao())
    val cloudRepository: CloudProgressRepository = CloudProgressRepository(context)
    val preferences: PreferencesRepository = PreferencesRepository(context)
    val reminderScheduler: ReminderScheduler = ReminderScheduler(context)
}
