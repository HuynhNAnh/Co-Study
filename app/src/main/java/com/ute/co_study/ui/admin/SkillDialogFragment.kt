package com.ute.co_study.ui.admin

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.DialogSkillBinding
import com.ute.co_study.model.Skill
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.viewmodel.CoStudyViewModel

class SkillDialogFragment : DialogFragment() {

    private val viewModel: CoStudyViewModel by activityViewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val skillId = arguments?.getLong(ARG_SKILL_ID, 0L) ?: 0L
        val currentName = arguments?.getString(ARG_SKILL_NAME).orEmpty()
        val isEdit = skillId > 0L

        val binding = DialogSkillBinding.inflate(LayoutInflater.from(requireContext()))
        binding.edtSkillName.setText(currentName)

        val titleRes = if (isEdit) R.string.dialog_edit_skill_title else R.string.dialog_add_skill_title

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(titleRes)
            .setView(binding.root)
            .setPositiveButton(R.string.action_save, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val newName = binding.edtSkillName.trimmedText()
                if (newName.isBlank()) {
                    binding.tilSkillName.error = getString(R.string.err_skill_empty)
                    binding.edtSkillName.requestFocus()
                    return@setOnClickListener
                }
                binding.tilSkillName.error = null
                if (isEdit) {
                    viewModel.updateSkill(Skill(id = skillId, name = currentName), newName)
                } else {
                    viewModel.addSkill(newName)
                }
                dialog.dismiss()
            }
        }
        return dialog
    }

    companion object {
        private const val ARG_SKILL_ID = "ARG_SKILL_ID"
        private const val ARG_SKILL_NAME = "ARG_SKILL_NAME"

        fun newInstance(skillId: Long = 0L, currentName: String = "") = SkillDialogFragment().apply {
            arguments = bundleOf(
                ARG_SKILL_ID to skillId,
                ARG_SKILL_NAME to currentName
            )
        }
    }
}
