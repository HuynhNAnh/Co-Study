package com.ute.co_study.ui.moderator

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.setFragmentResultListener
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentReportDetailBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.Role
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class ReportDetailFragment : Fragment() {

    private var _binding: FragmentReportDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var reportId: Long = -1L
    private var cachedAccounts: List<Account> = emptyList()
    private var cachedReports: List<Report> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        reportId = savedInstanceState?.getLong(KEY_REPORT_ID, -1L) ?: -1L

        setFragmentResultListener(RESULT_KEY_REPORT) { _, bundle ->
            reportId = bundle.getLong(KEY_REPORT_ID, -1L)
            if (_binding != null) renderReport()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupListeners()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_REPORT_ID, reportId)
    }

    private fun setupListeners() {
        with(binding) {
            btnMarkInReview.setOnClickListener { submitDecision(ReportStatus.IN_REVIEW) }
            btnEscalateAdmin.setOnClickListener { submitDecision(ReportStatus.ESCALATED) }
            btnResolveReport.setOnClickListener { submitDecision(ReportStatus.RESOLVED) }
            btnDismissReport.setOnClickListener { submitDecision(ReportStatus.DISMISSED) }
            btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        }
    }

    private fun submitDecision(nextStatus: String) {
        val decision = binding.edtDecision.trimmedText()
        if (decision.isBlank()) {
            binding.edtDecision.error = getString(R.string.hint_decision)
            binding.edtDecision.requestFocus()
            return
        }
        requireContext().showConfirmDialog(
            title = getString(R.string.action_confirm),
            message = getString(R.string.confirm_report_action, nextStatus.toStatusLabel())
        ) {
            viewModel.handleReport(reportId, nextStatus, decision)
            binding.edtDecision.text?.clear()
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderReport()
        }
        viewModel.allReports.observe(viewLifecycleOwner) { reports ->
            cachedReports = reports
            renderReport()
        }
    }

    private fun renderReport() {
        val myId = viewModel.currentUserId.value ?: return
        val me = cachedAccounts.find { it.id == myId }
        val report = cachedReports.find { it.id == reportId } ?: return

        val authorName = cachedAccounts.find { it.id == report.authorId }?.fullName ?: "Tài khoản #${report.authorId}"
        val targetName = cachedAccounts.find { it.id == report.targetId }?.fullName ?: "Tài khoản #${report.targetId}"

        with(binding) {
            tvReportTitle.text = getString(R.string.report_detail_title, report.id)
            tvReportParties.text = "Người báo cáo: $authorName\nNgười bị báo cáo: $targetName"
            tvReportReason.text = "Nội dung: ${report.reason}"
            tvReportStatus.text = "Trạng thái: ${report.status.toStatusLabel()}"

            tvReportDecision.text = "Ghi chú xử lý: ${report.decision}"
            tvReportDecision.visibleIf(report.decision.isNotBlank())

            val isClosed = report.status == ReportStatus.RESOLVED || report.status == ReportStatus.DISMISSED
            val canAct = !isClosed && (report.status != ReportStatus.ESCALATED || me?.role == Role.ADMIN)

            layoutDecisionBox.visibleIf(canAct)
            btnEscalateAdmin.visibleIf(canAct && me?.role == Role.MODERATOR)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val RESULT_KEY_REPORT = "REPORT_SELECTED"
        const val KEY_REPORT_ID = "REPORT_ID"
    }
}
