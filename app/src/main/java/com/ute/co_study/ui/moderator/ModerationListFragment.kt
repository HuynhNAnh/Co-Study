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
import androidx.fragment.app.commit
import androidx.fragment.app.setFragmentResult
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentModerationListBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.Role
import com.ute.co_study.ui.adapter.CardItem
import com.ute.co_study.ui.adapter.CardListAdapter
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.util.Locale

class ModerationListFragment : Fragment() {

    private var _binding: FragmentModerationListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var reportAdapter: CardListAdapter

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedReports: List<Report> = emptyList()
    private var dataLoaded: Boolean = false
    private var currentPage: Int = 1
    private var selectedFilterId: Int = R.id.chipReportsAll
    private var filterInitialized: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            selectedFilterId = savedInstanceState.getInt(KEY_FILTER_ID, R.id.chipReportsAll)
            currentPage = savedInstanceState.getInt(KEY_CURRENT_PAGE, 1)
            filterInitialized = true
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModerationListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Chỉ khởi tạo bộ lọc mặc định lần đầu để khi quay lại từ chi tiết không bị reset trang
        if (!filterInitialized) {
            filterInitialized = true
            val argFilterId = arguments?.getInt(ARG_INITIAL_FILTER_ID, 0) ?: 0
            selectedFilterId = when {
                argFilterId != 0 -> argFilterId
                activity is ModeratorActivity && ModeratorSettings.isDefaultOpenFilterEnabled(requireContext()) ->
                    R.id.chipReportsOpen
                else -> R.id.chipReportsAll
            }
        }

        binding.chipGroupReportFilter.check(selectedFilterId)
        binding.btnClearSearchReports.visibleIf(!binding.edtSearchReports.text.isNullOrBlank())
        binding.layoutLoading.visibleIf(!dataLoaded)

