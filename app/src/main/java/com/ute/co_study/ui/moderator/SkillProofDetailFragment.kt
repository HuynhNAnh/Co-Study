package com.ute.co_study.ui.moderator

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.setFragmentResultListener
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentSkillProofDetailBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.SkillProof
import com.ute.co_study.model.SkillProofStatus
import com.ute.co_study.utils.bindProofImage
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.showFullImageDialog
import com.ute.co_study.utils.toProofStatusLabel
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class SkillProofDetailFragment : Fragment() {

    private var _binding: FragmentSkillProofDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var proofId: Long = -1L
    private var cachedAccounts: List<Account> = emptyList()
    private var cachedProofs: List<SkillProof> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        proofId = savedInstanceState?.getLong(KEY_PROOF_ID, -1L) ?: -1L

        setFragmentResultListener(RESULT_KEY_PROOF) { _, bundle ->
            proofId = bundle.getLong(KEY_PROOF_ID, -1L)
            if (_binding != null) renderProof()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSkillProofDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupListeners()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_PROOF_ID, proofId)
    }

    private fun setupListeners() {
        binding.btnApproveProof.setOnClickListener {
            submitReview(approve = true)
        }
        binding.btnRejectProof.setOnClickListener {
            submitReview(approve = false)
        }
    }

    private fun submitReview(approve: Boolean) {
        val note = binding.edtProofNote.trimmedText()
        if (note.isBlank()) {
            binding.tilProofNote.error = getString(R.string.err_note_required)
            binding.edtProofNote.requestFocus()
            return
        }
        binding.tilProofNote.error = null
        val titleRes = if (approve) R.string.dialog_approve_proof_title else R.string.dialog_reject_proof_title
        val statusLabel = if (approve) SkillProofStatus.APPROVED.toProofStatusLabel() else SkillProofStatus.REJECTED.toProofStatusLabel()

        val needConfirm = ModeratorSettings.isConfirmActionEnabled(requireContext())
        if (needConfirm) {
            requireContext().showConfirmDialog(
                title = getString(titleRes),
                message = getString(R.string.confirm_report_action, statusLabel)
            ) {
                viewModel.reviewSkillProof(proofId, approve, note)
                binding.edtProofNote.text?.clear()
            }
        } else {
            viewModel.reviewSkillProof(proofId, approve, note)
            binding.edtProofNote.text?.clear()
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderProof()
        }
        viewModel.allSkillProofs.observe(viewLifecycleOwner) { proofs ->
            cachedProofs = proofs
            renderProof()
        }
    }

    private fun renderProof() {
        val proof = cachedProofs.find { it.id == proofId } ?: return
        val learner = cachedAccounts.find { it.id == proof.learnerId }
        val learnerName = learner?.fullName ?: "Học viên #${proof.learnerId}"
        val learnerEmail = learner?.email ?: ""
        val ctx = requireContext()

        val headerTitle = getString(R.string.proof_detail_title, proof.id)
        (activity as? ModeratorActivity)?.updateSubScreenHeader(headerTitle, proof.skillName)

        val (statusFg, statusBg) = when (proof.status) {
            SkillProofStatus.APPROVED -> R.color.status_success to R.color.status_success_bg
            SkillProofStatus.REJECTED -> R.color.status_danger to R.color.status_danger_bg
            else -> R.color.role_moderator to R.color.role_moderator_light
        }

        with(binding) {
            tvProofTitle.text = proof.title
            tvProofStatus.text = proof.status.toProofStatusLabel()
            tvProofStatus.setTextColor(ContextCompat.getColor(ctx, statusFg))
            tvProofStatus.background?.mutate()?.setTint(ContextCompat.getColor(ctx, statusBg))

            tvProofSkill.text = getString(R.string.proof_skill_format, proof.skillName)
            tvProofSkill.background?.mutate()?.setTint(ContextCompat.getColor(ctx, R.color.chip_share_bg))
            tvProofLearner.text = getString(R.string.proof_learner_format, learnerName, learnerEmail)
            tvProofTime.text = formatDateTime(proof.createdAt)
            tvProofEvidence.text = proof.evidenceDetail

            val hasPhoto = bindProofImage(imgProofAttachment, proof.attachmentPath)
            layoutProofAttachment.visibleIf(hasPhoto)
            if (hasPhoto) {
                imgProofAttachment.setOnClickListener {
                    ctx.showFullImageDialog(proof.title, proof.attachmentPath)
                }
            }

            val isReviewed = proof.status != SkillProofStatus.PENDING
            tvProofReviewResult.visibleIf(isReviewed && proof.reviewNote.isNotBlank())
            if (isReviewed && proof.reviewNote.isNotBlank()) {
                tvProofReviewResult.text = getString(
                    R.string.proof_review_result_format,
                    proof.reviewedBy.ifBlank { getString(R.string.role_moderator) },
                    proof.reviewNote
                )
            }
            cardProofActions.visibleIf(!isReviewed)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val RESULT_KEY_PROOF = "PROOF_SELECTED"
        const val KEY_PROOF_ID = "PROOF_ID"
    }
}
