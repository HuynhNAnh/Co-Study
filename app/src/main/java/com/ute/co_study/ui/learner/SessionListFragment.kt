package com.ute.co_study.ui.learner

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentSessionListBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.Review
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.StudySession
import com.ute.co_study.ui.adapter.SessionCardItem
import com.ute.co_study.ui.adapter.SessionListAdapter
import com.ute.co_study.utils.formatShortDate
import com.ute.co_study.utils.formatTimeOnly
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.util.Calendar

class SessionListFragment : Fragment() {

    private var _binding: FragmentSessionListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var sessionAdapter: SessionListAdapter

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedConnections: List<Connection> = emptyList()
    private var cachedSessions: List<StudySession> = emptyList()
    private var cachedReviews: List<Review> = emptyList()

    private var weekOffset: Int = 0
    private var selectedDayKey: Long? = null
    private var showHistoryTab: Boolean = false
    private var calendarExpanded: Boolean = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSessionListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        weekOffset = savedInstanceState?.getInt(KEY_WEEK_OFFSET, 0) ?: 0
        showHistoryTab = savedInstanceState?.getBoolean(KEY_SHOW_HISTORY, false) ?: false
        calendarExpanded = savedInstanceState?.getBoolean(KEY_CALENDAR_EXPANDED, true) ?: true
        val savedDay = savedInstanceState?.getLong(KEY_SELECTED_DAY, -1L) ?: -1L
        selectedDayKey = savedDay.takeIf { it > 0L }

