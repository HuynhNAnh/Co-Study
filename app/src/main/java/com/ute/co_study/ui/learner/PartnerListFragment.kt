package com.ute.co_study.ui.learner

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import androidx.fragment.app.setFragmentResult
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentPartnerListBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.Review
import com.ute.co_study.model.Role
import com.ute.co_study.model.Skill
import com.ute.co_study.model.StudySession
import com.ute.co_study.ui.adapter.PartnerCardItem
import com.ute.co_study.ui.adapter.PartnerListAdapter
import com.ute.co_study.utils.computeSkillMatchPercent
import com.ute.co_study.utils.parseSkillTokens
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class PartnerListFragment : Fragment() {

    private var _binding: FragmentPartnerListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var partnerAdapter: PartnerListAdapter

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedConnections: List<Connection> = emptyList()
    private var cachedSessions: List<StudySession> = emptyList()
    private var cachedReviews: List<Review> = emptyList()
    private var cachedSkills: List<Skill> = emptyList()

    private var selectedSkillFilter: String? = null
    private var onlyConnections: Boolean = false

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
        styleFilterChips()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        partnerAdapter = PartnerListAdapter { item ->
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
        binding.rvPartners.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = partnerAdapter
        }
    }

    private fun setupListeners() {
        binding.edtSearch.doAfterTextChanged { text ->
            binding.btnClearSearch.visibleIf(!text.isNullOrBlank())
            renderList()
        }
        binding.btnClearSearch.setOnClickListener {
            binding.edtSearch.text?.clear()
        }
        binding.chipGroupPartnerFilter.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: R.id.chipAllPartners
            when (checkedId) {
                R.id.chipAllPartners -> {
                    onlyConnections = false
                    selectedSkillFilter = null
                }
                R.id.chipMyConnections -> {
                    onlyConnections = true
                    selectedSkillFilter = null
                }
                else -> {
                    val chip = group.findViewById<Chip>(checkedId)
                    onlyConnections = false
                    selectedSkillFilter = chip?.tag as? String
                }
            }
            styleFilterChips()
            renderList()
        }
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
        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            cachedSessions = sessions
            renderList()
        }
        viewModel.allReviews.observe(viewLifecycleOwner) { reviews ->
            cachedReviews = reviews
            renderList()
        }
        viewModel.allSkills.observe(viewLifecycleOwner) { skills ->
            cachedSkills = skills
            rebuildSkillFilterChips()
        }
    }

    private fun rebuildSkillFilterChips() {
        val group = binding.chipGroupPartnerFilter
        // Xóa các chip kỹ năng động (giữ 2 chip đầu: Tất cả, Lời mời & Kết nối)
        while (group.childCount > 2) {
            group.removeViewAt(2)
        }
        cachedSkills.forEach { skill ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = skill.name
                tag = skill.name
                isCheckable = true
                isCheckedIconVisible = false
                chipCornerRadius = resources.getDimension(R.dimen.radius_pill)
                chipStrokeWidth = resources.getDimension(R.dimen.stroke_width)
                textSize = 13f
                isChecked = selectedSkillFilter == skill.name
            }
            group.addView(chip)
        }
        styleFilterChips()
    }

    private fun styleFilterChips() {
        val ctx = requireContext()
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary_green))
        val activeFg = ContextCompat.getColor(ctx, R.color.white)
        val activeStroke = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary_green))

        val neutralBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_surface))
        val neutralStroke = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.border_stroke))
        val neutralFg = ContextCompat.getColor(ctx, R.color.text_primary)

        val shareBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.chip_share_bg))
        val shareFg = ContextCompat.getColor(ctx, R.color.chip_share_text)
        val learnBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.chip_learn_bg))
        val learnFg = ContextCompat.getColor(ctx, R.color.chip_learn_text)

        val group = binding.chipGroupPartnerFilter
        for (i in 0 until group.childCount) {
            val chip = group.getChildAt(i) as? Chip ?: continue
            if (chip.isChecked) {
                chip.chipBackgroundColor = activeBg
                chip.chipStrokeColor = activeStroke
                chip.setTextColor(activeFg)
            } else if (i < 2) {
                chip.chipBackgroundColor = neutralBg
                chip.chipStrokeColor = neutralStroke
                chip.setTextColor(neutralFg)
            } else if (i % 2 == 0) {
                chip.chipBackgroundColor = shareBg
                chip.chipStrokeColor = shareBg
                chip.setTextColor(shareFg)
            } else {
                chip.chipBackgroundColor = learnBg
                chip.chipStrokeColor = learnBg
                chip.setTextColor(learnFg)
            }
        }
    }

    private fun renderList() {
        val myId = viewModel.currentUserId.value ?: return
        val me = cachedAccounts.find { it.id == myId }
        val query = binding.edtSearch.trimmedText()

        val learners = cachedAccounts.filter {
            it.id != myId && it.role == Role.LEARNER && !it.blocked
        }

        val items = learners.mapNotNull { partner ->
            val connection = cachedConnections.find {
                (it.senderId == myId && it.recipientId == partner.id) ||
                    (it.recipientId == myId && it.senderId == partner.id)
            }
            if (onlyConnections && connection == null) return@mapNotNull null

            val skillFilter = selectedSkillFilter
            if (!skillFilter.isNullOrBlank()) {
                val combinedSkills = "${partner.shareSkills} ${partner.learnSkills}"
                if (!combinedSkills.contains(skillFilter, ignoreCase = true)) return@mapNotNull null
            }

            val matchPercent = computeSkillMatchPercent(me, partner)
            val (topPillText, topPillBgRes, topPillTextRes) = when {
                connection?.status == ConnectionStatus.ACCEPTED ->
                    Triple(connection.status.toStatusLabel(), R.color.status_success_bg, R.color.status_success)
                connection?.status == ConnectionStatus.PENDING && connection.senderId == myId ->
                    Triple("Đã gửi lời mời", R.color.status_warning_bg, R.color.status_warning)
                connection?.status == ConnectionStatus.PENDING ->
                    Triple("Cần phản hồi", R.color.status_warning_bg, R.color.status_warning)
                connection?.status == ConnectionStatus.DECLINED ->
                    Triple(connection.status.toStatusLabel(), R.color.status_danger_bg, R.color.status_danger)
                matchPercent != null ->
                    Triple(getString(R.string.label_match_percent, matchPercent), R.color.chip_share_bg, R.color.chip_share_text)
                else ->
                    Triple("Chưa kết nối", R.color.chip_neutral_bg, R.color.text_secondary)
            }

            // Tính điểm đánh giá thực tế nhận được từ các buổi học với bạn học này
            val partnerSessionIds = cachedSessions
                .filter { it.ownerId == partner.id || it.partnerId == partner.id }
                .map { it.id }
                .toSet()
            val receivedReviews = cachedReviews.filter {
                it.sessionId in partnerSessionIds && it.authorId != partner.id
            }
            val ratingPart = if (receivedReviews.isNotEmpty()) {
                val avg = receivedReviews.map { it.stars }.average()
                getString(R.string.label_rating_summary, avg, receivedReviews.size)
            } else {
                getString(R.string.label_no_reviews)
            }
            val footerMeta = if (connection != null && matchPercent != null) {
                "$ratingPart · ${getString(R.string.label_match_percent, matchPercent)}"
            } else {
                ratingPart
            }

            val shareTokens = parseSkillTokens(partner.shareSkills)
            val learnTokens = parseSkillTokens(partner.learnSkills)
            val headline = shareTokens.take(2).joinToString(" / ").ifBlank {
                partner.bio.ifBlank { partner.email }
            }

            PartnerCardItem(
                id = partner.id,
                fullName = partner.fullName,
                avatarPath = partner.avatarPath,
                headline = headline,
                shareSkillsText = shareTokens.joinToString(" · ").ifBlank { getString(R.string.label_not_updated) },
                learnSkillsText = learnTokens.joinToString(" · ").ifBlank { getString(R.string.label_not_updated) },
                topPillText = topPillText,
                topPillBgRes = topPillBgRes,
                topPillTextRes = topPillTextRes,
                ratingMeta = footerMeta,
                hasRating = receivedReviews.isNotEmpty()
            )
        }.filter { item ->
            query.isEmpty() ||
                (item.fullName + " " + item.headline + " " + item.shareSkillsText + " " + item.learnSkillsText + " " + item.topPillText)
                    .contains(query, ignoreCase = true)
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
