package com.ute.co_study.ui.admin

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentAdminAccountsBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Role
import com.ute.co_study.ui.adapter.AccountRow
import com.ute.co_study.ui.adapter.AdminAccountAdapter
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toRoleLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class AdminAccountsFragment : Fragment() {

    private var _binding: FragmentAdminAccountsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var accountAdapter: AdminAccountAdapter

    private var cachedAccounts: List<Account> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminAccountsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        accountAdapter = AdminAccountAdapter(
            onToggleBlock = { account ->
                if (account.blocked) {
                    requireContext().showConfirmDialog(
                        title = getString(R.string.action_confirm),
                        message = getString(R.string.confirm_toggle_block, account.fullName)
                    ) {
                        viewModel.toggleBlockAccount(account.id, "Mở khóa tài khoản")
                    }
                } else {
                    promptLockReason(account)
                }
            },
            onItemClick = { account ->
                (activity as? AdminActivity)?.openAccountDetail(account.id)
            }
        )

        binding.rvAccounts.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = accountAdapter
        }

        binding.edtSearchAccounts.doAfterTextChanged { text ->
            binding.btnClearSearch.visibleIf(!text.isNullOrBlank())
            renderAccounts()
        }
        binding.btnClearSearch.setOnClickListener {
            binding.edtSearchAccounts.text?.clear()
        }
        binding.chipGroupAccountFilter.setOnCheckedStateChangeListener { _, _ ->
            styleFilterChips()
            renderAccounts()
        }

        styleFilterChips()
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderAccounts()
        }
    }

    private fun styleFilterChips() {
        val ctx = requireContext()
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary_green))
        val activeFg = ContextCompat.getColor(ctx, R.color.white)
        val idleBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_surface))
        val idleStroke = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.border_stroke))
        val idleFg = ContextCompat.getColor(ctx, R.color.text_primary)

        val group = binding.chipGroupAccountFilter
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

    private fun renderAccounts() {
        val myId = viewModel.currentUserId.value ?: 0L
        val totalCount = cachedAccounts.size
        val blockedCount = cachedAccounts.count { it.blocked }
        val activeCount = totalCount - blockedCount

        binding.tvKpiTotal.text = totalCount.toString()
        binding.tvKpiActive.text = activeCount.toString()
        binding.tvKpiBlocked.text = blockedCount.toString()

        val query = binding.edtSearchAccounts.trimmedText()
        val filterId = binding.chipGroupAccountFilter.checkedChipId

        val rows = cachedAccounts.filter { account ->
            val matchesFilter = when (filterId) {
                R.id.chipAccountsLearners -> account.role == Role.LEARNER
                R.id.chipAccountsModerators -> account.role == Role.MODERATOR
                R.id.chipAccountsBlocked -> account.blocked
                else -> true
            }
            if (!matchesFilter) return@filter false

            val searchable = "${account.fullName} ${account.email} ${account.role.toRoleLabel()}"
            query.isEmpty() || searchable.contains(query, ignoreCase = true)
        }.map { account ->
            AccountRow(account = account, isSelf = account.id == myId)
        }

        accountAdapter.submitList(rows)
        binding.tvEmptyAccounts.visibleIf(rows.isEmpty())
    }

    private fun promptLockReason(account: Account) {
        val ctx = requireContext()
        val input = EditText(ctx).apply {
            hint = getString(R.string.hint_lock_reason)
        }
        val container = FrameLayout(ctx).apply {
            val pad = resources.getDimensionPixelSize(R.dimen.space_lg)
            setPadding(pad, resources.getDimensionPixelSize(R.dimen.space_sm), pad, 0)
            addView(input)
        }
        val dialog = AlertDialog.Builder(ctx)
            .setTitle("${getString(R.string.admin_lock_reason_title)} · ${account.fullName}")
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
                viewModel.toggleBlockAccount(account.id, reason)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvAccounts.adapter = null
        _binding = null
    }
}
