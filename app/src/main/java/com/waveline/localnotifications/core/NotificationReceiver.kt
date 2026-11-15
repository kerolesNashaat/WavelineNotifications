package com.waveline.localnotifications.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.waveline.localnotifications.data.local.ScheduledStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Fired by [AlarmManager][android.app.AlarmManager] when a scheduled alarm elapses.
 * Shows the notification and clears the item from the scheduled store.
 *
 * Clearing the store is a suspend (DataStore) write, so the work is finished
 * asynchronously via [goAsync].
 */
@AndroidEntryPoint
class NotificationReceiver : BroadcastReceiver() {

    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var store: ScheduledStore

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(NotificationConstants.EXTRA_ID, INVALID_ID)
        if (id == INVALID_ID) return
        val title = intent.getStringExtra(NotificationConstants.EXTRA_TITLE).orEmpty()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                store.remove(id)
            } finally {
                notificationHelper.showNotification(id, title)
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val INVALID_ID = -1
    }
}
