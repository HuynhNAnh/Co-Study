package com.ute.co_study.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentAdminAccountsBinding
import com.ute.co_study.model.Account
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

        accountAdapter = AdminAccountAdapter { account ->
            requireContext().showConfirmDialog(
                title = getString(R.string.action_confirm),
                message = getString(R.string.confirm_toggle_block, account.fullName)
            ) {
                viewModel.toggleBlockAccount(account.id)
            }
        }

        binding.rvAccounts.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = accountAdapter
        }

        binding.edtSearchAccounts.doAfterTextChanged { renderAccounts() }

        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderAccounts()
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
        val rows = cachedAccounts.filter { account ->
            val searchable = "${account.fullName} ${account.email} ${account.role.toRoleLabel()}"
            query.isEmpty() || searchable.contains(query, ignoreCase = true)
        }.map { account ->
            AccountRow(account = account, isSelf = account.id == myId)
        }

        accountAdapter.submitList(rows)
        binding.tvEmptyAccounts.visibleIf(rows.isEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvAccounts.adapter = null
        _binding = null
    }
}
