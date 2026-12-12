package com.example.taskplanner.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.notificationSettings by preferencesDataStore("notification_settings")
private val enabledKey = booleanPreferencesKey("task_notifications_enabled")

class NotificationPreferences(context: Context) {
    private val store = context.applicationContext.notificationSettings

    val enabled = store.data.map { preferences -> preferences[enabledKey] ?: false }.distinctUntilChanged()

    suspend fun setEnabled(enabled: Boolean) {
        store.edit { it[enabledKey] = enabled }
    }
}
