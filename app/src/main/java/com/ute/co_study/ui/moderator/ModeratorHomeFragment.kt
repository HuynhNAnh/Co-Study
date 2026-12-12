package com.ute.co_study.ui.moderator

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentModeratorHomeBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.SkillProof
import com.ute.co_study.model.SkillProofStatus
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.util.Locale

class ModeratorHomeFragment : Fragment() {

    private var _binding: FragmentModeratorHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedReports: List<Report> = emptyList()
    private var cachedProofs: List<SkillProof> = emptyList()
    private var priorityReportId: Long = -1L

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModeratorHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        with(binding) {
            btnHeroOpenReports.setOnClickListener {
                (activity as? ModeratorActivity)?.openReportsTab()
            }
            cardKpiNew.setOnClickListener {
                (activity as? ModeratorActivity)?.openReportsTab(R.id.chipReportsOpen)
            }
            cardKpiNeedInfo.setOnClickListener {
                (activity as? ModeratorActivity)?.openReportsTab(R.id.chipReportsNeedInfo)
            }
            cardKpiEscalated.setOnClickListener {
                (activity as? ModeratorActivity)?.openReportsTab(R.id.chipReportsEscalated)
            }
            cardKpiPendingProofs.setOnClickListener {
                (activity as? ModeratorActivity)?.openProofsTab()
            }
            tvSeeAllReports.setOnClickListener {
                (activity as? ModeratorActivity)?.openReportsTab()
            }
            cardPriorityReport.setOnClickListener {
                if (priorityReportId > 0L) {
                    (activity as? ModeratorActivity)?.openReportDetail(priorityReportId)
                } else {
                    (activity as? ModeratorActivity)?.openReportsTab()
                }
            }
            cardToolProgressLookup.setOnClickListener {
                (activity as? ModeratorActivity)?.openProgressLookup()
            }
            cardToolSkillProofs.setOnClickListener {
                (activity as? ModeratorActivity)?.openProofsTab()
            }
            btnHomeRetry.setOnClickListener {
                viewModel.clearModeratorLoadError()
                viewModel.ensureModeratorDemoData()
            }
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderOverview()
        }
        viewModel.allReports.observe(viewLifecycleOwner) { reports ->
            cachedReports = reports
            renderOverview()
        }
        viewModel.allSkillProofs.observe(viewLifecycleOwner) { proofs ->
            cachedProofs = proofs
            renderOverview()
        }
        viewModel.moderatorLoadError.observe(viewLifecycleOwner) { err ->
            val hasError = !err.isNullOrBlank()
            binding.layoutHomeError.visibleIf(hasError)
            binding.tvHomeError.text = err.orEmpty()
        }
    }

    private fun renderOverview() {
        val myId = viewModel.currentUserId.value ?: return
        val me = cachedAccounts.find { it.id == myId }
        val fullName = me?.fullName ?: getString(R.string.role_moderator)

        val newCount = cachedReports.count { it.status == ReportStatus.NEW }
        val needInfoCount = cachedReports.count {
            it.status == ReportStatus.NEED_INFO || it.status == ReportStatus.ADMIN_NEED_INFO
        }
        val escalatedCount = cachedReports.count { it.status == ReportStatus.ESCALATED }
        val pendingProofsCount = cachedProofs.count { it.status == SkillProofStatus.PENDING }

        with(binding) {
            tvModHomeGreeting.text = getString(R.string.mod_home_greeting, fullName)
            bindAvatar(imgModAvatar, tvModAvatarInitial, fullName, me?.avatarPath.orEmpty(), R.color.role_moderator)

            tvHomeKpiNew.text = String.format(Locale.getDefault(), "%d", newCount)
            tvHomeKpiNeedInfo.text = String.format(Locale.getDefault(), "%d", needInfoCount)
            tvHomeKpiEscalated.text = String.format(Locale.getDefault(), "%d", escalatedCount)
            tvHomeKpiPendingProofs.text = String.format(Locale.getDefault(), "%d", pendingProofsCount)
            tvToolProofsDesc.text = getString(R.string.mod_tool_proofs_desc, pendingProofsCount)

            val priorityReport = cachedReports.firstOrNull { it.status == ReportStatus.ADMIN_NEED_INFO }
                ?: cachedReports.firstOrNull { it.status == ReportStatus.NEW }
                ?: cachedReports.firstOrNull { it.status == ReportStatus.IN_REVIEW }

            priorityReportId = priorityReport?.id ?: -1L
            layoutPriorityContent.visibleIf(priorityReport != null)
            tvPriorityEmpty.visibleIf(priorityReport == null)

            if (priorityReport != null) {
                val targetName = cachedAccounts.find { it.id == priorityReport.targetId }?.fullName
                    ?: "Tài khoản #${priorityReport.targetId}"
                tvPriorityTitle.text = "Báo cáo #${priorityReport.id} · $targetName"
                tvPriorityReason.text = "[${priorityReport.category}] ${priorityReport.reason}"
                tvPriorityBadge.text = priorityReport.status.toStatusLabel()

                val isAdminReturn = priorityReport.status == ReportStatus.ADMIN_NEED_INFO
                val fgColor = ContextCompat.getColor(
                    requireContext(),
                    if (isAdminReturn) R.color.status_danger else R.color.role_moderator
                )
                val bgColor = ContextCompat.getColor(
                    requireContext(),
                    if (isAdminReturn) R.color.status_danger_bg else R.color.role_moderator_light
                )
                tvPriorityBadge.setTextColor(fgColor)
                tvPriorityBadge.background?.mutate()?.setTint(bgColor)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
