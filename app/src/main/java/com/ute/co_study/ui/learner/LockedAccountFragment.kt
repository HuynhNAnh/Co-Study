package com.ute.co_study.ui.learner

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentLockedAccountBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportCategory
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

/**
 * Màn hình hiển thị khi tài khoản Học viên đang bị Quản trị viên khóa:
 * - Hiển thị rõ lý do khóa từ Admin (account.lockReason).
 * - Cho phép gửi đơn giải trình trực tiếp tới Admin và theo dõi trạng thái xử lý.
 */
class LockedAccountFragment : Fragment() {

    private var _binding: FragmentLockedAccountBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedReports: List<Report> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLockedAccountBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        binding.btnSubmitAppeal.setOnClickListener {
            if (childFragmentManager.findFragmentByTag(AppealLockDialogFragment.TAG) == null) {
                AppealLockDialogFragment().show(childFragmentManager, AppealLockDialogFragment.TAG)
            }
        }
        binding.btnLockedLogout.setOnClickListener {
            (activity as? LearnerActivity)?.requestLogout()
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderLockedState()
        }
        viewModel.allReports.observe(viewLifecycleOwner) { reports ->
            cachedReports = reports
            renderLockedState()
        }
    }

    private fun renderLockedState() {
        val myId = viewModel.currentUserId.value ?: return
        val me = cachedAccounts.find { it.id == myId } ?: return
        val ctx = requireContext()

        val myAppeals = cachedReports
            .filter {
                it.authorId == myId &&
                    it.targetId == myId &&
                    it.category == ReportCategory.LOCK_APPEAL
            }
            .sortedWith(compareByDescending<Report> { it.createdAt }.thenByDescending { it.id })

        val latestAppeal = myAppeals.firstOrNull()
        val hasOpenAppeal = latestAppeal != null &&
            latestAppeal.status != ReportStatus.RESOLVED &&
            latestAppeal.status != ReportStatus.DISMISSED

        with(binding) {
            tvLockedIdentity.text = "${me.fullName} · ${me.email}"
            tvLockReason.text = me.lockReason.ifBlank { getString(R.string.locked_reason_default) }

            layoutLatestAppeal.visibleIf(latestAppeal != null)
            if (latestAppeal != null) {
                val (badgeText, badgeFg, badgeBg) = when (latestAppeal.status) {
                    ReportStatus.DISMISSED -> Triple(
                        getString(R.string.locked_appeal_dismissed_badge),
                        R.color.status_danger,
                        R.color.status_danger_bg
                    )
                    ReportStatus.RESOLVED -> Triple(
                        getString(R.string.locked_appeal_resolved_badge),
                        R.color.status_success,
                        R.color.status_success_bg
                    )
                    else -> Triple(
                        getString(R.string.locked_appeal_pending_badge),
                        R.color.role_moderator,
                        R.color.role_moderator_light
                    )
                }
                tvAppealStatusBadge.text = badgeText
                tvAppealStatusBadge.setTextColor(ContextCompat.getColor(ctx, badgeFg))
                tvAppealStatusBadge.background?.mutate()?.setTint(ContextCompat.getColor(ctx, badgeBg))

                tvAppealTime.text = if (latestAppeal.createdAt > 0L) {
                    formatDateTime(latestAppeal.createdAt)
                } else {
                    ""
                }
                tvAppealTime.visibleIf(latestAppeal.createdAt > 0L)
                tvAppealContent.text = latestAppeal.reason

                val hasReply = latestAppeal.decision.isNotBlank()
                tvAppealAdminReply.visibleIf(hasReply)
                if (hasReply) {
                    tvAppealAdminReply.text = getString(R.string.locked_appeal_admin_reply, latestAppeal.decision)
                }
            }

            btnSubmitAppeal.isEnabled = !hasOpenAppeal
            btnSubmitAppeal.alpha = if (hasOpenAppeal) 0.55f else 1f
            btnSubmitAppeal.text = when {
                hasOpenAppeal -> getString(R.string.btn_appeal_pending)
                latestAppeal?.status == ReportStatus.DISMISSED -> getString(R.string.btn_resubmit_appeal)
                else -> getString(R.string.btn_submit_appeal)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
