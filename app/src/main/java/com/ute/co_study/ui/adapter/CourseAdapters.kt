package com.ute.co_study.ui.adapter

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ute.co_study.R
import com.ute.co_study.databinding.ItemAccountRowBinding
import com.ute.co_study.databinding.ItemCardRowBinding
import com.ute.co_study.databinding.ItemChatMessageBinding
import com.ute.co_study.databinding.ItemConversationRowBinding
import com.ute.co_study.databinding.ItemPartnerRowBinding
import com.ute.co_study.databinding.ItemSessionRowBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Role
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.toRoleLabel
import com.ute.co_study.utils.visibleIf

data class PartnerCardItem(
    val id: Long,
    val fullName: String,
    val avatarPath: String,
    val headline: String,
    val shareSkillsText: String,
    val learnSkillsText: String,
    val topPillText: String,
    val topPillBgRes: Int,
    val topPillTextRes: Int,
    val ratingMeta: String,
    val hasRating: Boolean
)

class PartnerListAdapter(
    private val onPartnerClick: (PartnerCardItem) -> Unit
) : ListAdapter<PartnerCardItem, PartnerListAdapter.PartnerViewHolder>(PartnerDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PartnerViewHolder {
        val binding = ItemPartnerRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return PartnerViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PartnerViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class PartnerViewHolder(
        private val binding: ItemPartnerRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PartnerCardItem) {
            val ctx = binding.root.context
            with(binding) {
                bindAvatar(imgPartnerAvatar, tvPartnerInitial, item.fullName, item.avatarPath)
                tvPartnerName.text = item.fullName
                tvPartnerHeadline.text = item.headline

                tvTopPill.text = item.topPillText
                tvTopPill.background?.mutate()?.setTint(ContextCompat.getColor(ctx, item.topPillBgRes))
                tvTopPill.setTextColor(ContextCompat.getColor(ctx, item.topPillTextRes))

                tvShareSkillsPill.text = item.shareSkillsText
                tvShareSkillsPill.background?.mutate()?.setTint(ContextCompat.getColor(ctx, R.color.chip_share_bg))

                tvLearnSkillsPill.text = item.learnSkillsText
                tvLearnSkillsPill.background?.mutate()?.setTint(ContextCompat.getColor(ctx, R.color.chip_learn_bg))

                tvRatingMeta.text = item.ratingMeta
                imgStarIcon.alpha = if (item.hasRating) 1f else 0.4f

                root.setOnClickListener { onPartnerClick(item) }
                btnViewProfile.setOnClickListener { onPartnerClick(item) }
            }
        }
    }

    class PartnerDiffCallback : DiffUtil.ItemCallback<PartnerCardItem>() {
        override fun areItemsTheSame(oldItem: PartnerCardItem, newItem: PartnerCardItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: PartnerCardItem, newItem: PartnerCardItem): Boolean =
            oldItem == newItem
    }
}

