package com.waveline.localnotifications.ui.detail

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.waveline.localnotifications.R
import com.waveline.localnotifications.domain.model.NotificationItem
import com.waveline.localnotifications.databinding.ActivityDetailBinding
import com.waveline.localnotifications.ui.common.applySystemBarsPadding
import com.waveline.localnotifications.ui.common.enableEdgeToEdgeWithLightStatusIcons
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Activity B. Shows the selected notification title and its scheduled status.
 * Scheduling asks for a Yes/No confirmation first; the action-bar "Cancel" is
 * shown only while the notification is scheduled and also confirms before
 * cancelling.
 */
@AndroidEntryPoint
class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding
    private val viewModel: DetailViewModel by viewModels()

    private var isScheduled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdgeWithLightStatusIcons()
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.appBar.applySystemBarsPadding(top = true)
        binding.scrollView.applySystemBarsPadding(bottom = true)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.scheduleButton.setOnClickListener { confirmSchedule() }

        observeState()
        observeEffects()
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect(::render)
            }
        }
    }

    private fun render(state: DetailState) {
        binding.titleText.text = state.notification?.title.orEmpty()
        val seconds = state.notification?.timeInSeconds ?: 0
        binding.statusText.text = if (state.isScheduled) {
            getString(R.string.status_scheduled, seconds)
        } else {
            getString(R.string.status_not_scheduled)
        }
        if (isScheduled != state.isScheduled) {
            isScheduled = state.isScheduled
            invalidateOptionsMenu()
        }
    }

    private fun observeEffects() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        is DetailEffect.ShowScheduled ->
                            showSnackbar(getString(R.string.notification_scheduled, effect.timeInSeconds))

                        DetailEffect.ShowCancelled ->
                            showSnackbar(getString(R.string.notification_cancelled))
                    }
                }
            }
        }
    }

    private fun confirmSchedule() {
        val item: NotificationItem = viewModel.state.value.notification ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.schedule_dialog_title)
            .setMessage(getString(R.string.schedule_dialog_message, item.title, item.timeInSeconds))
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.dialog_yes) { _, _ -> viewModel.onIntent(DetailIntent.Schedule) }
            .show()
    }

    private fun confirmCancel() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.cancel_dialog_title)
            .setMessage(R.string.cancel_dialog_message)
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.dialog_yes) { _, _ -> viewModel.onIntent(DetailIntent.Cancel) }
            .show()
    }

    private fun showSnackbar(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_detail, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        // Cancel is only offered while this notification is actually scheduled.
        menu.findItem(R.id.action_cancel)?.isVisible = isScheduled
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_cancel -> {
                confirmCancel()
                true
            }

            android.R.id.home -> {
                finish()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_TIME = "extra_time_seconds"

        fun newIntent(context: Context, item: NotificationItem): Intent =
            Intent(context, DetailActivity::class.java).apply {
                putExtra(EXTRA_ID, item.id)
                putExtra(EXTRA_TITLE, item.title)
                putExtra(EXTRA_TIME, item.timeInSeconds)
            }
    }
}
