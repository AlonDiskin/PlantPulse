package com.alon.plantpulse.plantcare.ui.controller

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.alon.plantpulse.plantcare.ui.databinding.ItemNotificationSoundBinding
import com.alon.plantpulse.plantcare.ui.model.NotificationUiState

class NotificationSoundsAdapter(
    private val onSoundSelected: (NotificationUiState) -> Unit
) : ListAdapter<NotificationUiState, NotificationSoundsAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNotificationSoundBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val sound = getItem(position)
        holder.bind(sound, onSoundSelected)
    }

    class ViewHolder(private val binding: ItemNotificationSoundBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(sound: NotificationUiState, onSoundSelected: (NotificationUiState) -> Unit) {
            binding.uiState = sound
            binding.root.setOnClickListener {
                onSoundSelected(sound)
            }
            binding.executePendingBindings()
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<NotificationUiState>() {
        override fun areItemsTheSame(oldItem: NotificationUiState, newItem: NotificationUiState): Boolean {
            return oldItem.uri == newItem.uri
        }

        override fun areContentsTheSame(oldItem: NotificationUiState, newItem: NotificationUiState): Boolean {
            return oldItem == newItem
        }
    }
}
