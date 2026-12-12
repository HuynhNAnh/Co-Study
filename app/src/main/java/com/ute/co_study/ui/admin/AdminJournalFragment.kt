package com.ute.co_study.ui.admin

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentAdminJournalBinding
import com.ute.co_study.model.AuditLog
import com.ute.co_study.ui.adapter.CardItem
import com.ute.co_study.ui.adapter.CardListAdapter
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class AdminJournalFragment : Fragment() {

    private var _binding: FragmentAdminJournalBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var journalAdapter: CardListAdapter
    private var cachedLogs: List<AuditLog> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminJournalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (activity as? AdminActivity)?.updateSubScreenHeader(
            getString(R.string.admin_journal_title),
            getString(R.string.toolbar_admin)
        )

        journalAdapter = CardListAdapter(onItemClick = {})
        binding.rvJournal.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = journalAdapter
        }

        binding.edtSearchJournal.doAfterTextChanged { text ->
            binding.btnClearSearchJournal.visibleIf(!text.isNullOrBlank())
            renderLogs()
        }
        binding.btnClearSearchJournal.setOnClickListener {
            binding.edtSearchJournal.text?.clear()
        }
        binding.chipGroupJournalFilter.setOnCheckedStateChangeListener { _, _ ->
            styleChips()
            renderLogs()
        }

        styleChips()
        viewModel.allAuditLogs.observe(viewLifecycleOwner) { logs ->
            cachedLogs = logs
            renderLogs()
        }
    }

    private fun styleChips() {
        val ctx = requireContext()
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary_green))
        val activeFg = ContextCompat.getColor(ctx, R.color.white)
        val idleBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_surface))
        val idleStroke = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.border_stroke))
        val idleFg = ContextCompat.getColor(ctx, R.color.text_primary)

        val group = binding.chipGroupJournalFilter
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

    private fun renderLogs() {
        val query = binding.edtSearchJournal.trimmedText()
        val filterId = binding.chipGroupJournalFilter.checkedChipId

        val filtered = cachedLogs.filter { log ->
            val matchesCategory = when (filterId) {
                R.id.chipJournalAccount -> log.action.contains("tài khoản", ignoreCase = true) ||
                    log.action.contains("Phân quyền", ignoreCase = true)
                R.id.chipJournalSkill -> log.action.contains("kỹ năng", ignoreCase = true)
                R.id.chipJournalReport -> log.action.contains("báo cáo", ignoreCase = true)
                R.id.chipJournalConfig -> log.action.contains("cấu hình", ignoreCase = true)
                else -> true
            }
            if (!matchesCategory) return@filter false

            val searchable = "${log.action} ${log.targetLabel} ${log.reason} ${log.actorName}"
            query.isEmpty() || searchable.contains(query, ignoreCase = true)
        }

        val items = filtered.map { log ->
            CardItem(
                id = log.id,
                title = "${log.action} · ${log.targetLabel}",
                subtitle = "${log.reason}\n${log.actorName} · ${formatDateTime(log.createdAt)}",
                badge = log.actorName,
                avatarColorRes = R.color.primary_green,
                badgeColorRes = R.color.primary_green,
                badgeBgRes = R.color.primary_light
            )
        }
        journalAdapter.submitList(items)
        binding.tvEmptyJournal.visibleIf(items.isEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvJournal.adapter = null
        _binding = null
    }
}
