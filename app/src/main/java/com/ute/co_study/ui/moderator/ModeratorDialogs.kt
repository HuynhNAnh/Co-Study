package com.ute.co_study.ui.moderator

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.DialogModeratorActionBinding
import com.ute.co_study.model.ModerationAction
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class ReportActionDialogFragment : DialogFragment() {

    private val viewModel: CoStudyViewModel by activityViewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val args = requireArguments()
        val reportId = args.getLong(ARG_REPORT_ID, -1L)
        val nextStatus = args.getString(ARG_NEXT_STATUS).orEmpty()
        val titleRes = args.getInt(ARG_TITLE_RES, R.string.action_confirm)
        val initialNote = args.getString(ARG_INITIAL_NOTE).orEmpty()
        val showActionChoices = nextStatus == ReportStatus.RESOLVED

        val binding = DialogModeratorActionBinding.inflate(layoutInflater)
        binding.rgModerationAction.visibleIf(showActionChoices)
        if (initialNote.isNotBlank()) {
            binding.edtDialogNote.setText(initialNote)
            binding.edtDialogNote.setSelection(initialNote.length)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(titleRes)
            .setView(binding.root)
            .setPositiveButton(R.string.action_confirm, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val note = binding.edtDialogNote.trimmedText()
                if (note.isBlank()) {
                    binding.tilDialogNote.error = getString(R.string.err_note_required)
                    binding.edtDialogNote.requestFocus()
                    return@setOnClickListener
                }
                binding.tilDialogNote.error = null
                val chosenAction = if (showActionChoices) {
                    when (binding.rgModerationAction.checkedRadioButtonId) {
                        R.id.rbActionHideContent -> ModerationAction.HIDE_CONTENT
                        R.id.rbActionWarningAndHide -> ModerationAction.WARNING_AND_HIDE
                        else -> ModerationAction.WARNING
                    }
                } else {
                    ModerationAction.NONE
                }
                if (reportId > 0L && nextStatus.isNotEmpty()) {
                    viewModel.handleReport(reportId, nextStatus, note, chosenAction)
                }
                dialog.dismiss()
            }
        }
        return dialog
    }

    companion object {
        private const val ARG_REPORT_ID = "ARG_REPORT_ID"
        private const val ARG_NEXT_STATUS = "ARG_NEXT_STATUS"
        private const val ARG_TITLE_RES = "ARG_TITLE_RES"
        private const val ARG_INITIAL_NOTE = "ARG_INITIAL_NOTE"

        fun newInstance(
            reportId: Long,
            nextStatus: String,
            titleRes: Int,
            initialNote: String = ""
        ): ReportActionDialogFragment {
            val fragment = ReportActionDialogFragment()
            fragment.arguments = Bundle().apply {
                putLong(ARG_REPORT_ID, reportId)
                putString(ARG_NEXT_STATUS, nextStatus)
                putInt(ARG_TITLE_RES, titleRes)
                putString(ARG_INITIAL_NOTE, initialNote)
            }
            return fragment
        }
    }
}
