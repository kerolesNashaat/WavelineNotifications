package com.waveline.localnotifications.ui.detail

import com.waveline.localnotifications.domain.model.NotificationItem

/** Immutable state for the detail screen (Activity B). */
data class DetailState(
    val notification: NotificationItem? = null,
    val isScheduled: Boolean = false,
)

/** User intents for the detail screen (fired after the user confirms). */
sealed interface DetailIntent {
    data object Schedule : DetailIntent
    data object Cancel : DetailIntent
}

/** One-off effects for the detail screen. */
sealed interface DetailEffect {
    data class ShowScheduled(val timeInSeconds: Int) : DetailEffect
    data object ShowCancelled : DetailEffect
}
