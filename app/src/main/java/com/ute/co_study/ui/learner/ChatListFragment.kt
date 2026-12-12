package com.ute.co_study.ui.learner

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentChatListBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.ChatMessage
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.ui.adapter.ConversationItem
import com.ute.co_study.ui.adapter.ConversationListAdapter
import com.ute.co_study.utils.formatShortDate
import com.ute.co_study.utils.formatTimeOnly
import com.ute.co_study.utils.parseSkillTokens
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.util.Calendar

class ChatListFragment : Fragment() {

    private var _binding: FragmentChatListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var conversationAdapter: ConversationListAdapter

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedConnections: List<Connection> = emptyList()
    private var cachedMessages: List<ChatMessage> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        conversationAdapter = ConversationListAdapter { item ->
            (activity as? LearnerActivity)?.openChatWithPartner(item.partnerId)
        }
        binding.rvConversations.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = conversationAdapter
        }
    }

    private fun setupListeners() {
        binding.edtSearchMessages.doAfterTextChanged { text ->
            binding.btnClearSearchMessages.visibleIf(!text.isNullOrBlank())
            renderConversations()
        }
        binding.btnClearSearchMessages.setOnClickListener {
            binding.edtSearchMessages.text?.clear()
        }
        binding.btnGoToPartners.setOnClickListener {
            (activity as? LearnerActivity)?.openPartnersTab()
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderConversations()
        }
        viewModel.allConnections.observe(viewLifecycleOwner) { connections ->
            cachedConnections = connections
            renderConversations()
        }
        viewModel.allMessages.observe(viewLifecycleOwner) { messages ->
            cachedMessages = messages
            renderConversations()
        }
    }

    private fun formatConversationTime(timestamp: Long): String {
        val now = Calendar.getInstance()
        val msgCal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val sameDay = now.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR)
        return if (sameDay) formatTimeOnly(timestamp) else formatShortDate(timestamp)
    }

    private fun renderConversations() {
        val myId = viewModel.currentUserId.value ?: return
        val query = binding.edtSearchMessages.trimmedText()

        val acceptedPartnerIds = cachedConnections
            .filter {
                it.status == ConnectionStatus.ACCEPTED &&
                    (it.senderId == myId || it.recipientId == myId)
            }
            .map { if (it.senderId == myId) it.recipientId else it.senderId }
            .distinct()

        val items = acceptedPartnerIds.mapNotNull { partnerId ->
            val partner = cachedAccounts.find { it.id == partnerId && !it.blocked } ?: return@mapNotNull null
            val lastMsg = cachedMessages.firstOrNull {
                (it.senderId == myId && it.recipientId == partnerId) ||
                    (it.senderId == partnerId && it.recipientId == myId)
            }

            val preview = when {
                lastMsg == null -> getString(R.string.messages_no_message_yet)
                lastMsg.senderId == myId -> getString(R.string.messages_you_prefix, lastMsg.content)
                else -> lastMsg.content
            }
            val timeLabel = lastMsg?.let { formatConversationTime(it.createdAt) }.orEmpty()
            val skillTag = parseSkillTokens(partner.shareSkills).firstOrNull().orEmpty()

            ConversationItem(
                partnerId = partner.id,
                partnerName = partner.fullName,
                avatarPath = partner.avatarPath,
                lastMessagePreview = preview,
                timeLabel = timeLabel,
                skillTag = skillTag,
                sortTimestamp = lastMsg?.createdAt ?: 0L
            )
        }.filter { item ->
            query.isEmpty() ||
                (item.partnerName + " " + item.lastMessagePreview + " " + item.skillTag)
                    .contains(query, ignoreCase = true)
        }.sortedWith(
            compareByDescending<ConversationItem> { it.sortTimestamp }
                .thenBy { it.partnerName }
        )

        conversationAdapter.submitList(items)
        binding.layoutEmptyMessages.visibleIf(items.isEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvConversations.adapter = null
        _binding = null
    }
}
