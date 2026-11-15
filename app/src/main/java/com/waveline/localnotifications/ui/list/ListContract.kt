package com.waveline.localnotifications.ui.list

import com.waveline.localnotifications.domain.model.NotificationItem

/** A notification plus its current scheduled state, as shown in the list. */
data class NotificationUi(
    val item: NotificationItem,
    val isScheduled: Boolean,
)

/** Immutable state for the list screen (Activity A). */
data class ListState(
    val isLoading: Boolean = false,
    val notifications: List<NotificationItem> = emptyList(),
    val scheduledIds: Set<Int> = emptySet(),
    val isError: Boolean = false,
) {
    val isEmpty: Boolean get() = !isLoading && !isError && notifications.isEmpty()

    /** Notifications paired with their scheduled state, for the adapter. */
    val uiItems: List<NotificationUi>
        get() = notifications.map { NotificationUi(it, it.id in scheduledIds) }
}

/** User intents for the list screen. */
sealed interface ListIntent {
    data object Load : ListIntent
    data object Refresh : ListIntent
    data object CancelAll : ListIntent
    data class OpenDetail(val item: NotificationItem) : ListIntent
}

/** One-off effects for the list screen. */
sealed interface ListEffect {
    data class NavigateToDetail(val item: NotificationItem) : ListEffect
    data object AllNotificationsCancelled : ListEffect
    data object NothingToCancel : ListEffect
}
