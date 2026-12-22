package com.ute.co_study.ui.moderator

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.setFragmentResultListener
import androidx.lifecycle.LiveData
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentReportDetailBinding
import com.ute.co_study.databinding.ItemReportHistoryRowBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.ModerationAction
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportCategory
import com.ute.co_study.model.ReportHistory
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.Role
import com.ute.co_study.ui.admin.AdminActivity
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toModerationActionLabel
import com.ute.co_study.utils.toRoleLabel
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class ReportDetailFragment : Fragment() {

    private var _binding: FragmentReportDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var reportId: Long = -1L
    private var observedHistoryReportId: Long = -1L
    private var activeHistorySource: LiveData<List<ReportHistory>>? = null
    private var cachedAccounts: List<Account> = emptyList()
    private var cachedReports: List<Report> = emptyList()
    private var cachedHistories: List<ReportHistory> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        reportId = savedInstanceState?.getLong(KEY_REPORT_ID, -1L) ?: -1L

        setFragmentResultListener(RESULT_KEY_REPORT) { _, bundle ->
            reportId = bundle.getLong(KEY_REPORT_ID, -1L)
            if (_binding != null) {
                startObservingHistory()
                renderReport()
            }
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
        startObservingHistory()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_REPORT_ID, reportId)
    }

    private fun setupListeners() {
        with(binding) {
            btnMarkInReview.setOnClickListener {
                submitDirectDecision(ReportStatus.IN_REVIEW)
            }
            btnRequestUserInfo.setOnClickListener {
                openActionDialog(ReportStatus.NEED_INFO, R.string.dialog_request_info_title)
            }
            btnEscalateAdmin.setOnClickListener {
                val report = cachedReports.find { it.id == reportId }
                val titleRes = if (report?.status == ReportStatus.ADMIN_NEED_INFO) {
                    R.string.dialog_resubmit_admin_title
                } else {
                    R.string.dialog_escalate_title
                }
                openActionDialog(ReportStatus.ESCALATED, titleRes)
            }
            btnAdminRequestModInfo.setOnClickListener {
                openActionDialog(ReportStatus.ADMIN_NEED_INFO, R.string.dialog_admin_return_title)
            }
            btnResolveReport.setOnClickListener {
                openActionDialog(ReportStatus.RESOLVED, R.string.dialog_resolve_title)
            }
            btnDismissReport.setOnClickListener {
                openActionDialog(ReportStatus.DISMISSED, R.string.dialog_dismiss_title)
            }
            btnApproveAppealUnlock.setOnClickListener { submitApproveAppealUnlock() }
            btnResolveAndLock.setOnClickListener { submitResolveAndLock() }
        }
    }

    private fun submitApproveAppealUnlock() {
        val reason = binding.edtDecision.trimmedText()
        if (reason.isBlank()) {
            binding.tilDecision.error = getString(R.string.hint_decision)
            binding.edtDecision.requestFocus()
            return
        }
        binding.tilDecision.error = null
        requireContext().showConfirmDialog(
            title = getString(R.string.action_confirm),
            message = getString(R.string.confirm_approve_appeal_unlock)
        ) {
            viewModel.resolveAppealAndUnlock(reportId, reason)
            binding.edtDecision.text?.clear()
        }
    }

    private fun submitResolveAndLock() {
        val reason = binding.edtDecision.trimmedText()
        if (reason.isBlank()) {
            binding.tilDecision.error = getString(R.string.hint_decision)
            binding.edtDecision.requestFocus()
            return
        }
        binding.tilDecision.error = null
        requireContext().showConfirmDialog(
            title = getString(R.string.action_confirm),
            message = getString(R.string.confirm_resolve_and_lock)
        ) {
            viewModel.resolveReportAndLock(reportId, reason, reason)
            binding.edtDecision.text?.clear()
        }
    }

    private fun openActionDialog(nextStatus: String, titleRes: Int) {
        if (reportId <= 0L) return
        val draftNote = binding.edtDecision.trimmedText()
        ReportActionDialogFragment.newInstance(
            reportId = reportId,
            nextStatus = nextStatus,
            titleRes = titleRes,
            initialNote = draftNote
        ).show(childFragmentManager, "REPORT_ACTION")
        binding.edtDecision.text?.clear()
        binding.tilDecision.error = null
    }

    private fun submitDirectDecision(nextStatus: String) {
        val decision = binding.edtDecision.trimmedText()
        if (decision.isBlank()) {
            binding.tilDecision.error = getString(R.string.hint_decision)
            binding.edtDecision.requestFocus()
            return
        }
        binding.tilDecision.error = null
        val needConfirm = ModeratorSettings.isConfirmActionEnabled(requireContext())
        if (needConfirm) {
            requireContext().showConfirmDialog(
                title = getString(R.string.action_confirm),
                message = getString(R.string.confirm_report_action, nextStatus.toStatusLabel())
            ) {
                viewModel.handleReport(reportId, nextStatus, decision)
                binding.edtDecision.text?.clear()
            }
        } else {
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

    private fun startObservingHistory() {
        if (reportId <= 0L || reportId == observedHistoryReportId) return
        activeHistorySource?.removeObservers(viewLifecycleOwner)
        observedHistoryReportId = reportId

        val source = viewModel.getReportHistory(reportId)
        activeHistorySource = source
        source.observe(viewLifecycleOwner) { histories ->
            cachedHistories = histories
            renderHistory()
        }
    }

    private fun renderReport() {
        val myId = viewModel.currentUserId.value ?: return
        val me = cachedAccounts.find { it.id == myId }
        val report = cachedReports.find { it.id == reportId } ?: return

        val ctx = requireContext()
        val isAdmin = me?.role == Role.ADMIN
        val roleAccentRes = if (isAdmin) R.color.primary_green else R.color.role_moderator
        val roleAccentColor = ContextCompat.getColor(ctx, roleAccentRes)
        val roleAccentList = ColorStateList.valueOf(roleAccentColor)

        val titleText = getString(R.string.report_detail_title, report.id)
        (activity as? ModeratorActivity)?.updateSubScreenHeader(titleText, report.category)
        (activity as? AdminActivity)?.updateSubScreenHeader(titleText)

        val authorName = cachedAccounts.find { it.id == report.authorId }?.fullName ?: "Tài khoản #${report.authorId}"
        val targetName = cachedAccounts.find { it.id == report.targetId }?.fullName ?: "Tài khoản #${report.targetId}"
        val (statusFg, statusBg) = statusColors(report.status)

        with(binding) {
            tvReportTitle.text = titleText
            tvReportCategoryTime.text = getString(
                R.string.report_category_format,
                report.category,
                if (report.createdAt > 0L) formatDateTime(report.createdAt) else "Gần đây"
            )
            tvReportCategoryTime.setTextColor(roleAccentColor)
            val isAppeal = report.category == ReportCategory.LOCK_APPEAL
            val targetAccount = cachedAccounts.find { it.id == report.targetId }
            tvReportParties.text = if (isAppeal) {
                getString(R.string.report_appeal_party_format, authorName)
            } else {
                getString(R.string.report_parties_format, authorName, targetName)
            }
            tvReportReason.text = getString(R.string.report_reason_format, report.reason)
            tvReportEvidence.text = report.evidence.ifBlank { getString(R.string.report_no_evidence) }

            tvReportStatus.text = report.status.toStatusLabel()
            tvReportStatus.setTextColor(ContextCompat.getColor(ctx, statusFg))
            tvReportStatus.background?.mutate()?.setTint(ContextCompat.getColor(ctx, statusBg))

            val hasActionTaken = report.actionTaken.isNotBlank() && report.actionTaken != ModerationAction.NONE
            tvReportActionTaken.visibleIf(hasActionTaken)
            if (hasActionTaken) {
                tvReportActionTaken.text = getString(
                    R.string.report_action_taken_label,
                    report.actionTaken.toModerationActionLabel()
                )
                tvReportActionTaken.background?.mutate()?.setTint(
                    ContextCompat.getColor(ctx, R.color.status_danger_bg)
                )
            }

            tvReportDecision.text = getString(R.string.report_decision_format, report.decision)
            tvReportDecision.visibleIf(report.decision.isNotBlank())

            btnResolveReport.backgroundTintList = roleAccentList
            btnMarkInReview.strokeColor = roleAccentList
            btnMarkInReview.setTextColor(roleAccentColor)
            btnRequestUserInfo.strokeColor = roleAccentList
            btnRequestUserInfo.setTextColor(roleAccentColor)
            btnEscalateAdmin.strokeColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.role_admin))
            btnEscalateAdmin.setTextColor(ContextCompat.getColor(ctx, R.color.role_admin))
            btnAdminRequestModInfo.strokeColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.role_moderator))
            btnAdminRequestModInfo.setTextColor(ContextCompat.getColor(ctx, R.color.role_moderator))

            val isClosed = report.status == ReportStatus.RESOLVED || report.status == ReportStatus.DISMISSED
            val isEscalated = report.status == ReportStatus.ESCALATED
            val isAdminReturn = report.status == ReportStatus.ADMIN_NEED_INFO

            val noticeMessage = when {
                isClosed -> getString(R.string.report_notice_closed)
                isEscalated && !isAdmin -> getString(R.string.report_notice_escalated)
                isAdminReturn -> getString(R.string.report_notice_admin_return)
                else -> ""
            }
            tvRoleNotice.visibleIf(noticeMessage.isNotBlank())
            tvRoleNotice.text = noticeMessage

            val canAct = !isClosed && (!isEscalated || isAdmin)
            layoutDecisionBox.visibleIf(canAct)

            if (canAct) {
                btnMarkInReview.visibleIf(
                    !isAppeal && (report.status == ReportStatus.NEW || report.status == ReportStatus.NEED_INFO)
                )
                btnRequestUserInfo.visibleIf(!isEscalated && !isAppeal)
                btnEscalateAdmin.visibleIf(!isAdmin && !isEscalated)
                btnEscalateAdmin.text = getString(
                    if (isAdminReturn) R.string.btn_resubmit_admin else R.string.btn_escalate_admin
                )
                btnAdminRequestModInfo.visibleIf(isAdmin && isEscalated && !isAppeal)
                btnApproveAppealUnlock.visibleIf(isAdmin && isAppeal && targetAccount?.blocked == true)
                btnResolveAndLock.visibleIf(isAdmin && !isAppeal)

                val canResolveOrDismiss = isAdmin || !isAdminReturn
                btnResolveReport.visibleIf(canResolveOrDismiss && !(isAdmin && isAppeal && targetAccount?.blocked == true))
                btnDismissReport.visibleIf(canResolveOrDismiss)
                btnDismissReport.text = getString(
                    if (isAppeal) R.string.btn_reject_appeal else R.string.btn_dismiss_report
                )
            }
        }
    }

    private fun renderHistory() {
        val currentBinding = _binding ?: return
        val container = currentBinding.layoutHistoryList
        container.removeAllViews()
        currentBinding.tvHistoryEmpty.visibleIf(cachedHistories.isEmpty())

        val ctx = requireContext()
        cachedHistories.forEach { item ->
            val rowBinding = ItemReportHistoryRowBinding.inflate(layoutInflater, container, false)
            val (fgRes, bgRes) = statusColors(item.status)
            rowBinding.tvHistoryActor.text = "${item.actorName} (${item.actorRole.toRoleLabel()})"
            rowBinding.tvHistoryStatus.text = item.status.toStatusLabel()
            rowBinding.tvHistoryStatus.setTextColor(ContextCompat.getColor(ctx, fgRes))
            rowBinding.tvHistoryStatus.background?.mutate()?.setTint(ContextCompat.getColor(ctx, bgRes))
            rowBinding.tvHistoryTime.text = formatDateTime(item.createdAt)

            val showAction = item.actionTaken.isNotBlank() && item.actionTaken != ModerationAction.NONE
            rowBinding.tvHistoryAction.visibleIf(showAction)
            if (showAction) {
                rowBinding.tvHistoryAction.text = getString(
                    R.string.report_action_taken_label,
                    item.actionTaken.toModerationActionLabel()
                )
            }
            rowBinding.tvHistoryNote.text = item.note
            container.addView(rowBinding.root)
        }
    }

    private fun statusColors(status: String): Pair<Int, Int> = when (status) {
        ReportStatus.RESOLVED -> R.color.status_success to R.color.status_success_bg
        ReportStatus.DISMISSED -> R.color.text_secondary to R.color.chip_neutral_bg
        ReportStatus.ESCALATED -> R.color.role_admin to R.color.role_admin_light
        ReportStatus.ADMIN_NEED_INFO -> R.color.status_danger to R.color.status_danger_bg
        ReportStatus.NEED_INFO -> R.color.status_warning to R.color.status_warning_bg
        else -> R.color.role_moderator to R.color.role_moderator_light
    }

    override fun onDestroyView() {
        super.onDestroyView()
        observedHistoryReportId = -1L
        activeHistorySource = null
        _binding = null
    }

    companion object {
        const val RESULT_KEY_REPORT = "REPORT_SELECTED"
        const val KEY_REPORT_ID = "REPORT_ID"
    }
}
