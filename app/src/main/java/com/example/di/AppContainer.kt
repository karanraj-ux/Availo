package com.example.di

import android.content.Context
import com.example.data.AppDatabase
import com.example.data.repository.SettingsRepository
import com.example.data.repository.SmsRepository

interface AppContainer {
    val database: AppDatabase
    val smsRepository: SmsRepository
    val settingsRepository: SettingsRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val database: AppDatabase by lazy {
        AppDatabase.getDatabase(context)
    }

    override val smsRepository: SmsRepository by lazy {
        SmsRepository { database }
    }

    override val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(context)
    }
}
