package com.ute.co_study.ui.learner

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.setFragmentResultListener
import androidx.lifecycle.LiveData
import androidx.recyclerview.widget.LinearLayoutManager
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentChatBinding
import com.ute.co_study.model.ChatMessage
import com.ute.co_study.ui.adapter.ChatMessageAdapter
import com.ute.co_study.ui.adapter.ChatMessageItem
import com.ute.co_study.utils.formatDateTime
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        partnerId = savedInstanceState?.getLong(KEY_PARTNER_ID, -1L) ?: -1L

        setFragmentResultListener(RESULT_KEY_CHAT) { _, bundle ->
            partnerId = bundle.getLong(KEY_PARTNER_ID, -1L)
            if (_binding != null) {
                updatePartnerHeader()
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

        viewModel.allAccounts.observe(viewLifecycleOwner) {
            updatePartnerHeader()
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
