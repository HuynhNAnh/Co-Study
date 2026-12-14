package com.ute.co_study.ui.learner

import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.Filter
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.ute.co_study.R
import com.ute.co_study.databinding.DialogEditProfileSheetBinding
import com.ute.co_study.model.SkillProofStatus
import com.ute.co_study.utils.parseSkillTokens
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.text.Normalizer
import java.util.Locale

class EditProfileBottomSheetFragment : BottomSheetDialogFragment() {

    private var _binding: DialogEditProfileSheetBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var formInitialized: Boolean = false
    private var currentAvatarPath: String = ""
    private var catalogSkills: List<String> = emptyList()

    private val selectedShareSkills = mutableListOf<String>()
    private val pendingProofSkills = mutableListOf<String>()
    private val selectedLearnSkills = mutableListOf<String>()

    private lateinit var learnAdapter: SkillSuggestionAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogEditProfileSheetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onStart() {
        super.onStart()
        val sheetDialog = dialog as? BottomSheetDialog ?: return
        val bottomSheet = sheetDialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bottomSheet?.let {
            val behavior = BottomSheetBehavior.from(it)
            behavior.skipCollapsed = true
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        formInitialized = savedInstanceState?.getBoolean(KEY_FORM_INIT, false) ?: false
        savedInstanceState?.getStringArrayList(KEY_SHARE_SKILLS)?.let {
            selectedShareSkills.clear()
            selectedShareSkills.addAll(it)
        }
        savedInstanceState?.getStringArrayList(KEY_LEARN_SKILLS)?.let {
            selectedLearnSkills.clear()
            selectedLearnSkills.addAll(it)
        }

        setupSkillComboBoxes()
        setupButtons()
        renderAllSelectedSkillChips()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_FORM_INIT, formInitialized)
        outState.putStringArrayList(KEY_SHARE_SKILLS, ArrayList(selectedShareSkills))
        outState.putStringArrayList(KEY_LEARN_SKILLS, ArrayList(selectedLearnSkills))
    }

    private fun setupSkillComboBoxes() {
        learnAdapter = SkillSuggestionAdapter(requireContext())
        configureComboBox(
            autoComplete = binding.actvLearnSkills,
            adapter = learnAdapter,
            targetList = selectedLearnSkills
        )
    }

