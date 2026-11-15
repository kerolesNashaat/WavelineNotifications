package com.waveline.localnotifications.domain.repository

import com.waveline.localnotifications.domain.model.NotificationItem

/** Single source of truth for notification data. */
interface NotificationRepository {

    /** Loads the notifications, throwing on network/parse failure. */
    suspend fun getNotifications(): List<NotificationItem>
}
