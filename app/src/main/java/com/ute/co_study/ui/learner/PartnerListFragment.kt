package com.ute.co_study.ui.learner

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import androidx.fragment.app.setFragmentResult
import androidx.recyclerview.widget.LinearLayoutManager
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentPartnerListBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.Role
import com.ute.co_study.ui.adapter.CardItem
import com.ute.co_study.ui.adapter.CardListAdapter
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class PartnerListFragment : Fragment() {

    private var _binding: FragmentPartnerListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var partnerAdapter: CardListAdapter

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedConnections: List<Connection> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPartnerListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        partnerAdapter = CardListAdapter(
            onItemClick = { item ->
                // Gửi ID bạn học qua Fragment Result API (Bài 7)
                setFragmentResult(
                    PartnerDetailFragment.RESULT_KEY_PARTNER,
                    bundleOf(PartnerDetailFragment.KEY_PARTNER_ID to item.id)
                )
                parentFragmentManager.commit {
                    setReorderingAllowed(true)
                    replace(R.id.fragmentContainer, PartnerDetailFragment())
                    addToBackStack(null)
                }
            }
        )
        binding.rvPartners.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = partnerAdapter
        }
    }

    private fun setupListeners() {
        binding.edtSearch.doAfterTextChanged { renderList() }
        binding.rgPartnerFilter.setOnCheckedChangeListener { _, _ -> renderList() }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderList()
        }
        viewModel.allConnections.observe(viewLifecycleOwner) { connections ->
            cachedConnections = connections
            renderList()
        }
    }

    private fun renderList() {
        val myId = viewModel.currentUserId.value ?: return
        val query = binding.edtSearch.trimmedText()
        val onlyConnections = binding.rgPartnerFilter.checkedRadioButtonId == R.id.rbMyConnections

        val learners = cachedAccounts.filter {
            it.id != myId && it.role == Role.LEARNER && !it.blocked
        }

        val items = learners.mapNotNull { partner ->
            val connection = cachedConnections.find {
                (it.senderId == myId && it.recipientId == partner.id) ||
                    (it.recipientId == myId && it.senderId == partner.id)
            }
            if (onlyConnections && connection == null) return@mapNotNull null

            val badgeText = when {
                connection == null -> "Chưa kết nối"
                connection.status == ConnectionStatus.PENDING && connection.senderId == myId ->
                    "${connection.status.toStatusLabel()} (Đã gửi)"
                connection.status == ConnectionStatus.PENDING ->
                    "${connection.status.toStatusLabel()} (Cần phản hồi)"
                else -> connection.status.toStatusLabel()
            }
            val badgeColor = when (connection?.status) {
                ConnectionStatus.ACCEPTED -> R.color.status_success
                ConnectionStatus.PENDING -> R.color.status_warning
                ConnectionStatus.DECLINED -> R.color.status_danger
                else -> R.color.text_secondary
            }

            val subtitle = "Chia sẻ: ${partner.shareSkills.ifBlank { "Chưa cập nhật" }}\n" +
                "Muốn học: ${partner.learnSkills.ifBlank { "Chưa cập nhật" }}"

            CardItem(
                id = partner.id,
                title = partner.fullName,
                subtitle = subtitle,
                badge = badgeText,
                avatarColorRes = R.color.primary_green,
                badgeColorRes = badgeColor
            )
        }.filter { item ->
            query.isEmpty() || (item.title + item.subtitle + item.badge).contains(query, ignoreCase = true)
        }

        partnerAdapter.submitList(items)
        binding.layoutEmpty.visibleIf(items.isEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvPartners.adapter = null
        _binding = null
    }
}