    private fun configureComboBox(
        autoComplete: MaterialAutoCompleteTextView,
        adapter: SkillSuggestionAdapter,
        targetList: MutableList<String>
    ) {
        autoComplete.setAdapter(adapter)

        autoComplete.setOnItemClickListener { _, _, position, _ ->
            val picked = adapter.getItem(position).orEmpty()
            addSkillToList(picked, targetList)
            autoComplete.setText("", false)
            refreshDropdownAdapters()
            renderAllSelectedSkillChips()
        }

        autoComplete.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                val typed = autoComplete.trimmedText()
                if (typed.isNotEmpty()) {
                    parseSkillTokens(typed).forEach { token ->
                        addSkillToList(resolveCanonicalSkillName(token), targetList)
                    }
                    autoComplete.setText("", false)
                    autoComplete.dismissDropDown()
                    refreshDropdownAdapters()
                    renderAllSelectedSkillChips()
                }
                true
            } else {
                false
            }
        }

        autoComplete.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus && autoComplete.text.isNullOrBlank()) {
                adapter.resetFilter()
            }
        }
    }

    private fun setupButtons() {
        binding.btnRequestSkillProof.setOnClickListener {
            val hostManager = parentFragmentManager
            dismiss()
            if (hostManager.findFragmentByTag(SubmitSkillProofBottomSheetFragment.TAG) == null) {
                SubmitSkillProofBottomSheetFragment.newInstance()
                    .show(hostManager, SubmitSkillProofBottomSheetFragment.TAG)
            }
        }
        binding.btnCancelEdit.setOnClickListener {
            dismiss()
        }
        binding.btnSaveProfile.setOnClickListener {
            val fullName = binding.edtFullName.trimmedText()
            if (fullName.isBlank()) {
                binding.tilFullName.error = getString(R.string.err_name_empty)
                binding.edtFullName.requestFocus()
                return@setOnClickListener
            }
            binding.tilFullName.error = null

            // Nếu người dùng đang gõ dở kỹ năng muốn học trong combo box mà bấm Lưu luôn thì tự gom vào danh sách
            parseSkillTokens(binding.actvLearnSkills.trimmedText()).forEach { token ->
                addSkillToList(resolveCanonicalSkillName(token), selectedLearnSkills)
            }

            viewModel.updateProfile(
                fullName = fullName,
                bio = binding.edtBio.trimmedText(),
                shareSkills = selectedShareSkills.joinToString(", "),
                learnSkills = selectedLearnSkills.joinToString(", "),
                avatarPath = currentAvatarPath
            )
            dismiss()
        }
    }

    private fun observeViewModel() {
        val myId = viewModel.currentUserId.value ?: 0L
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            val me = accounts.find { it.id == myId } ?: return@observe
            currentAvatarPath = me.avatarPath
            if (!formInitialized) {
                formInitialized = true
                binding.edtFullName.setText(me.fullName)
                binding.edtBio.setText(me.bio)

                selectedShareSkills.clear()
                selectedShareSkills.addAll(parseSkillTokens(me.shareSkills))

                selectedLearnSkills.clear()
                selectedLearnSkills.addAll(parseSkillTokens(me.learnSkills))

                renderAllSelectedSkillChips()
                refreshDropdownAdapters()
            }
        }

        viewModel.allSkills.observe(viewLifecycleOwner) { skills ->
            catalogSkills = skills.map { it.name }.distinctBy { it.lowercase(Locale.getDefault()) }
            refreshDropdownAdapters()
        }

        viewModel.allSkillProofs.observe(viewLifecycleOwner) { proofs ->
            pendingProofSkills.clear()
            pendingProofSkills.addAll(
                proofs.filter { it.learnerId == myId && it.status == SkillProofStatus.PENDING }
                    .map { it.skillName.trim() }
                    .filter { it.isNotEmpty() }
                    .distinctBy { it.lowercase(Locale.getDefault()) }
            )
            renderPendingShareSkillChips()
        }
    }

    private fun resolveCanonicalSkillName(input: String): String {
        val clean = input.trim()
        return catalogSkills.firstOrNull { it.equals(clean, ignoreCase = true) } ?: clean
    }

    private fun addSkillToList(skillName: String, targetList: MutableList<String>) {
        val clean = skillName.trim()
        if (clean.isEmpty()) return
        val exists = targetList.any { it.equals(clean, ignoreCase = true) }
        if (!exists) {
            targetList.add(clean)
        }
    }

    private fun refreshDropdownAdapters() {
        val remainingLearn = catalogSkills.filter { candidate ->
            selectedLearnSkills.none { it.equals(candidate, ignoreCase = true) }
        }
        learnAdapter.updateAvailableSkills(remainingLearn)
    }

    private fun renderAllSelectedSkillChips() {
        renderSelectedChips(
            chipGroup = binding.cgSelectedShareSkills,
            emptyView = binding.tvEmptyShareSkills,
            skills = selectedShareSkills,
            bgColorRes = R.color.chip_share_bg,
            textColorRes = R.color.chip_share_text
        )
        renderPendingShareSkillChips()
        renderSelectedChips(
            chipGroup = binding.cgSelectedLearnSkills,
            emptyView = binding.tvEmptyLearnSkills,
            skills = selectedLearnSkills,
            bgColorRes = R.color.chip_learn_bg,
            textColorRes = R.color.chip_learn_text
        )
    }

    private fun renderPendingShareSkillChips() {
        val ctx = requireContext()
        val group = binding.cgPendingShareSkills
        group.removeAllViews()
        val hasPending = pendingProofSkills.isNotEmpty()
        binding.tvPendingShareSkillsLabel.visibleIf(hasPending)
        group.visibleIf(hasPending)
        if (!hasPending) return

        val bgColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.role_moderator_light))
        val textColor = ContextCompat.getColor(ctx, R.color.role_moderator)
        pendingProofSkills.forEach { skillName ->
            group.addView(
                Chip(ctx).apply {
                    text = getString(R.string.chip_pending_skill_format, skillName)
                    isCheckable = false
                    isClickable = false
                    setEnsureMinTouchTargetSize(false)
                    chipCornerRadius = resources.getDimension(R.dimen.radius_pill)
                    chipBackgroundColor = bgColor
                    setTextColor(textColor)
                    chipStrokeWidth = 0f
                    textSize = 11.5f
                }
            )
        }
    }

    private fun renderSelectedChips(
        chipGroup: ChipGroup,
        emptyView: View,
        skills: MutableList<String>,
        bgColorRes: Int,
        textColorRes: Int
    ) {
        val ctx = requireContext()
        chipGroup.removeAllViews()
        chipGroup.visibleIf(skills.isNotEmpty())
        emptyView.visibleIf(skills.isEmpty())

        val bgColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, bgColorRes))
        val textColor = ContextCompat.getColor(ctx, textColorRes)

        skills.forEach { skillName ->
            val chip = Chip(ctx).apply {
                text = skillName
                isCheckable = false
                isClickable = false
                isCloseIconVisible = true
                setEnsureMinTouchTargetSize(false)
                chipCornerRadius = resources.getDimension(R.dimen.radius_pill)
                chipBackgroundColor = bgColor
                setTextColor(textColor)
                closeIconTint = ColorStateList.valueOf(textColor)
                chipStrokeWidth = 0f
                textSize = 12f
                setOnCloseIconClickListener {
                    skills.removeAll { it.equals(skillName, ignoreCase = true) }
                    renderAllSelectedSkillChips()
                    refreshDropdownAdapters()
                }
            }
            chipGroup.addView(chip)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "EditProfileBottomSheet"
        private const val KEY_FORM_INIT = "KEY_FORM_INIT"
        private const val KEY_SHARE_SKILLS = "KEY_SHARE_SKILLS"
        private const val KEY_LEARN_SKILLS = "KEY_LEARN_SKILLS"
    }
}

