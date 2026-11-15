package com.waveline.localnotifications.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveline.localnotifications.domain.model.NotificationItem
import com.waveline.localnotifications.domain.scheduler.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * MVI ViewModel for Activity B: holds the selected notification and schedules
 * or cancels it via the [NotificationScheduler]. The scheduled state is derived
 * reactively from the scheduler's flow.
 */
@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val scheduler: NotificationScheduler,
) : ViewModel() {

    private val item: NotificationItem = NotificationItem(
        id = requireNotNull(savedStateHandle[DetailActivity.EXTRA_ID]) {
            "DetailActivity requires a notification id extra."
        },
        title = savedStateHandle.get<String>(DetailActivity.EXTRA_TITLE).orEmpty(),
        timeInSeconds = savedStateHandle[DetailActivity.EXTRA_TIME] ?: 0,
    )

    private val _state = MutableStateFlow(DetailState(notification = item, isScheduled = false))
    val state: StateFlow<DetailState> = _state.asStateFlow()

    private val _effects = Channel<DetailEffect>(Channel.BUFFERED)
    val effects: Flow<DetailEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            scheduler.scheduledIds()
                .map { item.id in it }
                .collect { isScheduled -> _state.update { it.copy(isScheduled = isScheduled) } }
        }
    }

    fun onIntent(intent: DetailIntent) {
        when (intent) {
            DetailIntent.Schedule -> schedule()
            DetailIntent.Cancel -> cancel()
        }
    }

    private fun schedule() {
        viewModelScope.launch {
            scheduler.schedule(item)
            emitEffect(DetailEffect.ShowScheduled(item.timeInSeconds))
        }
    }

    private fun cancel() {
        viewModelScope.launch {
            scheduler.cancel(item.id)
            emitEffect(DetailEffect.ShowCancelled)
        }
    }

    private fun emitEffect(effect: DetailEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
