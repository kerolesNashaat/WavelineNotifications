package com.waveline.localnotifications.ui.list

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.waveline.localnotifications.R
import com.waveline.localnotifications.databinding.ActivityMainBinding
import com.waveline.localnotifications.ui.common.applySystemBarsPadding
import com.waveline.localnotifications.ui.common.enableEdgeToEdgeWithLightStatusIcons
import com.waveline.localnotifications.ui.detail.DetailActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Activity A. Loads notifications (with a progress bar), lists them in a
 * RecyclerView, lets the user open a notification (Activity B), and cancels all
 * scheduled notifications from the action bar. Reloads when the list is shown again
 * after the app returned from the background.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: ListViewModel by viewModels()

    private val adapter = NotificationAdapter { item ->
        viewModel.onIntent(ListIntent.OpenDetail(item))
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op */ }

    // Set when the whole app goes to the background (process ON_STOP), whichever
    // screen was on top. The reload itself runs in this Activity's onStart, so it
    // happens when the list is actually shown again: straight away if the app was
    // backgrounded from the list, or on navigating back if it was backgrounded from
    // Activity B. First launch, rotation and plain in-app navigation never set it;
    // the ViewModel does the initial load.
    private var wasBackgrounded = false
    private val appBackgroundObserver = object : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) {
            wasBackgrounded = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdgeWithLightStatusIcons()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        binding.appBar.applySystemBarsPadding(top = true)
        binding.recyclerView.applySystemBarsPadding(bottom = true)

        setupRecyclerView()
        binding.swipeRefresh.setOnRefreshListener { viewModel.onIntent(ListIntent.Refresh) }
        binding.retryButton.setOnClickListener { viewModel.onIntent(ListIntent.Load) }

        observeState()
        observeEffects()
        requestNotificationPermissionIfNeeded()

        ProcessLifecycleOwner.get().lifecycle.addObserver(appBackgroundObserver)
    }

    override fun onStart() {
        super.onStart()
        if (wasBackgrounded) {
            wasBackgrounded = false
            viewModel.onIntent(ListIntent.Load)
        }
    }

    override fun onDestroy() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(appBackgroundObserver)
        super.onDestroy()
    }

    private fun setupRecyclerView() {
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect(::render)
            }
        }
    }

    private fun observeEffects() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        is ListEffect.NavigateToDetail ->
                            startActivity(DetailActivity.newIntent(this@MainActivity, effect.item))

                        ListEffect.AllNotificationsCancelled ->
                            showSnackbar(R.string.all_notifications_cancelled)

                        ListEffect.NothingToCancel ->
                            showSnackbar(R.string.nothing_to_cancel)
                    }
                }
            }
        }
    }

    private fun render(state: ListState) {
        binding.progressBar.isVisible = state.isLoading && state.notifications.isEmpty()
        binding.swipeRefresh.isRefreshing = state.isLoading && state.notifications.isNotEmpty()
        binding.emptyText.isVisible = state.isEmpty
        binding.errorView.isVisible = state.isError
        adapter.submitList(state.uiItems)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_list, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_cancel_all -> {
                confirmCancelAll()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun confirmCancelAll() {
        // Guard: only offer to cancel when something is actually scheduled.
        if (viewModel.state.value.scheduledIds.isEmpty()) {
            showSnackbar(R.string.nothing_to_cancel)
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.cancel_all_dialog_title)
            .setMessage(R.string.cancel_all_dialog_message)
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.dialog_yes) { _, _ ->
                viewModel.onIntent(ListIntent.CancelAll)
            }
            .show()
    }

    private fun showSnackbar(messageRes: Int) {
        Snackbar.make(binding.root, messageRes, Snackbar.LENGTH_SHORT).show()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