/**
 * Adapter gợi ý cho ComboBox: hỗ trợ tìm kiếm chứa chuỗi (substring) và bỏ dấu tiếng Việt
 * để gõ "tieng anh" vẫn hiện "Tiếng Anh", "thiet ke" vẫn hiện "Thiết kế UI".
 */
internal class SkillSuggestionAdapter(
    context: Context
) : ArrayAdapter<String>(context, android.R.layout.simple_dropdown_item_1line, mutableListOf()) {

    private val availableItems = mutableListOf<String>()
    private val filteredItems = mutableListOf<String>()

    fun updateAvailableSkills(skills: List<String>) {
        availableItems.clear()
        availableItems.addAll(skills)
        filteredItems.clear()
        filteredItems.addAll(skills)
        notifyDataSetChanged()
    }

    fun resetFilter() {
        filteredItems.clear()
        filteredItems.addAll(availableItems)
        notifyDataSetChanged()
    }

    override fun getCount(): Int = filteredItems.size

    override fun getItem(position: Int): String? = filteredItems.getOrNull(position)

    override fun getFilter(): Filter = object : Filter() {
        override fun performFiltering(constraint: CharSequence?): FilterResults {
            val query = normalize(constraint?.toString().orEmpty())
            val matches = if (query.isEmpty()) {
                availableItems.toList()
            } else {
                availableItems.filter { normalize(it).contains(query) }
            }
            return FilterResults().apply {
                values = matches
                count = matches.size
            }
        }

        @Suppress("UNCHECKED_CAST")
        override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
            filteredItems.clear()
            val next = results?.values as? List<String>
            if (next != null) {
                filteredItems.addAll(next)
            }
            notifyDataSetChanged()
        }
    }

    private fun normalize(raw: String): String {
        val nfd = Normalizer.normalize(raw.trim().lowercase(Locale.getDefault()), Normalizer.Form.NFD)
        return DIACRITIC_REGEX.replace(nfd, "").replace('đ', 'd')
    }

    companion object {
        private val DIACRITIC_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    }
}