        setupRecyclerView()
        setupListeners()
        styleFilterChips()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_FILTER_ID, selectedFilterId)
        outState.putInt(KEY_CURRENT_PAGE, currentPage)
    }

    private fun setupRecyclerView() {
        reportAdapter = CardListAdapter(
            onItemClick = { item ->
                setFragmentResult(
                    ReportDetailFragment.RESULT_KEY_REPORT,
                    Bundle().apply { putLong(ReportDetailFragment.KEY_REPORT_ID, item.id) }
                )
                parentFragmentManager.commit {
                    setReorderingAllowed(true)
                    replace(R.id.fragmentContainer, ReportDetailFragment())
                    addToBackStack(null)
                }
            }
        )
        binding.rvReports.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = reportAdapter
        }
    }

    private fun setupListeners() {
        binding.edtSearchReports.doAfterTextChanged { text ->
            binding.btnClearSearchReports.visibleIf(!text.isNullOrBlank())
            currentPage = 1
            renderReports()
        }
        binding.btnClearSearchReports.setOnClickListener {
            binding.edtSearchReports.text?.clear()
        }
        binding.chipGroupReportFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            val nextFilter = checkedIds.firstOrNull() ?: R.id.chipReportsAll
            if (nextFilter != selectedFilterId) {
                selectedFilterId = nextFilter
                currentPage = 1
            }
            styleFilterChips()
            renderReports()
        }
        binding.btnPrevPage.setOnClickListener {
            if (currentPage > 1) {
                currentPage--
                renderReports()
                binding.rvReports.scrollToPosition(0)
            }
        }
        binding.btnNextPage.setOnClickListener {
            currentPage++
            renderReports()
            binding.rvReports.scrollToPosition(0)
        }
        binding.btnRetryReports.setOnClickListener {
            viewModel.clearModeratorLoadError()
            viewModel.ensureModeratorDemoData()
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            styleFilterChips()
            renderReports()
        }
        viewModel.allReports.observe(viewLifecycleOwner) { reports ->
            cachedReports = reports
            dataLoaded = true
            binding.layoutLoading.visibleIf(false)
            renderReports()
        }
        viewModel.moderatorLoadError.observe(viewLifecycleOwner) { errorMessage ->
            val hasError = !errorMessage.isNullOrBlank()
            binding.layoutErrorBanner.visibleIf(hasError)
            binding.tvErrorBanner.text = errorMessage.orEmpty()
        }
    }

    private fun currentAccentColorRes(): Int {
        val myId = viewModel.currentUserId.value ?: 0L
        val me = cachedAccounts.find { it.id == myId }
        return if (me?.role == Role.ADMIN) R.color.primary_green else R.color.role_moderator
    }

    private fun styleFilterChips() {
        val ctx = requireContext()
        val accentRes = currentAccentColorRes()
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, accentRes))
        val activeFg = ContextCompat.getColor(ctx, R.color.white)
        val idleBg = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_surface))
        val idleStroke = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.border_stroke))
        val idleFg = ContextCompat.getColor(ctx, R.color.text_primary)

        val group = binding.chipGroupReportFilter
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

        binding.btnPrevPage.strokeColor = activeBg
        binding.btnPrevPage.setTextColor(ContextCompat.getColor(ctx, accentRes))
        binding.btnNextPage.strokeColor = activeBg
        binding.btnNextPage.setTextColor(ContextCompat.getColor(ctx, accentRes))
    }

    private fun renderReports() {
        if (!dataLoaded) return

        val newCount = cachedReports.count { it.status == ReportStatus.NEW }
        val inReviewCount = cachedReports.count {
            it.status == ReportStatus.IN_REVIEW ||
                it.status == ReportStatus.NEED_INFO ||
                it.status == ReportStatus.ADMIN_NEED_INFO
        }
        val escalatedCount = cachedReports.count { it.status == ReportStatus.ESCALATED }
        binding.tvKpiNew.text = String.format(Locale.getDefault(), "%d", newCount)
        binding.tvKpiInReview.text = String.format(Locale.getDefault(), "%d", inReviewCount)
        binding.tvKpiEscalated.text = String.format(Locale.getDefault(), "%d", escalatedCount)

        val query = binding.edtSearchReports.trimmedText()
        val filtered = cachedReports.filter { report ->
            val matchesStatus = when (selectedFilterId) {
                R.id.chipReportsOpen -> report.status == ReportStatus.NEW ||
                    report.status == ReportStatus.IN_REVIEW ||
                    report.status == ReportStatus.ADMIN_NEED_INFO
                R.id.chipReportsNeedInfo -> report.status == ReportStatus.NEED_INFO ||
                    report.status == ReportStatus.ADMIN_NEED_INFO
                R.id.chipReportsEscalated -> report.status == ReportStatus.ESCALATED
                R.id.chipReportsClosed -> report.status == ReportStatus.RESOLVED ||
                    report.status == ReportStatus.DISMISSED
                else -> true
            }
            if (!matchesStatus) return@filter false

            val targetName = cachedAccounts.find { it.id == report.targetId }?.fullName.orEmpty()
            val textToSearch = "#${report.id} $targetName ${report.category} ${report.reason} ${report.status.toStatusLabel()}"
            query.isEmpty() || textToSearch.contains(query, ignoreCase = true)
        }

        val totalItems = filtered.size
        val totalPages = ((totalItems + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
        if (currentPage > totalPages) currentPage = totalPages
        if (currentPage < 1) currentPage = 1

        val startIndex = (currentPage - 1) * PAGE_SIZE
        val endIndex = (startIndex + PAGE_SIZE).coerceAtMost(totalItems)
        val pageSlice = if (totalItems > 0) filtered.subList(startIndex, endIndex) else emptyList()

        val accentRes = currentAccentColorRes()
        val items = pageSlice.map { report ->
            val targetName = cachedAccounts.find { it.id == report.targetId }?.fullName ?: "Tài khoản #${report.targetId}"
            val (badgeColor, badgeBg) = when (report.status) {
                ReportStatus.RESOLVED -> R.color.status_success to R.color.status_success_bg
                ReportStatus.DISMISSED -> R.color.text_secondary to R.color.chip_neutral_bg
                ReportStatus.ESCALATED -> R.color.role_admin to R.color.role_admin_light
                ReportStatus.ADMIN_NEED_INFO -> R.color.status_danger to R.color.status_danger_bg
                ReportStatus.NEED_INFO -> R.color.status_warning to R.color.status_warning_bg
                else -> R.color.role_moderator to R.color.role_moderator_light
            }
            CardItem(
                id = report.id,
                title = "Báo cáo #${report.id} · $targetName",
                subtitle = "[${report.category}] ${report.reason}",
                badge = report.status.toStatusLabel(),
                avatarColorRes = accentRes,
                badgeColorRes = badgeColor,
                badgeBgRes = badgeBg
            )
        }

        reportAdapter.submitList(items)
        binding.layoutEmpty.visibleIf(items.isEmpty())

        val showPagination = totalItems > PAGE_SIZE
        binding.layoutPagination.visibleIf(showPagination)
        if (showPagination) {
            binding.tvPageIndicator.text = getString(R.string.page_indicator, currentPage, totalPages, totalItems)
            binding.btnPrevPage.isEnabled = currentPage > 1
            binding.btnPrevPage.alpha = if (currentPage > 1) 1f else 0.45f
            binding.btnNextPage.isEnabled = currentPage < totalPages
            binding.btnNextPage.alpha = if (currentPage < totalPages) 1f else 0.45f
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvReports.adapter = null
        _binding = null
    }

    companion object {
        private const val PAGE_SIZE = 5
        private const val ARG_INITIAL_FILTER_ID = "ARG_INITIAL_FILTER_ID"
        private const val KEY_FILTER_ID = "KEY_FILTER_ID"
        private const val KEY_CURRENT_PAGE = "KEY_CURRENT_PAGE"

        fun newInstance(initialFilterId: Int = 0): ModerationListFragment {
            val fragment = ModerationListFragment()
            if (initialFilterId != 0) {
                fragment.arguments = Bundle().apply {
                    putInt(ARG_INITIAL_FILTER_ID, initialFilterId)
                }
            }
            return fragment
        }
    }
}
