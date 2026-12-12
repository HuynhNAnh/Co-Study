package com.ute.co_study.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentAdminHomeBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.AuditLog
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.Role
import com.ute.co_study.model.Skill
import com.ute.co_study.model.StudySession
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.toRoleLabel
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class AdminHomeFragment : Fragment() {

    private var _binding: FragmentAdminHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedSkills: List<Skill> = emptyList()
    private var cachedReports: List<Report> = emptyList()
    private var cachedSessions: List<StudySession> = emptyList()
    private var cachedLogs: List<AuditLog> = emptyList()

    private var featuredReportId: Long = -1L
    private var featuredAccountId: Long = -1L

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        with(binding) {
            btnHeroAccounts.setOnClickListener {
                (activity as? AdminActivity)?.openAccountsTab()
            }
            cardStatAccounts.setOnClickListener {
                (activity as? AdminActivity)?.openAccountsTab()
            }
            cardStatSkills.setOnClickListener {
                (activity as? AdminActivity)?.openSkillsTab()
            }
            cardStatPendingReports.setOnClickListener {
                (activity as? AdminActivity)?.openReportsTab()
            }
            tvSeeAllReports.setOnClickListener {
                (activity as? AdminActivity)?.openReportsTab()
            }
            cardFeaturedReport.setOnClickListener {
                if (featuredReportId > 0L) {
                    (activity as? AdminActivity)?.openReportDetail(featuredReportId)
                }
            }
            tvSeeAllAccounts.setOnClickListener {
                (activity as? AdminActivity)?.openAccountsTab()
            }
            cardFeaturedAccount.setOnClickListener {
                if (featuredAccountId > 0L) {
                    (activity as? AdminActivity)?.openAccountDetail(featuredAccountId)
                }
            }
            btnFeaturedAccountAction.setOnClickListener {
                if (featuredAccountId > 0L) {
                    (activity as? AdminActivity)?.openAccountDetail(featuredAccountId)
                }
            }
            tvSeeAllJournal.setOnClickListener {
                (activity as? AdminActivity)?.openAuditJournal()
            }
            cardLatestJournal.setOnClickListener {
                (activity as? AdminActivity)?.openAuditJournal()
            }
            btnOpenSystemConfig.setOnClickListener {
                (activity as? AdminActivity)?.openSystemConfig()
            }
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderHome()
        }
        viewModel.allSkills.observe(viewLifecycleOwner) { skills ->
            cachedSkills = skills
            renderHome()
        }
        viewModel.allReports.observe(viewLifecycleOwner) { reports ->
            cachedReports = reports
            renderHome()
        }
        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            cachedSessions = sessions
            renderHome()
        }
        viewModel.allAuditLogs.observe(viewLifecycleOwner) { logs ->
            cachedLogs = logs
            renderHome()
        }
    }

    private fun renderHome() {
        val myId = viewModel.currentUserId.value ?: return
        val me = cachedAccounts.find { it.id == myId }
        val ctx = requireContext()

        with(binding) {
            val fullName = me?.fullName ?: getString(R.string.role_admin)
            tvHomeGreeting.text = getString(R.string.greeting_learner, fullName)
            bindAvatar(imgHomeAvatar, tvHomeAvatarInitial, fullName, me?.avatarPath.orEmpty())

            val activeAccounts = cachedAccounts.count { !it.blocked }
            val openReports = cachedReports.count {
                it.status != ReportStatus.RESOLVED && it.status != ReportStatus.DISMISSED
            }
            tvStatAccounts.text = cachedAccounts.size.toString()
            tvStatSkills.text = cachedSkills.size.toString()
            tvStatPendingReports.text = openReports.toString()
            tvOverviewStats.text = getString(
                R.string.admin_overview_stats,
                activeAccounts,
                cachedAccounts.size,
                cachedSkills.size,
                cachedSessions.size
            )

            // Báo cáo ưu tiên (ưu tiên ESCALATED, rồi NEW/IN_REVIEW)
            val featuredReport = cachedReports.firstOrNull { it.status == ReportStatus.ESCALATED }
                ?: cachedReports.firstOrNull {
                    it.status != ReportStatus.RESOLVED && it.status != ReportStatus.DISMISSED
                }
            featuredReportId = featuredReport?.id ?: -1L
            cardFeaturedReport.visibleIf(featuredReport != null)
            tvNoFeaturedReport.visibleIf(featuredReport == null)
            featuredReport?.let { report ->
                val targetName = cachedAccounts.find { it.id == report.targetId }?.fullName
                    ?: "Tài khoản #${report.targetId}"
                tvFeaturedReportTitle.text = "Báo cáo #${report.id} · $targetName"
                tvFeaturedReportReason.text = report.reason
                tvFeaturedReportStatus.text = report.status.toStatusLabel()
                val (fg, bg) = when (report.status) {
                    ReportStatus.ESCALATED -> R.color.primary_green to R.color.primary_light
                    else -> R.color.status_warning to R.color.status_warning_bg
                }
                tvFeaturedReportStatus.setTextColor(ContextCompat.getColor(ctx, fg))
                tvFeaturedReportStatus.background?.mutate()?.setTint(ContextCompat.getColor(ctx, bg))
            }

            // Tài khoản nổi bật (ưu tiên tài khoản đang khóa hoặc thành viên khác)
            val featuredAccount = cachedAccounts.firstOrNull { it.id != myId && it.blocked }
                ?: cachedAccounts.firstOrNull { it.id != myId }
            featuredAccountId = featuredAccount?.id ?: -1L
            cardFeaturedAccount.visibleIf(featuredAccount != null)
            featuredAccount?.let { acc ->
                val avatarColor = if (acc.role == Role.MODERATOR) R.color.role_moderator else R.color.primary_green
                bindAvatar(imgFeaturedAccountAvatar, tvFeaturedAccountInitial, acc.fullName, acc.avatarPath, avatarColor)
                tvFeaturedAccountName.text = acc.fullName
                val statusText = if (acc.blocked) "Đang bị khóa" else "Hoạt động"
                tvFeaturedAccountMeta.text = "${acc.role.toRoleLabel()} · $statusText"
            }

            val latestLog = cachedLogs.firstOrNull()
            if (latestLog != null) {
                tvLatestJournalTitle.text = "${latestLog.action} · ${latestLog.targetLabel}"
                tvLatestJournalMeta.text = "${latestLog.reason} · ${formatDateTime(latestLog.createdAt)}"
                tvLatestJournalMeta.visibleIf(true)
            } else {
                tvLatestJournalTitle.text = getString(R.string.admin_journal_empty)
                tvLatestJournalMeta.visibleIf(false)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
