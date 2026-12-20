package com.ute.co_study.ui.learner

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.setFragmentResultListener
import androidx.lifecycle.LiveData
import androidx.recyclerview.widget.LinearLayoutManager
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentChatBinding
import com.ute.co_study.model.ChatMessage
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.StudySession
import com.ute.co_study.ui.adapter.ChatMessageAdapter
import com.ute.co_study.ui.adapter.ChatMessageItem
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.formatShortDate
import com.ute.co_study.utils.formatTimeOnly
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class ChatFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var chatAdapter: ChatMessageAdapter

    private var partnerId: Long = -1L
    private var partnerName: String = ""
    private var observedPartnerId: Long = -1L
    private var activeMessagesSource: LiveData<List<ChatMessage>>? = null
    private var cachedConnections: List<Connection> = emptyList()
    private var cachedSessions: List<StudySession> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        partnerId = savedInstanceState?.getLong(KEY_PARTNER_ID, -1L) ?: -1L

        setFragmentResultListener(RESULT_KEY_CHAT) { _, bundle ->
            partnerId = bundle.getLong(KEY_PARTNER_ID, -1L)
            if (_binding != null) {
                updatePartnerHeader()
                updateProposeSessionBar()
                updateSessionBanner()
                startObservingMessages()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Khởi tạo 1 instance ListAdapter duy nhất (không tạo lại khi dữ liệu thay đổi - Bài 8)
        chatAdapter = ChatMessageAdapter()
        binding.rvMessages.apply {
            layoutManager = LinearLayoutManager(requireContext()).apply {
                stackFromEnd = true
            }
            adapter = chatAdapter
        }

        binding.btnSendMessage.setOnClickListener {
            val content = binding.edtMessage.trimmedText()
            if (content.isNotEmpty() && partnerId > 0L) {
                viewModel.sendMessage(partnerId, content)
                binding.edtMessage.text?.clear()
            }
        }

        binding.cardChatSessionBanner.setOnClickListener {
            (activity as? LearnerActivity)?.openSessionsTab()
        }

        viewModel.allAccounts.observe(viewLifecycleOwner) {
            updatePartnerHeader()
        }
        viewModel.allConnections.observe(viewLifecycleOwner) { connections ->
            cachedConnections = connections
            updateProposeSessionBar()
        }
        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            cachedSessions = sessions
            updateSessionBanner()
        }

        startObservingMessages()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_PARTNER_ID, partnerId)
    }

    private fun updatePartnerHeader() {
        val partner = viewModel.allAccounts.value?.find { it.id == partnerId }
        partnerName = partner?.fullName.orEmpty()
        val displayTitle = getString(R.string.chat_title, partnerName.ifBlank { "Bạn học" })
        val subtitle = partner?.shareSkills?.takeIf { it.isNotBlank() }?.let { "Bạn học · $it" } ?: "Trò chuyện học tập"
        (activity as? LearnerActivity)?.updateSubScreenHeader(
            title = displayTitle,
            subtitle = subtitle
        )
    }

    private fun updateProposeSessionBar() {
        val myId = viewModel.currentUserId.value ?: 0L
        val isConnected = partnerId > 0L && cachedConnections.any {
            it.status == ConnectionStatus.ACCEPTED &&
                ((it.senderId == myId && it.recipientId == partnerId) ||
                    (it.recipientId == myId && it.senderId == partnerId))
        }
        val host = activity as? LearnerActivity ?: return
        if (isConnected) {
            host.setSubScreenAction(
                label = getString(R.string.btn_chat_schedule),
                iconRes = R.drawable.ic_study_calendar,
                contentDescription = getString(R.string.btn_propose_session)
            ) {
                if (partnerId > 0L) {
                    AddSessionDialogFragment.newInstance(partnerId)
                        .show(childFragmentManager, "ADD_SESSION")
                }
            }
        } else {
            host.clearSubScreenAction()
        }
    }

    private fun updateSessionBanner() {
        val myId = viewModel.currentUserId.value ?: 0L
        if (partnerId <= 0L || myId <= 0L) {
            binding.cardChatSessionBanner.visibleIf(false)
            return
        }

        val activeSession = cachedSessions
            .filter {
                val isBetweenPair = (it.ownerId == myId && it.partnerId == partnerId) ||
                    (it.ownerId == partnerId && it.partnerId == myId)
                isBetweenPair && (it.status == SessionStatus.PENDING || it.status == SessionStatus.CONFIRMED)
            }
            .minByOrNull { it.startAt }

        if (activeSession == null) {
            binding.cardChatSessionBanner.visibleIf(false)
            return
        }

        val ctx = requireContext()
        val isPending = activeSession.status == SessionStatus.PENDING
        val canAccept = isPending && activeSession.partnerId == myId
        val bgRes = if (isPending) R.color.session_pending_bg else R.color.session_confirmed_bg
        val strokeRes = if (isPending) R.color.session_pending_border else R.color.session_confirmed_border
        val iconColorRes = if (isPending) R.color.chip_learn_text else R.color.primary_green

        with(binding) {
            cardChatSessionBanner.visibleIf(true)
            cardChatSessionBanner.setCardBackgroundColor(ContextCompat.getColor(ctx, bgRes))
            cardChatSessionBanner.strokeColor = ContextCompat.getColor(ctx, strokeRes)
            imgChatSessionIcon.setColorFilter(ContextCompat.getColor(ctx, iconColorRes))

            tvChatSessionTitle.text = activeSession.subject
            tvChatSessionMeta.text =
                "${formatTimeOnly(activeSession.startAt)} · ${formatShortDate(activeSession.startAt)} · ${activeSession.status.toStatusLabel()}"

            if (canAccept) {
                btnChatSessionAction.text = getString(R.string.btn_confirm_session)
                btnChatSessionAction.setOnClickListener {
                    viewModel.updateSessionStatus(activeSession.id, "accept")
                }
            } else {
                btnChatSessionAction.text = getString(R.string.chat_session_view)
                btnChatSessionAction.setOnClickListener {
                    (activity as? LearnerActivity)?.openSessionsTab()
                }
            }
        }
    }

    private fun startObservingMessages() {
        if (partnerId <= 0L || partnerId == observedPartnerId) return
        activeMessagesSource?.removeObservers(viewLifecycleOwner)
        observedPartnerId = partnerId

        val myId = viewModel.currentUserId.value ?: 0L
        val source = viewModel.getMessagesBetween(partnerId)
        activeMessagesSource = source
        source.observe(viewLifecycleOwner) { messages ->
            val items = messages.map { msg ->
                val isMine = msg.senderId == myId
                ChatMessageItem(
                    id = msg.id,
                    timeText = formatDateTime(msg.createdAt),
                    content = msg.content,
                    isMine = isMine
                )
            }
            chatAdapter.submitList(items) {
                if (items.isNotEmpty() && _binding != null) {
                    binding.rvMessages.scrollToPosition(items.size - 1)
                }
            }
            binding.tvChatEmpty.visibleIf(items.isEmpty())
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        (activity as? LearnerActivity)?.clearSubScreenAction()
        observedPartnerId = -1L
        activeMessagesSource = null
        binding.rvMessages.adapter = null
        _binding = null
    }

    companion object {
        const val RESULT_KEY_CHAT = "CHAT_SELECTED"
        const val KEY_PARTNER_ID = "PARTNER_ID"
    }
}
