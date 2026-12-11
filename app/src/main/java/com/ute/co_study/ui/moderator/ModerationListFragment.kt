package com.ute.co_study.ui.moderator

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
import com.ute.co_study.databinding.FragmentModerationListBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportStatus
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
        binding.rgReportFilter.setOnCheckedChangeListener { _, _ -> renderReports() }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderReports()
        }
        viewModel.allReports.observe(viewLifecycleOwner) { reports ->
            cachedReports = reports
            renderReports()
        }
    }

    private fun renderReports() {
        val newCount = cachedReports.count { it.status == ReportStatus.NEW }
        val inReviewCount = cachedReports.count { it.status == ReportStatus.IN_REVIEW }
        val escalatedCount = cachedReports.count { it.status == ReportStatus.ESCALATED }
        binding.tvStatsDetail.text =
            "Mới tiếp nhận: $newCount · Đang xử lý: $inReviewCount · Chuyển Quản trị: $escalatedCount"

        val query = binding.edtSearchReports.trimmedText()
        val filterId = binding.rgReportFilter.checkedRadioButtonId

        val filtered = cachedReports.filter { report ->
            val matchesStatus = when (filterId) {
                R.id.rbReportsOpen -> report.status != ReportStatus.RESOLVED && report.status != ReportStatus.DISMISSED
                R.id.rbReportsClosed -> report.status == ReportStatus.RESOLVED || report.status == ReportStatus.DISMISSED
                else -> true
            }
            if (!matchesStatus) return@filter false

            val targetName = cachedAccounts.find { it.id == report.targetId }?.fullName.orEmpty()
            val textToSearch = "#${report.id} $targetName ${report.reason} ${report.status.toStatusLabel()}"
            query.isEmpty() || textToSearch.contains(query, ignoreCase = true)
        }

        val items = filtered.map { report ->
            val targetName = cachedAccounts.find { it.id == report.targetId }?.fullName ?: "Tài khoản #${report.targetId}"
            val badgeColor = when (report.status) {
                ReportStatus.RESOLVED -> R.color.status_success
                ReportStatus.DISMISSED -> R.color.text_secondary
                ReportStatus.ESCALATED -> R.color.role_admin
                else -> R.color.role_moderator
            }
            CardItem(
                id = report.id,
                title = "Báo cáo #${report.id} · $targetName",
                subtitle = report.reason,
                badge = report.status.toStatusLabel(),
                avatarColorRes = R.color.role_moderator,
                badgeColorRes = badgeColor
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
