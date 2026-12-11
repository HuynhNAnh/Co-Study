package com.ute.co_study.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ute.co_study.R
import com.ute.co_study.databinding.ItemAccountRowBinding
import com.ute.co_study.databinding.ItemCardRowBinding
import com.ute.co_study.databinding.ItemChatMessageBinding
import com.ute.co_study.databinding.ItemSessionRowBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Role
import com.ute.co_study.utils.toRoleLabel
import com.ute.co_study.utils.visibleIf

data class CardItem(
    val id: Long,
    val title: String,
    val subtitle: String,
    val badge: String,
    val avatarColorRes: Int = R.color.primary_green,
    val badgeColorRes: Int = R.color.primary_green,
    val showDelete: Boolean = false
)

class CardListAdapter(
    private val onItemClick: (CardItem) -> Unit,
    private val onDeleteClick: ((CardItem) -> Unit)? = null
) : ListAdapter<CardItem, CardListAdapter.CardViewHolder>(CardDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CardViewHolder {
        val binding = ItemCardRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return CardViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CardViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CardViewHolder(
        private val binding: ItemCardRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CardItem) {
            val context = binding.root.context
            with(binding) {
                tvTitle.text = item.title
                tvSubtitle.text = item.subtitle
                tvBadge.text = item.badge
                tvBadge.visibleIf(item.badge.isNotEmpty())
                tvBadge.setTextColor(ContextCompat.getColor(context, item.badgeColorRes))

                tvAvatar.text = item.title.take(1).uppercase()
                tvAvatar.background.mutate().setTint(ContextCompat.getColor(context, item.avatarColorRes))

                btnDelete.visibleIf(item.showDelete && onDeleteClick != null)
                root.setOnClickListener { onItemClick(item) }
                btnDelete.setOnClickListener { onDeleteClick?.invoke(item) }
            }
        }
    }

    class CardDiffCallback : DiffUtil.ItemCallback<CardItem>() {
        override fun areItemsTheSame(oldItem: CardItem, newItem: CardItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: CardItem, newItem: CardItem): Boolean =
            oldItem == newItem
    }
}

data class AccountRow(
    val account: Account,
    val isSelf: Boolean
)

class AdminAccountAdapter(
    private val onToggleBlock: (Account) -> Unit
) : ListAdapter<AccountRow, AdminAccountAdapter.AccountViewHolder>(AccountDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountViewHolder {
        val binding = ItemAccountRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return AccountViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AccountViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AccountViewHolder(
        private val binding: ItemAccountRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(row: AccountRow) {
            val account = row.account
            val context = binding.root.context
            val roleColorRes = when (account.role) {
                Role.ADMIN -> R.color.role_admin
                Role.MODERATOR -> R.color.role_moderator
                else -> R.color.primary_green
            }
            with(binding) {
                tvAvatar.text = account.fullName.take(1).uppercase()
                tvAvatar.background.mutate().setTint(ContextCompat.getColor(context, roleColorRes))
                tvAccountName.text = account.fullName
                tvAccountMeta.text = "${account.email} · ${account.role.toRoleLabel()}"
                tvAccountStatus.text = if (account.blocked) "Đang bị khóa" else "Đang hoạt động"
                tvAccountStatus.setTextColor(
                    ContextCompat.getColor(
                        context,
                        if (account.blocked) R.color.status_danger else R.color.status_success
                    )
                )

                // Tránh bắn sự kiện khi đang tái chế ViewHolder
                switchBlocked.setOnCheckedChangeListener(null)
                switchBlocked.isChecked = account.blocked
                switchBlocked.visibleIf(!row.isSelf)
                switchBlocked.setOnClickListener {
                    // Đảo lại trạng thái tạm thời chờ xác nhận Dialog trong Fragment
                    switchBlocked.isChecked = account.blocked
                    onToggleBlock(account)
                }
            }
        }
    }

    class AccountDiffCallback : DiffUtil.ItemCallback<AccountRow>() {
        override fun areItemsTheSame(oldItem: AccountRow, newItem: AccountRow): Boolean =
            oldItem.account.id == newItem.account.id

        override fun areContentsTheSame(oldItem: AccountRow, newItem: AccountRow): Boolean =
            oldItem == newItem
    }
}

data class SessionCardItem(
    val sessionId: Long,
    val subject: String,
    val meta: String,
    val statusLabel: String,
    val reviewsSummary: String,
    val canAccept: Boolean,
    val canCancel: Boolean,
    val canComplete: Boolean,
    val canReview: Boolean
)

class SessionListAdapter(
    private val onAccept: (Long) -> Unit,
    private val onCancel: (Long) -> Unit,
    private val onComplete: (Long) -> Unit,
    private val onReview: (Long) -> Unit
) : ListAdapter<SessionCardItem, SessionListAdapter.SessionViewHolder>(SessionDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val binding = ItemSessionRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SessionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SessionViewHolder(
        private val binding: ItemSessionRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SessionCardItem) {
            with(binding) {
                tvSessionSubject.text = item.subject
                tvSessionMeta.text = item.meta
                tvSessionStatus.text = item.statusLabel

                tvSessionReviews.text = item.reviewsSummary
                tvSessionReviews.visibleIf(item.reviewsSummary.isNotEmpty())

                btnAcceptSession.visibleIf(item.canAccept)
                btnCompleteSession.visibleIf(item.canComplete)
                btnReviewSession.visibleIf(item.canReview)
                btnCancelSession.visibleIf(item.canCancel)
                layoutSessionActions.visibleIf(
                    item.canAccept || item.canComplete || item.canReview || item.canCancel
                )

                btnAcceptSession.setOnClickListener { onAccept(item.sessionId) }
                btnCompleteSession.setOnClickListener { onComplete(item.sessionId) }
                btnReviewSession.setOnClickListener { onReview(item.sessionId) }
                btnCancelSession.setOnClickListener { onCancel(item.sessionId) }
            }
        }
    }

    class SessionDiffCallback : DiffUtil.ItemCallback<SessionCardItem>() {
        override fun areItemsTheSame(oldItem: SessionCardItem, newItem: SessionCardItem): Boolean =
            oldItem.sessionId == newItem.sessionId

        override fun areContentsTheSame(oldItem: SessionCardItem, newItem: SessionCardItem): Boolean =
            oldItem == newItem
    }
}

data class ChatMessageItem(
    val id: Long,
    val header: String,
    val content: String,
    val isMine: Boolean
)

class ChatMessageAdapter :
    ListAdapter<ChatMessageItem, ChatMessageAdapter.MessageViewHolder>(MessageDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val binding = ItemChatMessageBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return MessageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MessageViewHolder(
        private val binding: ItemChatMessageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ChatMessageItem) {
            val context = binding.root.context
            with(binding) {
                tvMessageHeader.text = item.header
                tvMessageContent.text = item.content
                cardMessage.setCardBackgroundColor(
                    ContextCompat.getColor(
                        context,
                        if (item.isMine) R.color.primary_light else R.color.card_surface
                    )
                )
            }
        }
    }

    class MessageDiffCallback : DiffUtil.ItemCallback<ChatMessageItem>() {
        override fun areItemsTheSame(oldItem: ChatMessageItem, newItem: ChatMessageItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ChatMessageItem, newItem: ChatMessageItem): Boolean =
            oldItem == newItem
    }
}
