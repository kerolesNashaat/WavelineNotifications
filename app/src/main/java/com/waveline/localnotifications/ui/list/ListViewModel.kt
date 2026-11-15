package com.waveline.localnotifications.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveline.localnotifications.domain.repository.NotificationRepository
import com.waveline.localnotifications.domain.scheduler.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * MVI ViewModel for Activity A: exposes an immutable [ListState], consumes
 * [ListIntent]s and emits one-off [ListEffect]s.
 *
 * The initial load runs once here (in [init]); reloading when the app returns
 * from the background is driven by the Activity via a [ListIntent.Load].
 */
@HiltViewModel
class ListViewModel @Inject constructor(
    private val repository: NotificationRepository,
    private val scheduler: NotificationScheduler,
) : ViewModel() {

    private val _state = MutableStateFlow(ListState())
    val state: StateFlow<ListState> = _state.asStateFlow()

    private val _effects = Channel<ListEffect>(Channel.BUFFERED)
    val effects: Flow<ListEffect> = _effects.receiveAsFlow()

    init {
        observeSchedules()
        load()
    }

    fun onIntent(intent: ListIntent) {
        when (intent) {
            ListIntent.Load, ListIntent.Refresh -> load()
            ListIntent.CancelAll -> cancelAll()
            is ListIntent.OpenDetail -> emitEffect(ListEffect.NavigateToDetail(intent.item))
        }
    }

    /** Keeps the per-item scheduled badges in sync, including when an alarm fires. */
    private fun observeSchedules() {
        viewModelScope.launch {
            scheduler.scheduledIds().collect { ids ->
                _state.update { it.copy(scheduledIds = ids) }
            }
        }
    }

    private fun load() {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, isError = false) }
        viewModelScope.launch {
            runCatching { repository.getNotifications() }
                .onSuccess { items ->
                    _state.update { it.copy(isLoading = false, notifications = items, isError = false) }
                }
                .onFailure {
                    _state.update { it.copy(isLoading = false, isError = true) }
                }
        }
    }

    private fun cancelAll() {
        if (_state.value.scheduledIds.isEmpty()) {
            emitEffect(ListEffect.NothingToCancel)
            return
        }
        viewModelScope.launch {
            scheduler.cancelAll()
            emitEffect(ListEffect.AllNotificationsCancelled)
        }
    }

    private fun emitEffect(effect: ListEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
