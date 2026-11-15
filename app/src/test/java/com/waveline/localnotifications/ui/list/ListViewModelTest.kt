package com.waveline.localnotifications.ui.list

import com.waveline.localnotifications.domain.model.NotificationItem
import com.waveline.localnotifications.domain.repository.NotificationRepository
import com.waveline.localnotifications.domain.scheduler.NotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ListViewModelTest {

    private val repository: NotificationRepository = mock()
    private val scheduler: NotificationScheduler = mock()
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        whenever(scheduler.scheduledIds()).thenReturn(flowOf(emptySet()))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads notifications into state on init`() = runTest {
        val items = listOf(NotificationItem(1, "After 10s", 10))
        whenever(repository.getNotifications()).thenReturn(items)

        val viewModel = ListViewModel(repository, scheduler)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(items, state.notifications)
        assertFalse(state.isLoading)
        assertFalse(state.isError)
    }

    @Test
    fun `marks items scheduled from the scheduler`() = runTest {
        whenever(repository.getNotifications()).thenReturn(
            listOf(NotificationItem(1, "a", 10), NotificationItem(2, "b", 20)),
        )
        whenever(scheduler.scheduledIds()).thenReturn(flowOf(setOf(2)))

        val viewModel = ListViewModel(repository, scheduler)
        advanceUntilIdle()

        val ui = viewModel.state.value.uiItems
        assertFalse(ui.first { it.item.id == 1 }.isScheduled)
        assertTrue(ui.first { it.item.id == 2 }.isScheduled)
    }

    @Test
    fun `sets error state when loading fails`() = runTest {
        whenever(repository.getNotifications()).thenThrow(RuntimeException("boom"))

        val viewModel = ListViewModel(repository, scheduler)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.isError)
        assertFalse(state.isLoading)
    }

    @Test
    fun `cancel all delegates to scheduler when something is scheduled`() = runTest {
        whenever(repository.getNotifications()).thenReturn(emptyList())
        whenever(scheduler.scheduledIds()).thenReturn(flowOf(setOf(1)))
        val viewModel = ListViewModel(repository, scheduler)
        advanceUntilIdle()

        viewModel.onIntent(ListIntent.CancelAll)
        advanceUntilIdle()

        verify(scheduler).cancelAll()
    }

    @Test
    fun `cancel all does nothing when nothing is scheduled`() = runTest {
        whenever(repository.getNotifications()).thenReturn(emptyList())
        whenever(scheduler.scheduledIds()).thenReturn(flowOf(emptySet()))
        val viewModel = ListViewModel(repository, scheduler)
        advanceUntilIdle()

        viewModel.onIntent(ListIntent.CancelAll)
        advanceUntilIdle()

        verify(scheduler, never()).cancelAll()
    }
}
