package com.ute.co_study.ui.learner

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentLearnerHomeBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.Role
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.StudySession
import com.ute.co_study.model.WeekDayProgress
import com.ute.co_study.model.calculateLearningProgress
import com.ute.co_study.model.calculateWeekProgress
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.computeSkillMatchPercent
import com.ute.co_study.utils.formatShortDate
import com.ute.co_study.utils.formatTimeOnly
import com.ute.co_study.utils.parseSkillTokens
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class LearnerHomeFragment : Fragment() {

    private var _binding: FragmentLearnerHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedConnections: List<Connection> = emptyList()
    private var cachedSessions: List<StudySession> = emptyList()
    private var suggestedPartnerId: Long = -1L

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLearnerHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        with(binding) {
            btnHeroFindPartner.setOnClickListener {
                (activity as? LearnerActivity)?.openPartnersTab()
            }
            cardHomeStreak.setOnClickListener {
                (activity as? LearnerActivity)?.openProfileTab()
            }
            tvSeeAllPartners.setOnClickListener {
                (activity as? LearnerActivity)?.openPartnersTab()
            }
            cardSuggestedPartner.setOnClickListener {
                if (suggestedPartnerId > 0L) {
                    (activity as? LearnerActivity)?.openPartnerDetail(suggestedPartnerId)
                }
            }
            btnSuggestAction.setOnClickListener {
                if (suggestedPartnerId > 0L) {
                    (activity as? LearnerActivity)?.openPartnerDetail(suggestedPartnerId)
                }
            }
            tvSeeAllSessions.setOnClickListener {
                (activity as? LearnerActivity)?.openSessionsTab()
            }
            cardHomeUpcomingSession.setOnClickListener {
                (activity as? LearnerActivity)?.openSessionsTab()
            }
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderHome()
        }
        viewModel.allConnections.observe(viewLifecycleOwner) { connections ->
            cachedConnections = connections
            renderHome()
        }
        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            cachedSessions = sessions
            renderHome()
        }
    }

    private fun renderHome() {
        val myId = viewModel.currentUserId.value ?: return
        val me = cachedAccounts.find { it.id == myId }

        with(binding) {
            // 1. Lời chào & avatar
            val fullName = me?.fullName ?: "Học viên"
            tvHomeGreeting.text = getString(R.string.greeting_learner, fullName)
            bindAvatar(imgHomeAvatar, tvHomeAvatarInitial, fullName, me?.avatarPath.orEmpty())

            // 2. Streak 7 ngày
            val progress = calculateLearningProgress(cachedSessions, myId)
            val weekDays = calculateWeekProgress(cachedSessions, myId)
            tvHomeStreakTitle.text = if (progress.currentStreak > 0) {
                getString(R.string.streak_days_active, progress.currentStreak)
            } else {
                getString(R.string.streak_days_empty)
            }
            tvHomeStreakRecord.text = getString(R.string.streak_record_badge, progress.longestStreak)
            tvHomeStreakRecord.background?.mutate()?.setTint(
                ContextCompat.getColor(requireContext(), R.color.card_surface)
            )
            renderWeekDots(weekDays)

            // 3. Bạn học phù hợp nổi bật
            val candidates = cachedAccounts.filter {
                it.id != myId && it.role == Role.LEARNER && !it.blocked
            }
            val topPartner = candidates.maxByOrNull { computeSkillMatchPercent(me, it) ?: 0 }
            suggestedPartnerId = topPartner?.id ?: -1L
            layoutPartnerContent.visibleIf(topPartner != null)
            tvSuggestEmpty.visibleIf(topPartner == null)

            if (topPartner != null) {
                bindAvatar(imgSuggestAvatar, tvSuggestInitial, topPartner.fullName, topPartner.avatarPath)
                tvSuggestName.text = topPartner.fullName
                val shareTokens = parseSkillTokens(topPartner.shareSkills)
                val learnTokens = parseSkillTokens(topPartner.learnSkills)
                tvSuggestShare.text = shareTokens.joinToString(" / ").ifBlank { topPartner.email }

                val learnText = learnTokens.firstOrNull()?.let { "Muốn học: $it" }
                    ?: getString(R.string.label_not_updated)
                tvSuggestLearnPill.text = learnText
                tvSuggestLearnPill.background?.mutate()?.setTint(
                    ContextCompat.getColor(requireContext(), R.color.chip_learn_bg)
                )

                val connection = cachedConnections.find {
                    (it.senderId == myId && it.recipientId == topPartner.id) ||
                        (it.recipientId == myId && it.senderId == topPartner.id)
                }
                val matchPercent = computeSkillMatchPercent(me, topPartner)
                when {
                    connection?.status == ConnectionStatus.ACCEPTED -> {
                        tvSuggestBadge.text = connection.status.toStatusLabel()
                        tvSuggestBadge.background?.mutate()?.setTint(
                            ContextCompat.getColor(requireContext(), R.color.status_success_bg)
                        )
                        tvSuggestBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success))
                        btnSuggestAction.text = getString(R.string.btn_view_profile)
                    }
                    matchPercent != null -> {
                        tvSuggestBadge.text = getString(R.string.label_match_percent, matchPercent)
                        tvSuggestBadge.background?.mutate()?.setTint(
                            ContextCompat.getColor(requireContext(), R.color.chip_share_bg)
                        )
                        tvSuggestBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.chip_share_text))
                        btnSuggestAction.text = if (connection == null) {
                            getString(R.string.home_btn_connect)
                        } else {
                            getString(R.string.btn_view_profile)
                        }
                    }
                    else -> {
                        tvSuggestBadge.text = connection?.status?.toStatusLabel() ?: "Gợi ý"
                        tvSuggestBadge.background?.mutate()?.setTint(
                            ContextCompat.getColor(requireContext(), R.color.chip_neutral_bg)
                        )
                        tvSuggestBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                        btnSuggestAction.text = getString(R.string.btn_view_profile)
                    }
                }
            }

            // 4. Buổi học sắp tới gần nhất
            val upcoming = cachedSessions
                .filter {
                    (it.ownerId == myId || it.partnerId == myId) &&
                        (it.status == SessionStatus.CONFIRMED || it.status == SessionStatus.PENDING)
                }
                .minByOrNull { it.startAt }

            if (upcoming != null) {
                val peerId = if (upcoming.ownerId == myId) upcoming.partnerId else upcoming.ownerId
                val peerName = cachedAccounts.find { it.id == peerId }?.fullName ?: "Bạn học"
                val endMillis = upcoming.startAt + upcoming.minutes * 60_000L
                tvUpcomingTitle.text = upcoming.subject
                tvUpcomingMeta.text = "${formatTimeOnly(upcoming.startAt)} - ${formatTimeOnly(endMillis)} · ${formatShortDate(upcoming.startAt)} · $peerName (${upcoming.status.toStatusLabel()})"
            } else {
                tvUpcomingTitle.text = getString(R.string.home_section_upcoming)
                tvUpcomingMeta.text = getString(R.string.home_no_upcoming)
            }
        }
    }

    private fun renderWeekDots(weekDays: List<WeekDayProgress>) {
        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val dotSize = (28 * density).toInt()
        val iconPad = (6 * density).toInt()
        val labelMarginTop = (5 * density).toInt()
        val labels = listOf(
            getString(R.string.day_mon),
            getString(R.string.day_tue),
            getString(R.string.day_wed),
            getString(R.string.day_thu),
            getString(R.string.day_fri),
            getString(R.string.day_sat),
            getString(R.string.day_sun)
        )

        val container = binding.layoutHomeStreakWeek
        container.removeAllViews()

        weekDays.forEachIndexed { index, day ->
            val col = LinearLayout(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }
            val circle = ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dotSize, dotSize)
                setPadding(iconPad, iconPad, iconPad, iconPad)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                when {
                    day.studied -> {
                        setBackgroundResource(R.drawable.bg_streak_dot_done)
                        setImageResource(R.drawable.ic_check_white)
                    }
                    day.isToday -> {
                        setBackgroundResource(R.drawable.bg_streak_dot_today)
                        setImageDrawable(null)
                    }
                    else -> {
                        setBackgroundResource(R.drawable.bg_streak_dot_empty)
                        setImageDrawable(null)
                    }
                }
            }
            val tvDay = TextView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = labelMarginTop }
                text = labels.getOrElse(index) { "" }
                textSize = 11f
                if (day.studied || day.isToday) {
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(ctx, R.color.streak_accent))
                } else {
                    setTextColor(ContextCompat.getColor(ctx, R.color.streak_text))
                }
            }
            col.addView(circle)
            col.addView(tvDay)
            container.addView(col)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
