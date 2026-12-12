package com.ute.co_study.ui.moderator

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ute.co_study.R
import com.ute.co_study.databinding.ItemNotificationRowBinding
import com.ute.co_study.databinding.ItemSessionLookupRowBinding
import com.ute.co_study.utils.visibleIf

data class NotificationRowItem(
    val id: Long,
    val title: String,
    val message: String,
    val timeText: String,
    val targetType: String,
    val targetId: Long,
    val isRead: Boolean
)

class ModerationNotificationAdapter(
    private val onNotificationClick: (NotificationRowItem) -> Unit
) : ListAdapter<NotificationRowItem, ModerationNotificationAdapter.NotificationViewHolder>(NotificationDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val binding = ItemNotificationRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return NotificationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class NotificationViewHolder(
        private val binding: ItemNotificationRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: NotificationRowItem) {
            val ctx = binding.root.context
            with(binding) {
                tvNotifTitle.text = item.title
                tvNotifMessage.text = item.message
                tvNotifTime.text = item.timeText

                val unread = !item.isRead
                viewUnreadDot.visibleIf(unread)
                viewUnreadDot.background?.mutate()?.setTint(
                    ContextCompat.getColor(ctx, R.color.role_moderator)
                )
                tvNotifBadge.visibleIf(unread)
                tvNotifBadge.background?.mutate()?.setTint(
                    ContextCompat.getColor(ctx, R.color.role_moderator_light)
                )
                cardNotification.setCardBackgroundColor(
                    ContextCompat.getColor(
                        ctx,
                        if (unread) R.color.role_moderator_light else R.color.card_surface
                    )
                )
                cardNotification.strokeColor = ContextCompat.getColor(
                    ctx,
                    if (unread) R.color.role_moderator_border else R.color.border_stroke
                )

                root.setOnClickListener { onNotificationClick(item) }
            }
        }
    }

    class NotificationDiffCallback : DiffUtil.ItemCallback<NotificationRowItem>() {
        override fun areItemsTheSame(oldItem: NotificationRowItem, newItem: NotificationRowItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: NotificationRowItem, newItem: NotificationRowItem): Boolean =
            oldItem == newItem
    }
}

data class SessionLookupRowItem(
    val id: Long,
    val subject: String,
    val statusLabel: String,
    val statusBgRes: Int,
    val statusTextRes: Int,
    val metaText: String,
    val streakNoteText: String,
    val streakNoteColorRes: Int
)

class SessionLookupAdapter :
    ListAdapter<SessionLookupRowItem, SessionLookupAdapter.SessionLookupViewHolder>(SessionLookupDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionLookupViewHolder {
        val binding = ItemSessionLookupRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SessionLookupViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SessionLookupViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SessionLookupViewHolder(
        private val binding: ItemSessionLookupRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SessionLookupRowItem) {
            val ctx = binding.root.context
            with(binding) {
                tvLookupSessionSubject.text = item.subject
                tvLookupSessionStatus.text = item.statusLabel
                tvLookupSessionStatus.background?.mutate()?.setTint(ContextCompat.getColor(ctx, item.statusBgRes))
                tvLookupSessionStatus.setTextColor(ContextCompat.getColor(ctx, item.statusTextRes))
                tvLookupSessionMeta.text = item.metaText
                tvLookupStreakNote.text = item.streakNoteText
                tvLookupStreakNote.setTextColor(ContextCompat.getColor(ctx, item.streakNoteColorRes))
            }
        }
    }

    class SessionLookupDiffCallback : DiffUtil.ItemCallback<SessionLookupRowItem>() {
        override fun areItemsTheSame(oldItem: SessionLookupRowItem, newItem: SessionLookupRowItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: SessionLookupRowItem, newItem: SessionLookupRowItem): Boolean =
            oldItem == newItem
    }
}
