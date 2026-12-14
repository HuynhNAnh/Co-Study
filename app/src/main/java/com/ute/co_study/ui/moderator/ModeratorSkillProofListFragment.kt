package com.ute.co_study.ui.moderator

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
import com.ute.co_study.databinding.FragmentModeratorSkillProofListBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.SkillProof
import com.ute.co_study.model.SkillProofStatus
import com.ute.co_study.ui.adapter.CardItem
import com.ute.co_study.ui.adapter.CardListAdapter
import com.ute.co_study.utils.toProofStatusLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.util.Locale

class ModeratorSkillProofListFragment : Fragment() {

    private var _binding: FragmentModeratorSkillProofListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var proofAdapter: CardListAdapter

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedProofs: List<SkillProof> = emptyList()
    private var dataLoaded: Boolean = false
    private var selectedFilterId: Int = R.id.chipProofsAll
    private var currentPage: Int = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            selectedFilterId = savedInstanceState.getInt(KEY_FILTER_ID, R.id.chipProofsAll)
            currentPage = savedInstanceState.getInt(KEY_PAGE, 1)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModeratorSkillProofListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.chipGroupProofFilter.check(selectedFilterId)
        binding.btnClearSearchProofs.visibleIf(!binding.edtSearchProofs.text.isNullOrBlank())
        binding.layoutProofLoading.visibleIf(!dataLoaded)

        setupRecyclerView()
        setupListeners()
        styleFilterChips()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_FILTER_ID, selectedFilterId)
        outState.putInt(KEY_PAGE, currentPage)
    }

    private fun setupRecyclerView() {
        proofAdapter = CardListAdapter(
            onItemClick = { item ->
                (activity as? ModeratorActivity)?.openSkillProofDetail(item.id)
            }
        )
        binding.rvSkillProofs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = proofAdapter
        }
    }

    private fun setupListeners() {
        binding.edtSearchProofs.doAfterTextChanged { text ->
            binding.btnClearSearchProofs.visibleIf(!text.isNullOrBlank())
            currentPage = 1
            renderProofs()
        }
        binding.btnClearSearchProofs.setOnClickListener {
            binding.edtSearchProofs.text?.clear()
        }
        binding.chipGroupProofFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            val nextFilter = checkedIds.firstOrNull() ?: R.id.chipProofsAll
            if (nextFilter != selectedFilterId) {
                selectedFilterId = nextFilter
                currentPage = 1
            }
            styleFilterChips()
            renderProofs()
        }
        binding.btnProofPrevPage.setOnClickListener {
            if (currentPage > 1) {
                currentPage--
                renderProofs()
                binding.rvSkillProofs.scrollToPosition(0)
            }
        }
        binding.btnProofNextPage.setOnClickListener {
            currentPage++
            renderProofs()
            binding.rvSkillProofs.scrollToPosition(0)
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderProofs()
        }
        viewModel.allSkillProofs.observe(viewLifecycleOwner) { proofs ->
            cachedProofs = proofs
            dataLoaded = true
            binding.layoutProofLoading.visibleIf(false)
            renderProofs()
        }
    }

    private fun styleFilterChips() {
        val ctx = requireContext()
        val accentColor = ContextCompat.getColor(ctx, R.color.role_moderator)
        val activeBg = ColorStateList.valueOf(accentColor)
        val activeFg = ContextCompat.getColor(ctx, R.color.white)
        val idleBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_surface))
        val idleStroke = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.border_stroke))
        val idleFg = ContextCompat.getColor(ctx, R.color.text_primary)

        val group = binding.chipGroupProofFilter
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

        binding.btnProofPrevPage.strokeColor = activeBg
        binding.btnProofPrevPage.setTextColor(accentColor)
        binding.btnProofNextPage.strokeColor = activeBg
        binding.btnProofNextPage.setTextColor(accentColor)
    }

    private fun renderProofs() {
        if (!dataLoaded) return

        val pendingCount = cachedProofs.count { it.status == SkillProofStatus.PENDING }
        val approvedCount = cachedProofs.count { it.status == SkillProofStatus.APPROVED }
        val rejectedCount = cachedProofs.count { it.status == SkillProofStatus.REJECTED }
        binding.tvProofKpiPending.text = String.format(Locale.getDefault(), "%d", pendingCount)
        binding.tvProofKpiApproved.text = String.format(Locale.getDefault(), "%d", approvedCount)
        binding.tvProofKpiRejected.text = String.format(Locale.getDefault(), "%d", rejectedCount)

        val query = binding.edtSearchProofs.trimmedText()
        val filtered = cachedProofs.filter { proof ->
            val matchesStatus = when (selectedFilterId) {
                R.id.chipProofsPending -> proof.status == SkillProofStatus.PENDING
                R.id.chipProofsApproved -> proof.status == SkillProofStatus.APPROVED
                R.id.chipProofsRejected -> proof.status == SkillProofStatus.REJECTED
                else -> true
            }
            if (!matchesStatus) return@filter false

            val learnerName = cachedAccounts.find { it.id == proof.learnerId }?.fullName.orEmpty()
            val searchable = "$learnerName ${proof.skillName} ${proof.title} ${proof.status.toProofStatusLabel()}"
            query.isEmpty() || searchable.contains(query, ignoreCase = true)
        }

        val totalItems = filtered.size
        val totalPages = ((totalItems + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
        if (currentPage > totalPages) currentPage = totalPages
        if (currentPage < 1) currentPage = 1

        val startIndex = (currentPage - 1) * PAGE_SIZE
        val endIndex = (startIndex + PAGE_SIZE).coerceAtMost(totalItems)
        val pageSlice = if (totalItems > 0) filtered.subList(startIndex, endIndex) else emptyList()

        val items = pageSlice.map { proof ->
            val learnerName = cachedAccounts.find { it.id == proof.learnerId }?.fullName ?: "Học viên #${proof.learnerId}"
            val (badgeColor, badgeBg) = when (proof.status) {
                SkillProofStatus.APPROVED -> R.color.status_success to R.color.status_success_bg
                SkillProofStatus.REJECTED -> R.color.status_danger to R.color.status_danger_bg
                else -> R.color.role_moderator to R.color.role_moderator_light
            }
            CardItem(
                id = proof.id,
                title = "${proof.skillName} · $learnerName",
                subtitle = if (proof.attachmentPath.isNotBlank()) {
                    getString(R.string.proof_has_attachment_tag, proof.title)
                } else {
                    proof.title
                },
                badge = proof.status.toProofStatusLabel(),
                avatarColorRes = R.color.role_moderator,
                badgeColorRes = badgeColor,
                badgeBgRes = badgeBg
            )
        }

        proofAdapter.submitList(items)
        binding.layoutProofEmpty.visibleIf(items.isEmpty())

        val showPagination = totalItems > PAGE_SIZE
        binding.layoutProofPagination.visibleIf(showPagination)
        if (showPagination) {
            binding.tvProofPageIndicator.text = getString(R.string.page_indicator, currentPage, totalPages, totalItems)
            binding.btnProofPrevPage.isEnabled = currentPage > 1
            binding.btnProofPrevPage.alpha = if (currentPage > 1) 1f else 0.45f
            binding.btnProofNextPage.isEnabled = currentPage < totalPages
            binding.btnProofNextPage.alpha = if (currentPage < totalPages) 1f else 0.45f
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvSkillProofs.adapter = null
        _binding = null
    }

    companion object {
        private const val PAGE_SIZE = 5
        private const val KEY_FILTER_ID = "KEY_FILTER_ID"
        private const val KEY_PAGE = "KEY_PAGE"
    }
}
