package com.ute.co_study.ui.learner

import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.setFragmentResultListener
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentPartnerDetailBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.Review
import com.ute.co_study.model.StudySession
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.parseSkillTokens
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class PartnerDetailFragment : Fragment() {

    private var _binding: FragmentPartnerDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var partnerId: Long = -1L
    private var currentPartner: Account? = null
    private var cachedAccounts: List<Account> = emptyList()
    private var cachedConnections: List<Connection> = emptyList()
    private var cachedSessions: List<StudySession> = emptyList()
    private var cachedReviews: List<Review> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        partnerId = savedInstanceState?.getLong(KEY_PARTNER_ID, -1L) ?: -1L

        // Đăng ký Fragment Result Listener trong onCreate() (Bài 7)
        setFragmentResultListener(RESULT_KEY_PARTNER) { _, bundle ->
            partnerId = bundle.getLong(KEY_PARTNER_ID, -1L)
            if (_binding != null) renderPartner()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPartnerDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (activity as? LearnerActivity)?.updateSubScreenHeader(
            title = getString(R.string.partner_detail_title)
        )
        setupListeners()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_PARTNER_ID, partnerId)
    }

    private fun setupListeners() {
        with(binding) {
            btnSendInvite.setOnClickListener {
                if (partnerId > 0L) viewModel.sendConnectionRequest(partnerId)
            }
            btnAcceptInvite.setOnClickListener {
                if (partnerId > 0L) viewModel.respondConnection(partnerId, accept = true)
            }
            btnDeclineInvite.setOnClickListener {
                if (partnerId > 0L) viewModel.respondConnection(partnerId, accept = false)
            }
            btnOpenChat.setOnClickListener {
                if (partnerId > 0L) {
                    setFragmentResult(
                        ChatFragment.RESULT_KEY_CHAT,
                        bundleOf(ChatFragment.KEY_PARTNER_ID to partnerId)
                    )
                    parentFragmentManager.commit {
                        setReorderingAllowed(true)
                        replace(R.id.fragmentContainer, ChatFragment())
                        addToBackStack(null)
                    }
                }
            }
            btnProposeSession.setOnClickListener {
                if (partnerId > 0L) {
                    AddSessionDialogFragment.newInstance(partnerId)
                        .show(childFragmentManager, "ADD_SESSION")
                }
            }
            // Implicit Intent (Bài 3): Mở ứng dụng Email có kiểm tra resolveActivity
            btnSendEmail.setOnClickListener {
                val email = currentPartner?.email ?: return@setOnClickListener
                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$email")
                    putExtra(Intent.EXTRA_SUBJECT, getString(R.string.email_subject_study))
                }
                if (emailIntent.resolveActivity(requireContext().packageManager) != null) {
                    startActivity(emailIntent)
                } else {
                    requireContext().toast(getString(R.string.msg_no_email_app))
                }
            }
            btnReportUser.setOnClickListener {
                if (partnerId > 0L) {
                    ReportUserDialogFragment.newInstance(partnerId)
                        .show(childFragmentManager, "REPORT_USER")
                }
            }
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderPartner()
        }
        viewModel.allConnections.observe(viewLifecycleOwner) { connections ->
            cachedConnections = connections
            renderPartner()
        }
        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            cachedSessions = sessions
            renderPartner()
        }
        viewModel.allReviews.observe(viewLifecycleOwner) { reviews ->
            cachedReviews = reviews
            renderPartner()
        }
    }

    private fun renderPartner() {
        val myId = viewModel.currentUserId.value ?: return
        val partner = cachedAccounts.find { it.id == partnerId }
        currentPartner = partner

        with(binding) {
            if (partner == null) {
                tvPartnerName.text = getString(R.string.empty_list)
                return
            }

            (activity as? LearnerActivity)?.updateSubScreenHeader(
                title = partner.fullName,
                subtitle = getString(R.string.partner_detail_title)
            )

            bindAvatar(imgPartnerAvatar, tvPartnerInitial, partner.fullName, partner.avatarPath)
            tvPartnerName.text = partner.fullName
            tvPartnerEmail.text = partner.email
            tvPartnerBio.text = partner.bio.ifBlank { "Chưa có giới thiệu." }

            populateSkillChips(
                cgShareSkills,
                parseSkillTokens(partner.shareSkills),
                R.color.chip_share_bg,
                R.color.chip_share_text
            )
            populateSkillChips(
                cgLearnSkills,
                parseSkillTokens(partner.learnSkills),
                R.color.chip_learn_bg,
                R.color.chip_learn_text
            )

            val connection = cachedConnections.find {
                (it.senderId == myId && it.recipientId == partner.id) ||
                    (it.recipientId == myId && it.senderId == partner.id)
            }
            val (statusBg, statusFg) = when (connection?.status) {
                ConnectionStatus.ACCEPTED -> R.color.status_success_bg to R.color.status_success
                ConnectionStatus.PENDING -> R.color.status_warning_bg to R.color.status_warning
                ConnectionStatus.DECLINED -> R.color.status_danger_bg to R.color.status_danger
                else -> R.color.chip_neutral_bg to R.color.text_secondary
            }
            tvConnectionStatus.text = connection?.status?.toStatusLabel() ?: "Chưa kết nối"
            tvConnectionStatus.background?.mutate()?.setTint(ContextCompat.getColor(requireContext(), statusBg))
            tvConnectionStatus.setTextColor(ContextCompat.getColor(requireContext(), statusFg))

            val partnerSessionIds = cachedSessions
                .filter { it.ownerId == partner.id || it.partnerId == partner.id }
                .map { it.id }
                .toSet()
            val receivedReviews = cachedReviews.filter {
                it.sessionId in partnerSessionIds && it.authorId != partner.id
            }
            layoutPartnerRating.background?.mutate()?.setTint(
                ContextCompat.getColor(requireContext(), R.color.status_warning_bg)
            )
            tvPartnerRating.text = if (receivedReviews.isNotEmpty()) {
                val avg = receivedReviews.map { it.stars }.average()
                getString(R.string.label_rating_summary, avg, receivedReviews.size)
            } else {
                getString(R.string.label_no_reviews)
            }

            btnSendInvite.visibleIf(connection == null)
            layoutPendingActions.visibleIf(
                connection?.status == ConnectionStatus.PENDING && connection.recipientId == myId
            )
            val isConnected = connection?.status == ConnectionStatus.ACCEPTED
            btnOpenChat.visibleIf(isConnected)
            btnProposeSession.visibleIf(isConnected)
        }
    }

    private fun populateSkillChips(
        group: ChipGroup,
        skills: List<String>,
        bgColorRes: Int,
        textColorRes: Int
    ) {
        group.removeAllViews()
        val ctx = requireContext()
        val bg = ColorStateList.valueOf(ContextCompat.getColor(ctx, bgColorRes))
        val fg = ContextCompat.getColor(ctx, textColorRes)
        val labels = skills.ifEmpty { listOf(getString(R.string.label_not_updated)) }
        labels.forEach { label ->
            val chip = Chip(ctx).apply {
                text = label
                isClickable = false
                isCheckable = false
                chipBackgroundColor = if (skills.isEmpty()) {
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.chip_neutral_bg))
                } else {
                    bg
                }
                setTextColor(if (skills.isEmpty()) ContextCompat.getColor(ctx, R.color.text_secondary) else fg)
                chipStrokeWidth = 0f
                chipCornerRadius = resources.getDimension(R.dimen.radius_pill)
                textSize = 12f
                setEnsureMinTouchTargetSize(false)
            }
            group.addView(chip)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val RESULT_KEY_PARTNER = "PARTNER_SELECTED"
        const val KEY_PARTNER_ID = "PARTNER_ID"
    }
}
