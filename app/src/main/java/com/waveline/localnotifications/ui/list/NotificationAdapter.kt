package com.waveline.localnotifications.ui.list

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.waveline.localnotifications.domain.model.NotificationItem
import com.waveline.localnotifications.databinding.ItemNotificationBinding

class NotificationAdapter(
    private val onClick: (NotificationItem) -> Unit,
) : ListAdapter<NotificationUi, NotificationAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNotificationBinding.inflate(
            LayoutInflater.from(parent.context), parent, false,
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemNotificationBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(ui: NotificationUi) {
            binding.titleText.text = ui.item.title
            binding.scheduledBadge.isVisible = ui.isScheduled
            binding.root.setOnClickListener { onClick(ui.item) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<NotificationUi>() {
            override fun areItemsTheSame(old: NotificationUi, new: NotificationUi) =
                old.item.id == new.item.id

            override fun areContentsTheSame(old: NotificationUi, new: NotificationUi) =
                old == new
        }
    }
}