data class CardItem(
    val id: Long,
    val title: String,
    val subtitle: String,
    val badge: String,
    val avatarColorRes: Int = R.color.primary_green,
    val badgeColorRes: Int = R.color.primary_green,
    val badgeBgRes: Int = R.color.primary_light,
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
                tvBadge.background?.mutate()?.setTint(ContextCompat.getColor(context, item.badgeBgRes))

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
    private val onToggleBlock: (Account) -> Unit,
    private val onItemClick: (Account) -> Unit = {}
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
                Role.ADMIN -> R.color.primary_green
                Role.MODERATOR -> R.color.role_moderator
                else -> R.color.primary_green
            }
            with(binding) {
                root.setOnClickListener { onItemClick(account) }
                bindAvatar(imgAccountAvatar, tvAvatar, account.fullName, account.avatarPath, roleColorRes)
                tvAccountName.text = account.fullName
                tvAccountMeta.text = "${account.email} · ${account.role.toRoleLabel()}"
                tvAccountStatus.text = if (account.blocked) "Đang bị khóa" else "Đang hoạt động"
                tvAccountStatus.setTextColor(
                    ContextCompat.getColor(
                        context,
                        if (account.blocked) R.color.status_danger else R.color.status_success
                    )
                )
                tvAccountStatus.background?.mutate()?.setTint(
                    ContextCompat.getColor(
                        context,
                        if (account.blocked) R.color.status_danger_bg else R.color.status_success_bg
                    )
                )

                // Tránh bắn sự kiện khi đang tái chế ViewHolder và không cho khóa tài khoản Quản trị viên
                switchBlocked.setOnCheckedChangeListener(null)
                switchBlocked.isChecked = account.blocked
                switchBlocked.visibleIf(!row.isSelf && account.role != Role.ADMIN)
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
    val startTimeText: String,
    val shortDateText: String,
    val timeAndPlaceText: String,
    val peerName: String,
    val peerAvatarPath: String,
    val statusLabel: String,
    val statusDotColorRes: Int,
    val cardBgColorRes: Int,
    val cardStrokeColorRes: Int,
    val badgeBgColorRes: Int,
    val badgeTextColorRes: Int,
    val reviewsSummary: String,
    val canAccept: Boolean,
    val canCancel: Boolean,
    val canComplete: Boolean,
    val completeReady: Boolean,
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
            val ctx = binding.root.context
            with(binding) {
                tvSessionStartTime.text = item.startTimeText
                tvSessionShortDate.text = item.shortDateText
                viewTimelineDot.background?.mutate()?.setTint(ContextCompat.getColor(ctx, item.statusDotColorRes))

                cardSession.setCardBackgroundColor(ContextCompat.getColor(ctx, item.cardBgColorRes))
                cardSession.strokeColor = ContextCompat.getColor(ctx, item.cardStrokeColorRes)

                tvSessionSubject.text = item.subject
                tvSessionStatus.text = item.statusLabel
                tvSessionStatus.background?.mutate()?.setTint(ContextCompat.getColor(ctx, item.badgeBgColorRes))
                tvSessionStatus.setTextColor(ContextCompat.getColor(ctx, item.badgeTextColorRes))

                tvSessionTimePlace.text = item.timeAndPlaceText
                bindAvatar(imgPeerAvatar, tvPeerInitial, item.peerName, item.peerAvatarPath)
                tvSessionPartner.text = ctx.getString(R.string.sessions_with_partner, item.peerName)

                tvSessionReviews.text = item.reviewsSummary
                tvSessionReviews.visibleIf(item.reviewsSummary.isNotEmpty())

                tvWaitEndHint.visibleIf(item.canComplete && !item.completeReady)

                btnAcceptSession.visibleIf(item.canAccept)
                btnCompleteSession.visibleIf(item.canComplete)
                btnCompleteSession.isEnabled = item.completeReady
                btnCompleteSession.alpha = if (item.completeReady) 1f else 0.5f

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
    val timeText: String,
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
            with(binding) {
                tvMessageContent.text = item.content
                tvMessageTime.text = item.timeText

                layoutBubble.setBackgroundResource(
                    if (item.isMine) R.drawable.bg_chat_bubble_mine else R.drawable.bg_chat_bubble_peer
                )
                layoutBubble.gravity = if (item.isMine) Gravity.END else Gravity.START

                val params = layoutBubble.layoutParams as ConstraintLayout.LayoutParams
                params.horizontalBias = if (item.isMine) 1f else 0f
                layoutBubble.layoutParams = params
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

data class ConversationItem(
    val partnerId: Long,
    val partnerName: String,
    val avatarPath: String,
    val lastMessagePreview: String,
    val timeLabel: String,
    val skillTag: String,
    val sortTimestamp: Long
)

class ConversationListAdapter(
    private val onConversationClick: (ConversationItem) -> Unit
) : ListAdapter<ConversationItem, ConversationListAdapter.ConversationViewHolder>(ConversationDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConversationViewHolder {
        val binding = ItemConversationRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ConversationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ConversationViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ConversationViewHolder(
        private val binding: ItemConversationRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ConversationItem) {
            val ctx = binding.root.context
            with(binding) {
                bindAvatar(imgConvAvatar, tvConvInitial, item.partnerName, item.avatarPath)
                tvConvName.text = item.partnerName
                tvConvTime.text = item.timeLabel
                tvConvTime.visibleIf(item.timeLabel.isNotEmpty())
                tvConvPreview.text = item.lastMessagePreview
                tvConvSkill.text = item.skillTag
                tvConvSkill.visibleIf(item.skillTag.isNotEmpty())
                tvConvSkill.background?.mutate()?.setTint(ContextCompat.getColor(ctx, R.color.chip_share_bg))
                root.setOnClickListener { onConversationClick(item) }
            }
        }
    }

    class ConversationDiffCallback : DiffUtil.ItemCallback<ConversationItem>() {
        override fun areItemsTheSame(oldItem: ConversationItem, newItem: ConversationItem): Boolean =
            oldItem.partnerId == newItem.partnerId

        override fun areContentsTheSame(oldItem: ConversationItem, newItem: ConversationItem): Boolean =
            oldItem == newItem
    }
}
