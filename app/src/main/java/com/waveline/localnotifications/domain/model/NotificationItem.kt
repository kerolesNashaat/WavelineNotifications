package com.waveline.localnotifications.domain.model

/**
 * Domain model for a single schedulable local notification.
 *
 * @property id unique id (also used as the alarm/notification request code).
 * @property title text shown in the list and in the fired notification.
 * @property timeInSeconds delay, in seconds, before the notification should fire.
 */
data class NotificationItem(
    val id: Int,
    val title: String,
    val timeInSeconds: Int,
)