        setupRecyclerView()
        setupListeners()
        updateCalendarVisibility()
        updateSegmentStyle()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_WEEK_OFFSET, weekOffset)
        outState.putBoolean(KEY_SHOW_HISTORY, showHistoryTab)
        outState.putBoolean(KEY_CALENDAR_EXPANDED, calendarExpanded)
        outState.putLong(KEY_SELECTED_DAY, selectedDayKey ?: -1L)
    }

    private fun setupRecyclerView() {
        sessionAdapter = SessionListAdapter(
            onAccept = { sessionId ->
                viewModel.updateSessionStatus(sessionId, "accept")
            },
            onCancel = { sessionId ->
                requireContext().showConfirmDialog(
                    title = getString(R.string.btn_cancel_session),
                    message = getString(R.string.confirm_cancel_session)
                ) {
                    viewModel.updateSessionStatus(sessionId, "cancel")
                }
            },
            onComplete = { sessionId ->
                viewModel.updateSessionStatus(sessionId, "complete")
            },
            onReview = { sessionId ->
                ReviewSessionDialogFragment.newInstance(sessionId)
                    .show(childFragmentManager, "REVIEW_SESSION")
            }
        )
        binding.rvSessions.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = sessionAdapter
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    val fab = _binding?.fabCreateSession ?: return
                    if (dy > 6 && fab.isExtended) {
                        fab.shrink()
                    } else if (dy < -6 && !fab.isExtended) {
                        fab.extend()
                    }
                }
            })
        }
    }

    private fun setupListeners() {
        with(binding) {
            btnPrevWeek.setOnClickListener {
                weekOffset--
                renderWeekStrip()
            }
            btnNextWeek.setOnClickListener {
                weekOffset++
                renderWeekStrip()
            }
            tvClearDayFilter.setOnClickListener {
                selectedDayKey = null
                renderWeekStrip()
                renderSessions()
            }
            btnToggleCalendar.setOnClickListener {
                calendarExpanded = !calendarExpanded
                updateCalendarVisibility()
            }
            btnSegmentUpcoming.setOnClickListener {
                showHistoryTab = false
                updateSegmentStyle()
                renderSessions()
            }
            btnSegmentHistory.setOnClickListener {
                showHistoryTab = true
                updateSegmentStyle()
                renderSessions()
            }
            fabCreateSession.setOnClickListener {
                openCreateSessionDialog()
            }
        }
    }

    private fun openCreateSessionDialog() {
        val myId = viewModel.currentUserId.value ?: 0L
        val hasConnectedPartner = cachedConnections
            .filter {
                it.status == ConnectionStatus.ACCEPTED &&
                    (it.senderId == myId || it.recipientId == myId)
            }
            .map { if (it.senderId == myId) it.recipientId else it.senderId }
            .distinct()
            .any { partnerId -> cachedAccounts.any { it.id == partnerId && !it.blocked } }

        if (!hasConnectedPartner) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.sessions_no_connected_title)
                .setMessage(R.string.sessions_no_connected_message)
                .setPositiveButton(R.string.messages_go_partners) { _, _ ->
                    (activity as? LearnerActivity)?.openPartnersTab()
                }
                .setNegativeButton(R.string.action_close, null)
                .show()
            return
        }

        val initialTimeMillis = selectedDayKey?.let { key ->
            val year = (key / 10_000L).toInt()
            val month = ((key % 10_000L) / 100L).toInt() - 1
            val day = (key % 100L).toInt()
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, 19)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis.takeIf { it > System.currentTimeMillis() }
        } ?: -1L

        AddSessionDialogFragment.newInstance(
            partnerId = -1L,
            initialTimeMillis = initialTimeMillis
        ).show(childFragmentManager, "ADD_SESSION")
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderSessions()
        }
        viewModel.allConnections.observe(viewLifecycleOwner) { connections ->
            cachedConnections = connections
        }
        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            cachedSessions = sessions
            renderWeekStrip()
            renderSessions()
        }
        viewModel.allReviews.observe(viewLifecycleOwner) { reviews ->
            cachedReviews = reviews
            renderSessions()
        }
    }

    private fun updateCalendarVisibility() {
        binding.cardWeekStrip.visibleIf(calendarExpanded)
        binding.btnToggleCalendar.text = getString(
            if (calendarExpanded) R.string.sessions_toggle_hide_calendar else R.string.sessions_toggle_show_calendar
        )
    }

    private fun updateSegmentStyle() {
        val ctx = requireContext()
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary_green))
        val activeFg = ContextCompat.getColor(ctx, R.color.white)
        val inactiveBg = ColorStateList.valueOf(Color.TRANSPARENT)
        val inactiveFg = ContextCompat.getColor(ctx, R.color.text_secondary)

        with(binding) {
            btnSegmentUpcoming.backgroundTintList = if (!showHistoryTab) activeBg else inactiveBg
            btnSegmentUpcoming.setTextColor(if (!showHistoryTab) activeFg else inactiveFg)
            btnSegmentHistory.backgroundTintList = if (showHistoryTab) activeBg else inactiveBg
            btnSegmentHistory.setTextColor(if (showHistoryTab) activeFg else inactiveFg)
        }
    }

    private fun toLocalDayKey(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.YEAR) * 10000L + (cal.get(Calendar.MONTH) + 1) * 100L + cal.get(Calendar.DAY_OF_MONTH)
    }

    private fun renderWeekStrip() {
        val myId = viewModel.currentUserId.value ?: 0L
        val sessionDayKeys = cachedSessions
            .filter { it.ownerId == myId || it.partnerId == myId }
            .map { toLocalDayKey(it.startAt) }
            .toSet()

        val monday = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            val dayOfWeek = get(Calendar.DAY_OF_WEEK)
            val diffFromMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
            add(Calendar.DAY_OF_MONTH, diffFromMonday + weekOffset * 7)
        }
        val todayKey = toLocalDayKey(System.currentTimeMillis())

        val monthDisplay = monday.get(Calendar.MONTH) + 1
        val yearDisplay = monday.get(Calendar.YEAR)
        binding.tvMonthYear.text = "Tháng $monthDisplay, $yearDisplay"
        binding.tvClearDayFilter.visibleIf(selectedDayKey != null)

        val dayLabels = listOf(
            getString(R.string.day_mon),
            getString(R.string.day_tue),
            getString(R.string.day_wed),
            getString(R.string.day_thu),
            getString(R.string.day_fri),
            getString(R.string.day_sat),
            getString(R.string.day_sun)
        )

        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val padV = (5 * density).toInt()
        val dotSize = (5 * density).toInt()
        val dotMarginTop = (3 * density).toInt()

        val container = binding.layoutWeekDays
        container.removeAllViews()

        for (i in 0..6) {
            val dayCal = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val dayKey = toLocalDayKey(dayCal.timeInMillis)
            val isSelected = selectedDayKey == dayKey
            val isToday = dayKey == todayKey
            val hasSession = dayKey in sessionDayKeys

            val col = LinearLayout(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, padV, 0, padV)
                if (isSelected) {
                    setBackgroundResource(R.drawable.bg_day_pill_active)
                }
                setOnClickListener {
                    selectedDayKey = if (selectedDayKey == dayKey) null else dayKey
                    renderWeekStrip()
                    renderSessions()
                }
            }

            val tvLabel = TextView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                gravity = Gravity.CENTER
                text = dayLabels[i]
                textSize = 11f
                setTextColor(
                    ContextCompat.getColor(
                        ctx,
                        when {
                            isSelected -> R.color.white
                            isToday -> R.color.primary_green
                            else -> R.color.text_secondary
                        }
                    )
                )
            }

            val tvNumber = TextView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (1 * density).toInt() }
                gravity = Gravity.CENTER
                text = dayCal.get(Calendar.DAY_OF_MONTH).toString()
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(
                    ContextCompat.getColor(
                        ctx,
                        when {
                            isSelected -> R.color.white
                            isToday -> R.color.primary_green
                            else -> R.color.text_primary
                        }
                    )
                )
            }

            val dot = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                    topMargin = dotMarginTop
                }
                setBackgroundResource(R.drawable.bg_circle_avatar)
                background?.mutate()?.setTint(
                    ContextCompat.getColor(
                        ctx,
                        if (isSelected) R.color.white else R.color.primary_green
                    )
                )
                visibility = if (hasSession) View.VISIBLE else View.INVISIBLE
            }

            col.addView(tvLabel)
            col.addView(tvNumber)
            col.addView(dot)
            container.addView(col)
        }
    }

    private fun renderSessions() {
        val myId = viewModel.currentUserId.value ?: return
        val now = System.currentTimeMillis()
        val mySessions = cachedSessions.filter { it.ownerId == myId || it.partnerId == myId }

        val upcomingAll = mySessions.filter {
            it.status == SessionStatus.PENDING || it.status == SessionStatus.CONFIRMED
        }
        val historyAll = mySessions.filter {
            it.status == SessionStatus.COMPLETED || it.status == SessionStatus.CANCELED
        }

        binding.btnSegmentUpcoming.text = "${getString(R.string.sessions_tab_upcoming)} (${upcomingAll.size})"
        binding.btnSegmentHistory.text = "${getString(R.string.sessions_tab_history)} (${historyAll.size})"

        val baseList = if (showHistoryTab) historyAll else upcomingAll
        val filtered = selectedDayKey?.let { key ->
            baseList.filter { toLocalDayKey(it.startAt) == key }
        } ?: baseList

        val sorted = if (showHistoryTab) {
            filtered.sortedByDescending { it.startAt }
        } else {
            filtered.sortedBy { it.startAt }
        }

        val items = sorted.map { session ->
            val peerId = if (session.ownerId == myId) session.partnerId else session.ownerId
            val peer = cachedAccounts.find { it.id == peerId }
            val peerName = peer?.fullName ?: "Bạn học"
            val sessionReviews = cachedReviews.filter { it.sessionId == session.id }
            val alreadyReviewed = sessionReviews.any { it.authorId == myId }

            val reviewsText = sessionReviews.joinToString("\n") { review ->
                val author = cachedAccounts.find { it.id == review.authorId }?.fullName ?: "Học viên"
                "★ ${review.stars}/5 · $author: ${review.comment}"
            }

            val endMillis = session.startAt + session.minutes * 60_000L
            val timeRange = "${formatTimeOnly(session.startAt)} - ${formatTimeOnly(endMillis)} · ${session.minutes} phút · ${session.place}"

            val style = when (session.status) {
                SessionStatus.CONFIRMED -> SessionStyle(
                    dot = R.color.primary_green,
                    bg = R.color.session_confirmed_bg,
                    stroke = R.color.session_confirmed_border,
                    badgeBg = R.color.status_success_bg,
                    badgeText = R.color.status_success
                )
                SessionStatus.PENDING -> SessionStyle(
                    dot = R.color.chip_learn_text,
                    bg = R.color.session_pending_bg,
                    stroke = R.color.session_pending_border,
                    badgeBg = R.color.status_warning_bg,
                    badgeText = R.color.status_warning
                )
                SessionStatus.COMPLETED -> SessionStyle(
                    dot = R.color.status_success,
                    bg = R.color.session_completed_bg,
                    stroke = R.color.session_completed_border,
                    badgeBg = R.color.status_success_bg,
                    badgeText = R.color.status_success
                )
                else -> SessionStyle(
                    dot = R.color.status_danger,
                    bg = R.color.session_canceled_bg,
                    stroke = R.color.session_canceled_border,
                    badgeBg = R.color.status_danger_bg,
                    badgeText = R.color.status_danger
                )
            }

            SessionCardItem(
                sessionId = session.id,
                subject = session.subject,
                startTimeText = formatTimeOnly(session.startAt),
                shortDateText = formatShortDate(session.startAt),
                timeAndPlaceText = timeRange,
                peerName = peerName,
                peerAvatarPath = peer?.avatarPath.orEmpty(),
                statusLabel = session.status.toStatusLabel(),
                statusDotColorRes = style.dot,
                cardBgColorRes = style.bg,
                cardStrokeColorRes = style.stroke,
                badgeBgColorRes = style.badgeBg,
                badgeTextColorRes = style.badgeText,
                reviewsSummary = reviewsText,
                canAccept = session.status == SessionStatus.PENDING && session.partnerId == myId,
                canCancel = session.status == SessionStatus.PENDING || session.status == SessionStatus.CONFIRMED,
                canComplete = session.status == SessionStatus.CONFIRMED,
                completeReady = now >= endMillis,
                canReview = session.status == SessionStatus.COMPLETED && !alreadyReviewed
            )
        }

        sessionAdapter.submitList(items)
        binding.layoutEmpty.visibleIf(items.isEmpty())
        if (items.isEmpty()) {
            binding.fabCreateSession.extend()
        }
        binding.tvEmptySessions.text = if (mySessions.isEmpty()) {
            getString(R.string.sessions_empty)
        } else {
            getString(R.string.sessions_empty_filter)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvSessions.adapter = null
        _binding = null
    }

    private data class SessionStyle(
        val dot: Int,
        val bg: Int,
        val stroke: Int,
        val badgeBg: Int,
        val badgeText: Int
    )

    companion object {
        private const val KEY_WEEK_OFFSET = "KEY_WEEK_OFFSET"
        private const val KEY_SELECTED_DAY = "KEY_SELECTED_DAY"
        private const val KEY_SHOW_HISTORY = "KEY_SHOW_HISTORY"
        private const val KEY_CALENDAR_EXPANDED = "KEY_CALENDAR_EXPANDED"
    }
}
