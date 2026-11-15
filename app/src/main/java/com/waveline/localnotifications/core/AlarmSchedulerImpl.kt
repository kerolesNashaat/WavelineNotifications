package com.waveline.localnotifications.core

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.waveline.localnotifications.data.local.ScheduledStore
import com.waveline.localnotifications.domain.model.NotificationItem
import com.waveline.localnotifications.domain.scheduler.NotificationScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmSchedulerImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val store: ScheduledStore,
) : NotificationScheduler {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override suspend fun schedule(item: NotificationItem) {
        val triggerAtMillis = System.currentTimeMillis() + item.timeInSeconds * 1_000L
        val pendingIntent = buildPendingIntent(item.id, item.title, create = true)!!

        if (canScheduleExact()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent,
            )
        } else {
            // Fall back to an inexact (but battery-friendly) alarm when exact alarms
            // aren't permitted, so the notification still fires.
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent,
            )
        }
        store.add(item.id)
    }

    override suspend fun cancel(id: Int) {
        cancelAlarm(id)
        store.remove(id)
    }

    override suspend fun cancelAll() {
        store.scheduledIds.first().forEach { cancelAlarm(it) }
        store.clear()
    }

    override fun scheduledIds(): Flow<Set<Int>> =
        store.scheduledIds.distinctUntilChanged()

    private fun cancelAlarm(id: Int) {
        buildPendingIntent(id, title = null, create = false)?.let { pendingIntent ->
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        NotificationManagerCompat.from(context).cancel(id)
    }

    private fun canScheduleExact(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    /**
     * Builds the [PendingIntent] for an alarm. When [create] is false the
     * FLAG_NO_CREATE flag returns null if no matching alarm exists.
     */
    private fun buildPendingIntent(id: Int, title: String?, create: Boolean): PendingIntent? {
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra(NotificationConstants.EXTRA_ID, id)
            title?.let { putExtra(NotificationConstants.EXTRA_TITLE, it) }
        }
        val flags = if (create) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        }
        return PendingIntent.getBroadcast(context, id, intent, flags)
    }
}
