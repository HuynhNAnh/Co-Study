package com.ute.co_study.ui.moderator

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.setFragmentResultListener
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentModeratorProgressLookupBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Role
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.StudySession
import com.ute.co_study.model.SystemConfig
import com.ute.co_study.model.buildLearningBadges
import com.ute.co_study.model.calculateLearningProgress
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.util.Locale

class ModeratorProgressLookupFragment : Fragment() {

    private var _binding: FragmentModeratorProgressLookupBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var sessionAdapter: SessionLookupAdapter

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedSessions: List<StudySession> = emptyList()
    private var cachedConfig: SystemConfig? = null
    private var selectedLearnerId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            selectedLearnerId = savedInstanceState.getLong(KEY_LEARNER_ID, -1L)
        }

        setFragmentResultListener(RESULT_KEY_LOOKUP) { _, bundle ->
            val targetId = bundle.getLong(KEY_LEARNER_ID, -1L)
            if (targetId > 0L) {
                selectedLearnerId = targetId
                if (_binding != null) renderLearnersAndProgress()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModeratorProgressLookupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (activity as? ModeratorActivity)?.updateSubScreenHeader(
            getString(R.string.lookup_header_title),
            getString(R.string.toolbar_moderator)
        )

        sessionAdapter = SessionLookupAdapter()
        binding.rvLookupSessions.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = sessionAdapter
        }

        binding.edtSearchLearner.doAfterTextChanged { text ->
            binding.btnClearSearchLearner.visibleIf(!text.isNullOrBlank())
            renderLearnersAndProgress()
        }
        binding.btnClearSearchLearner.setOnClickListener {
            binding.edtSearchLearner.text?.clear()
        }

        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderLearnersAndProgress()
        }
        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            cachedSessions = sessions
            renderSelectedLearnerProgress()
        }
        viewModel.systemConfig.observe(viewLifecycleOwner) { config ->
            cachedConfig = config
            renderSelectedLearnerProgress()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_LEARNER_ID, selectedLearnerId)
    }

    private fun renderLearnersAndProgress() {
        val query = binding.edtSearchLearner.trimmedText()
        val learners = cachedAccounts.filter { account ->
            account.role == Role.LEARNER && (
                query.isEmpty() ||
                    "${account.fullName} ${account.email}".contains(query, ignoreCase = true)
                )
        }

        if (learners.none { it.id == selectedLearnerId }) {
            selectedLearnerId = learners.firstOrNull()?.id ?: -1L
        }

        val group = binding.chipGroupLearners
        group.removeAllViews()
        val ctx = requireContext()
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.role_moderator))
        val activeFg = ContextCompat.getColor(ctx, R.color.white)
        val idleBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_surface))
        val idleStroke = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.border_stroke))
        val idleFg = ContextCompat.getColor(ctx, R.color.text_primary)
        val pillRadius = resources.getDimension(R.dimen.radius_pill)

        learners.forEach { learner ->
            val checked = learner.id == selectedLearnerId
            val chip = Chip(ctx).apply {
                id = View.generateViewId()
                text = learner.fullName
                isCheckable = true
                isChecked = checked
                isCheckedIconVisible = false
                chipStrokeWidth = resources.getDimension(R.dimen.stroke_width)
                shapeAppearanceModel = shapeAppearanceModel.toBuilder()
                    .setAllCornerSizes(pillRadius)
                    .build()
                textSize = 12f
                chipBackgroundColor = if (checked) activeBg else idleBg
                chipStrokeColor = if (checked) activeBg else idleStroke
                setTextColor(if (checked) activeFg else idleFg)
                setOnClickListener {
                    selectedLearnerId = learner.id
                    renderLearnersAndProgress()
                }
            }
            group.addView(chip)
        }

        renderSelectedLearnerProgress()
    }

    private fun renderSelectedLearnerProgress() {
        val learner = cachedAccounts.find { it.id == selectedLearnerId }
        if (learner == null) {
            binding.cardLearnerProgress.visibleIf(false)
            binding.tvLookupSessionsHeader.text = getString(R.string.lookup_no_learner)
            sessionAdapter.submitList(emptyList())
            binding.tvLookupEmpty.visibleIf(true)
            binding.tvLookupEmpty.text = getString(R.string.lookup_no_learner)
            return
        }

        binding.cardLearnerProgress.visibleIf(true)
        val now = System.currentTimeMillis()
        val progress = calculateLearningProgress(cachedSessions, learner.id, now, cachedConfig)
        with(binding) {
            tvSelectedLearnerName.text = "${learner.fullName} · ${learner.email}"
            tvLookupCurrentStreak.text = String.format(Locale.getDefault(), "%d", progress.currentStreak)
            tvLookupLongestStreak.text = String.format(Locale.getDefault(), "%d", progress.longestStreak)
            tvLookupCompleted.text = String.format(Locale.getDefault(), "%d", progress.completedSessions)
            renderBadgeChips(progress.badges.toSet())
        }

        val learnerSessions = cachedSessions
            .filter { it.ownerId == learner.id || it.partnerId == learner.id }
            .sortedByDescending { it.startAt }

        val todayDay = toVietnamDay(now)
        val completedPerDay = learnerSessions
            .filter { it.status == SessionStatus.COMPLETED }
            .groupingBy { toVietnamDay(it.startAt + it.minutes * 60_000L) }
            .eachCount()

        binding.tvLookupSessionsHeader.text = getString(R.string.lookup_sessions_title, learnerSessions.size)
        val rows = learnerSessions.map { session ->
            val peerId = if (session.ownerId == learner.id) session.partnerId else session.ownerId
            val peerName = cachedAccounts.find { it.id == peerId }?.fullName ?: "Bạn học"
            val (bgRes, fgRes) = when (session.status) {
                SessionStatus.COMPLETED -> R.color.status_success_bg to R.color.status_success
                SessionStatus.CONFIRMED -> R.color.chip_share_bg to R.color.chip_share_text
                SessionStatus.PENDING -> R.color.status_warning_bg to R.color.status_warning
                else -> R.color.status_danger_bg to R.color.status_danger
            }

            val endDay = toVietnamDay(session.startAt + session.minutes * 60_000L)
            val (noteText, noteColorRes) = when {
                session.status != SessionStatus.COMPLETED ->
                    getString(R.string.lookup_not_counted_streak) to R.color.text_secondary
                endDay > todayDay ->
                    getString(R.string.lookup_future_not_counted) to R.color.status_warning
                (completedPerDay[endDay] ?: 0) > 1 ->
                    getString(R.string.lookup_counted_same_day) to R.color.role_moderator
                else ->
                    getString(R.string.lookup_counted_streak) to R.color.status_success
            }

            SessionLookupRowItem(
                id = session.id,
                subject = session.subject,
                statusLabel = session.status.toStatusLabel(),
                statusBgRes = bgRes,
                statusTextRes = fgRes,
                metaText = "${formatDateTime(session.startAt)} · ${session.minutes} phút · Cùng $peerName · ${session.place}",
                streakNoteText = noteText,
                streakNoteColorRes = noteColorRes
            )
        }

        sessionAdapter.submitList(rows)
        binding.tvLookupEmpty.visibleIf(rows.isEmpty())
        if (rows.isEmpty()) {
            binding.tvLookupEmpty.text = getString(R.string.lookup_no_sessions)
        }
    }

    private fun toVietnamDay(timestamp: Long): Long = (timestamp + 7 * 3_600_000L) / 86_400_000L

    private fun renderBadgeChips(earnedSet: Set<String>) {
        val ctx = requireContext()
        val group = binding.cgLookupBadges
        group.removeAllViews()
        val pillRadius = resources.getDimension(R.dimen.radius_pill)

        (buildLearningBadges(cachedConfig) + earnedSet).distinct().forEach { badge ->
            val earned = badge in earnedSet
            val chip = Chip(ctx).apply {
                text = if (earned) "✓ $badge" else badge
                isClickable = false
                isCheckable = false
                textSize = 11f
                setEnsureMinTouchTargetSize(false)
                shapeAppearanceModel = shapeAppearanceModel.toBuilder()
                    .setAllCornerSizes(pillRadius)
                    .build()
                if (earned) {
                    chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.streak_accent))
                    setTextColor(ContextCompat.getColor(ctx, R.color.white))
                    chipStrokeWidth = 0f
                } else {
                    chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_surface))
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                    chipStrokeWidth = resources.getDimension(R.dimen.stroke_width)
                    chipStrokeColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.streak_border))
                }
            }
            group.addView(chip)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvLookupSessions.adapter = null
        _binding = null
    }

    companion object {
        const val RESULT_KEY_LOOKUP = "LOOKUP_LEARNER"
        const val KEY_LEARNER_ID = "KEY_LEARNER_ID"
    }
}
