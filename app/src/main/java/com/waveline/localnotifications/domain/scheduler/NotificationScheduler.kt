package com.waveline.localnotifications.domain.scheduler

import com.waveline.localnotifications.domain.model.NotificationItem
import kotlinx.coroutines.flow.Flow

/** Schedules and cancels the local notifications. */
interface NotificationScheduler {

    /** Schedule [item] to fire after its delay. */
    suspend fun schedule(item: NotificationItem)

    /** Cancel a single pending notification by id. */
    suspend fun cancel(id: Int)

    /** Cancel every pending notification. */
    suspend fun cancelAll()

    /** Observable set of currently scheduled ids; emits on every change. */
    fun scheduledIds(): Flow<Set<Int>>
}
