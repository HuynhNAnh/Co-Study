package com.ute.co_study.ui.moderator

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentModeratorNotificationsBinding
import com.ute.co_study.model.ModerationNotification
import com.ute.co_study.model.NotificationTargetType
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class ModeratorNotificationsFragment : Fragment() {

    private var _binding: FragmentModeratorNotificationsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var notificationAdapter: ModerationNotificationAdapter

    private var cachedNotifications: List<ModerationNotification> = emptyList()
    private var dataLoaded: Boolean = false
    private var unreadOnly: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            unreadOnly = savedInstanceState.getBoolean(KEY_UNREAD_ONLY, false)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModeratorNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.chipGroupAlertsFilter.check(if (unreadOnly) R.id.chipAlertsUnread else R.id.chipAlertsAll)
        binding.layoutAlertsLoading.visibleIf(!dataLoaded)

        setupRecyclerView()
        setupListeners()
        styleFilterChips()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_UNREAD_ONLY, unreadOnly)
    }

    private fun setupRecyclerView() {
        notificationAdapter = ModerationNotificationAdapter { item ->
            if (!item.isRead) {
                viewModel.markNotificationRead(item.id)
            }
            val host = activity as? ModeratorActivity ?: return@ModerationNotificationAdapter
            when (item.targetType) {
                NotificationTargetType.REPORT -> host.openReportDetail(item.targetId)
                NotificationTargetType.SKILL_PROOF -> host.openSkillProofDetail(item.targetId)
                NotificationTargetType.PROGRESS -> host.openProgressLookup(item.targetId)
                else -> host.openReportsTab()
            }
        }
        binding.rvNotifications.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = notificationAdapter
        }
    }

    private fun setupListeners() {
        binding.btnMarkAllRead.setOnClickListener {
            viewModel.markAllNotificationsRead()
        }
        binding.chipGroupAlertsFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            unreadOnly = checkedIds.firstOrNull() == R.id.chipAlertsUnread
            styleFilterChips()
            renderNotifications()
        }
        binding.btnAlertsRetry.setOnClickListener {
            viewModel.clearModeratorLoadError()
            viewModel.ensureModeratorDemoData()
        }
    }

    private fun observeViewModel() {
        viewModel.allModerationNotifications.observe(viewLifecycleOwner) { notifications ->
            cachedNotifications = notifications
            dataLoaded = true
            binding.layoutAlertsLoading.visibleIf(false)
            renderNotifications()
        }
        viewModel.moderatorLoadError.observe(viewLifecycleOwner) { err ->
            val hasError = !err.isNullOrBlank()
            binding.layoutAlertsError.visibleIf(hasError)
            binding.tvAlertsError.text = err.orEmpty()
        }
    }

    private fun styleFilterChips() {
        val ctx = requireContext()
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.role_moderator))
        val activeFg = ContextCompat.getColor(ctx, R.color.white)
        val idleBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_surface))
        val idleStroke = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.border_stroke))
        val idleFg = ContextCompat.getColor(ctx, R.color.text_primary)

        val group = binding.chipGroupAlertsFilter
        for (i in 0 until group.childCount) {
            val chip = group.getChildAt(i) as? Chip ?: continue
            if (chip.isChecked) {
                chip.chipBackgroundColor = activeBg
                chip.chipStrokeColor = activeBg
                chip.setTextColor(activeFg)
            } else {
                chip.chipBackgroundColor = idleBg
                chip.chipStrokeColor = idleStroke
                chip.setTextColor(idleFg)
            }
        }
    }

    private fun renderNotifications() {
        if (!dataLoaded) return

        val unreadCount = cachedNotifications.count { !it.isRead }
        binding.chipAlertsUnread.text = getString(R.string.alerts_filter_unread, unreadCount)
        binding.btnMarkAllRead.isEnabled = unreadCount > 0
        binding.btnMarkAllRead.alpha = if (unreadCount > 0) 1f else 0.45f

        val filtered = if (unreadOnly) {
            cachedNotifications.filter { !it.isRead }
        } else {
            cachedNotifications
        }

        val items = filtered.map { item ->
            NotificationRowItem(
                id = item.id,
                title = item.title,
                message = item.message,
                timeText = formatDateTime(item.createdAt),
                targetType = item.targetType,
                targetId = item.targetId,
                isRead = item.isRead
            )
        }

        notificationAdapter.submitList(items)
        binding.layoutAlertsEmpty.visibleIf(items.isEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvNotifications.adapter = null
        _binding = null
    }

    companion object {
        private const val KEY_UNREAD_ONLY = "KEY_UNREAD_ONLY"
    }
}
