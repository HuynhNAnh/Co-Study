package com.ute.co_study.ui.moderator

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
import com.ute.co_study.databinding.FragmentModerationListBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.Role
import com.ute.co_study.ui.adapter.CardItem
import com.ute.co_study.ui.adapter.CardListAdapter
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class ModerationListFragment : Fragment() {

    private var _binding: FragmentModerationListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var reportAdapter: CardListAdapter

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedReports: List<Report> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModerationListBinding.inflate(inflater, container, false)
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
        reportAdapter = CardListAdapter(
            onItemClick = { item ->
                // Gửi ID báo cáo qua Fragment Result API (Bài 7)
                setFragmentResult(
                    ReportDetailFragment.RESULT_KEY_REPORT,
                    bundleOf(ReportDetailFragment.KEY_REPORT_ID to item.id)
                )
                parentFragmentManager.commit {
                    setReorderingAllowed(true)
                    replace(R.id.fragmentContainer, ReportDetailFragment())
                    addToBackStack(null)
                }
            }
        )
        binding.rvReports.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = reportAdapter
        }
    }

    private fun setupListeners() {
        binding.edtSearchReports.doAfterTextChanged { renderReports() }
        binding.chipGroupReportFilter.setOnCheckedStateChangeListener { _, _ ->
            styleFilterChips()
            renderReports()
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            styleFilterChips()
            renderReports()
        }
        viewModel.allReports.observe(viewLifecycleOwner) { reports ->
            cachedReports = reports
            renderReports()
        }
    }

    private fun currentAccentColorRes(): Int {
        val myId = viewModel.currentUserId.value ?: 0L
        val me = cachedAccounts.find { it.id == myId }
        return if (me?.role == Role.ADMIN) R.color.primary_green else R.color.role_moderator
    }

    private fun styleFilterChips() {
        val ctx = requireContext()
        val accentRes = currentAccentColorRes()
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, accentRes))
        val activeFg = ContextCompat.getColor(ctx, R.color.white)
        val idleBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_surface))
        val idleStroke = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.border_stroke))
        val idleFg = ContextCompat.getColor(ctx, R.color.text_primary)

        val group = binding.chipGroupReportFilter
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

    private fun renderReports() {
        val newCount = cachedReports.count { it.status == ReportStatus.NEW }
        val inReviewCount = cachedReports.count { it.status == ReportStatus.IN_REVIEW }
        val escalatedCount = cachedReports.count { it.status == ReportStatus.ESCALATED }
        binding.tvKpiNew.text = newCount.toString()
        binding.tvKpiInReview.text = inReviewCount.toString()
        binding.tvKpiEscalated.text = escalatedCount.toString()

        val query = binding.edtSearchReports.trimmedText()
        val filterId = binding.chipGroupReportFilter.checkedChipId

        val filtered = cachedReports.filter { report ->
            val matchesStatus = when (filterId) {
                R.id.chipReportsOpen -> report.status != ReportStatus.RESOLVED && report.status != ReportStatus.DISMISSED
                R.id.chipReportsClosed -> report.status == ReportStatus.RESOLVED || report.status == ReportStatus.DISMISSED
                else -> true
            }
            if (!matchesStatus) return@filter false

            val targetName = cachedAccounts.find { it.id == report.targetId }?.fullName.orEmpty()
            val textToSearch = "#${report.id} $targetName ${report.reason} ${report.status.toStatusLabel()}"
            query.isEmpty() || textToSearch.contains(query, ignoreCase = true)
        }

        val accentRes = currentAccentColorRes()
        val items = filtered.map { report ->
            val targetName = cachedAccounts.find { it.id == report.targetId }?.fullName ?: "Tài khoản #${report.targetId}"
            val (badgeColor, badgeBg) = when (report.status) {
                ReportStatus.RESOLVED -> R.color.status_success to R.color.status_success_bg
                ReportStatus.DISMISSED -> R.color.text_secondary to R.color.chip_neutral_bg
                ReportStatus.ESCALATED -> R.color.role_admin to R.color.role_admin_light
                else -> R.color.role_moderator to R.color.role_moderator_light
            }
            CardItem(
                id = report.id,
                title = "Báo cáo #${report.id} · $targetName",
                subtitle = report.reason,
                badge = report.status.toStatusLabel(),
                avatarColorRes = accentRes,
                badgeColorRes = badgeColor,
                badgeBgRes = badgeBg
            )
        }

        reportAdapter.submitList(items)
        binding.layoutEmpty.visibleIf(items.isEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvReports.adapter = null
        _binding = null
    }
}
