package com.ute.co_study.ui.learner

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.activityViewModels
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ute.co_study.R
import com.ute.co_study.databinding.DialogSubmitSkillProofSheetBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.SkillProof
import com.ute.co_study.model.SkillProofStatus
import com.ute.co_study.utils.bindProofImage
import com.ute.co_study.utils.parseSkillTokens
import com.ute.co_study.utils.saveSkillProofImageToInternalStorage
import com.ute.co_study.utils.showFullImageDialog
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.util.Locale

class SubmitSkillProofBottomSheetFragment : BottomSheetDialogFragment() {

    private var _binding: DialogSubmitSkillProofSheetBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private lateinit var skillAdapter: SkillSuggestionAdapter
    private var catalogSkills: List<String> = emptyList()
    private var currentAccount: Account? = null
    private var cachedProofs: List<SkillProof> = emptyList()
    private var attachmentPath: String = ""
    private var prefillApplied: Boolean = false

    private val pickProofImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val userId = viewModel.currentUserId.value ?: 0L
        val savedPath = requireContext().saveSkillProofImageToInternalStorage(userId, uri)
        if (savedPath != null) {
            attachmentPath = savedPath
            renderAttachmentPreview()
            requireContext().toast(getString(R.string.msg_proof_image_selected))
        } else {
            requireContext().toast(getString(R.string.msg_proof_image_error))
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogSubmitSkillProofSheetBinding.inflate(inflater, container, false)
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
        attachmentPath = savedInstanceState?.getString(KEY_ATTACHMENT_PATH).orEmpty()
        prefillApplied = savedInstanceState?.getBoolean(KEY_PREFILL_APPLIED, false) ?: false

        setupSkillDropdown()
        setupListeners()
        applyPrefillIfNeeded()
        renderAttachmentPreview()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_ATTACHMENT_PATH, attachmentPath)
        outState.putBoolean(KEY_PREFILL_APPLIED, prefillApplied)
    }

    private fun setupSkillDropdown() {
        skillAdapter = SkillSuggestionAdapter(requireContext())
        binding.actvProofSkill.setAdapter(skillAdapter)
        binding.actvProofSkill.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus && binding.actvProofSkill.text.isNullOrBlank()) {
                skillAdapter.resetFilter()
            }
        }
    }

    private fun setupListeners() {
        with(binding) {
            btnPickProofImage.setOnClickListener {
                pickProofImageLauncher.launch("image/*")
            }
            btnRemoveProofImage.setOnClickListener {
                attachmentPath = ""
                renderAttachmentPreview()
            }
            imgProofPreview.setOnClickListener {
                if (attachmentPath.isNotBlank()) {
                    requireContext().showFullImageDialog(
                        getString(R.string.proof_attachment_label),
                        attachmentPath
                    )
                }
            }
            btnCancelProof.setOnClickListener {
                dismiss()
            }
            btnSubmitProof.setOnClickListener {
                submitProof()
            }
        }
    }

    private fun applyPrefillIfNeeded() {
        if (prefillApplied) return
        val presetSkill = arguments?.getString(ARG_PRESET_SKILL).orEmpty().trim()
        if (presetSkill.isNotEmpty()) {
            binding.actvProofSkill.setText(presetSkill, false)
        }
        prefillApplied = true
    }

    private fun observeViewModel() {
        val myId = viewModel.currentUserId.value ?: 0L
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            currentAccount = accounts.find { it.id == myId }
            refreshEligibleSkills()
        }
        viewModel.allSkills.observe(viewLifecycleOwner) { skills ->
            catalogSkills = skills.map { it.name }.distinctBy { it.lowercase(Locale.getDefault()) }
            refreshEligibleSkills()
        }
        viewModel.allSkillProofs.observe(viewLifecycleOwner) { proofs ->
            cachedProofs = proofs.filter { it.learnerId == myId }
            refreshEligibleSkills()
        }
    }

    private fun refreshEligibleSkills() {
        val approved = parseSkillTokens(currentAccount?.shareSkills.orEmpty())
        val pending = cachedProofs
            .filter { it.status == SkillProofStatus.PENDING }
            .map { it.skillName.trim() }
        val eligible = catalogSkills.filter { candidate ->
            approved.none { it.equals(candidate, ignoreCase = true) } &&
                pending.none { it.equals(candidate, ignoreCase = true) }
        }
        skillAdapter.updateAvailableSkills(eligible)
    }

    private fun renderAttachmentPreview() {
        val hasImage = bindProofImage(binding.imgProofPreview, attachmentPath)
        binding.tvProofPreviewHint.visibleIf(hasImage)
        binding.btnRemoveProofImage.visibleIf(hasImage)
        binding.btnPickProofImage.text = getString(
            if (hasImage) R.string.btn_change_proof_image else R.string.btn_pick_proof_image
        )
    }

    private fun submitProof() {
        val skill = binding.actvProofSkill.trimmedText()
        val title = binding.edtProofTitle.trimmedText()
        val evidence = binding.edtProofEvidence.trimmedText()

        var valid = true
        if (skill.isBlank()) {
            binding.tilProofSkill.error = getString(R.string.err_proof_skill_empty)
            valid = false
        } else {
            binding.tilProofSkill.error = null
        }

        if (title.isBlank()) {
            binding.tilProofTitle.error = getString(R.string.err_proof_title_empty)
            valid = false
        } else {
            binding.tilProofTitle.error = null
        }

        if (evidence.isBlank() && attachmentPath.isBlank()) {
            binding.tilProofEvidence.error = getString(R.string.err_proof_evidence_empty)
            valid = false
        } else {
            binding.tilProofEvidence.error = null
        }

        if (!valid) return

        val canonical = catalogSkills.firstOrNull { it.equals(skill, ignoreCase = true) } ?: skill
        viewModel.submitSkillProof(
            skillName = canonical,
            title = title,
            evidenceDetail = evidence,
            attachmentPath = attachmentPath
        )
        dismiss()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "SubmitSkillProofBottomSheet"
        private const val ARG_PRESET_SKILL = "ARG_PRESET_SKILL"
        private const val KEY_ATTACHMENT_PATH = "KEY_ATTACHMENT_PATH"
        private const val KEY_PREFILL_APPLIED = "KEY_PREFILL_APPLIED"

        fun newInstance(presetSkill: String? = null): SubmitSkillProofBottomSheetFragment {
            return SubmitSkillProofBottomSheetFragment().apply {
                if (!presetSkill.isNullOrBlank()) {
                    arguments = Bundle().apply {
                        putString(ARG_PRESET_SKILL, presetSkill)
                    }
                }
            }
        }
    }
}
