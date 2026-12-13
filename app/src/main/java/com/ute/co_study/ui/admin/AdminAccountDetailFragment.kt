package com.ute.co_study.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.setFragmentResultListener
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentAdminAccountDetailBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.Report
import com.ute.co_study.model.Role
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.StudySession
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toRoleLabel
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class AdminAccountDetailFragment : Fragment() {

    private var _binding: FragmentAdminAccountDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var accountId: Long = -1L
    private var cachedAccounts: List<Account> = emptyList()
    private var cachedConnections: List<Connection> = emptyList()
    private var cachedSessions: List<StudySession> = emptyList()
    private var cachedReports: List<Report> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accountId = savedInstanceState?.getLong(KEY_ACCOUNT_ID, -1L) ?: -1L
        setFragmentResultListener(RESULT_KEY_ACCOUNT) { _, bundle ->
            accountId = bundle.getLong(KEY_ACCOUNT_ID, -1L)
            if (_binding != null) renderDetail()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminAccountDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_ACCOUNT_ID, accountId)
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderDetail()
        }
        viewModel.allConnections.observe(viewLifecycleOwner) { connections ->
            cachedConnections = connections
            renderDetail()
        }
        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            cachedSessions = sessions
            renderDetail()
        }
        viewModel.allReports.observe(viewLifecycleOwner) { reports ->
            cachedReports = reports
            renderDetail()
        }
    }

    private fun renderDetail() {
        val myId = viewModel.currentUserId.value ?: return
        val target = cachedAccounts.find { it.id == accountId } ?: return
        val ctx = requireContext()

        (activity as? AdminActivity)?.updateSubScreenHeader(
            getString(R.string.admin_account_detail_title),
            target.fullName
        )

        val roleColorRes = if (target.role == Role.MODERATOR) R.color.role_moderator else R.color.primary_green
        val roleBgRes = if (target.role == Role.MODERATOR) R.color.role_moderator_light else R.color.primary_light

        val statusFg = if (target.blocked) R.color.status_danger else R.color.status_success
        val statusBg = if (target.blocked) R.color.status_danger_bg else R.color.status_success_bg

        val connectionsCount = cachedConnections.count {
            it.status == ConnectionStatus.ACCEPTED && (it.senderId == target.id || it.recipientId == target.id)
        }
        val completedCount = cachedSessions.count {
            it.status == SessionStatus.COMPLETED && (it.ownerId == target.id || it.partnerId == target.id)
        }
        val reportsAgainstCount = cachedReports.count { it.targetId == target.id }

        with(binding) {
            bindAvatar(imgDetailAvatar, tvDetailInitial, target.fullName, target.avatarPath, roleColorRes)
            tvDetailName.text = target.fullName
            tvDetailEmail.text = target.email

            tvDetailRoleBadge.text = target.role.toRoleLabel()
            tvDetailRoleBadge.setTextColor(ContextCompat.getColor(ctx, roleColorRes))
            tvDetailRoleBadge.background?.mutate()?.setTint(ContextCompat.getColor(ctx, roleBgRes))

            tvDetailStatusBadge.text = if (target.blocked) "Đang bị khóa" else "Đang hoạt động"
            tvDetailStatusBadge.setTextColor(ContextCompat.getColor(ctx, statusFg))
            tvDetailStatusBadge.background?.mutate()?.setTint(ContextCompat.getColor(ctx, statusBg))

            tvDetailBio.text = if (target.blocked && target.lockReason.isNotBlank()) {
                "${getString(R.string.admin_lock_reason_label, target.lockReason)}\n${target.bio.ifBlank { "Chưa có giới thiệu cá nhân" }}"
            } else {
                target.bio.ifBlank { "Chưa có giới thiệu cá nhân" }
            }
            tvDetailShareSkills.text = target.shareSkills.ifBlank { "Chưa khai báo" }
            tvDetailLearnSkills.text = target.learnSkills.ifBlank { "Chưa khai báo" }
            tvDetailActivitySummary.text =
                "Kết nối: $connectionsCount · Buổi hoàn thành: $completedCount · Báo cáo liên quan: $reportsAgainstCount"

            val isSelf = target.id == myId
            val isAdmin = target.role == Role.ADMIN
            layoutAdminActions.visibleIf(!isSelf && !isAdmin)

            btnChangeRole.visibleIf(!isSelf && !isAdmin && !target.blocked)
            val nextRole = if (target.role == Role.LEARNER) Role.MODERATOR else Role.LEARNER
            btnChangeRole.text = if (target.role == Role.LEARNER) {
                getString(R.string.admin_btn_make_mod)
            } else {
                getString(R.string.admin_btn_make_learner)
            }
            btnChangeRole.setOnClickListener {
                ctx.showConfirmDialog(
                    title = getString(R.string.action_confirm),
                    message = getString(R.string.admin_confirm_role, target.fullName, nextRole.toRoleLabel())
                ) {
                    viewModel.changeAccountRole(target.id, nextRole)
                }
            }

            btnToggleLock.text = if (target.blocked) {
                getString(R.string.admin_btn_unlock)
            } else {
                getString(R.string.admin_btn_lock)
            }
            btnToggleLock.setOnClickListener {
                if (target.blocked) {
                    ctx.showConfirmDialog(
                        title = getString(R.string.action_confirm),
                        message = getString(R.string.confirm_toggle_block, target.fullName)
                    ) {
                        viewModel.toggleBlockAccount(target.id, "Mở khóa tài khoản")
                    }
                } else {
                    val input = EditText(ctx).apply {
                        hint = getString(R.string.hint_lock_reason)
                    }
                    val container = FrameLayout(ctx).apply {
                        val pad = resources.getDimensionPixelSize(R.dimen.space_lg)
                        setPadding(pad, resources.getDimensionPixelSize(R.dimen.space_sm), pad, 0)
                        addView(input)
                    }
                    val dialog = AlertDialog.Builder(ctx)
                        .setTitle("${getString(R.string.admin_lock_reason_title)} · ${target.fullName}")
                        .setView(container)
                        .setPositiveButton(R.string.admin_btn_lock, null)
                        .setNegativeButton(R.string.action_cancel, null)
                        .create()
                    dialog.setOnShowListener {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                            val reason = input.text?.toString()?.trim().orEmpty()
                            if (reason.isBlank()) {
                                input.error = getString(R.string.err_lock_reason_empty)
                                input.requestFocus()
                                return@setOnClickListener
                            }
                            viewModel.toggleBlockAccount(target.id, reason)
                            dialog.dismiss()
                        }
                    }
                    dialog.show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val RESULT_KEY_ACCOUNT = "ADMIN_ACCOUNT_SELECTED"
        const val KEY_ACCOUNT_ID = "ACCOUNT_ID"
    }
}
