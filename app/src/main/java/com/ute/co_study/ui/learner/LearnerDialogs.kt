package com.ute.co_study.ui.learner

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.DialogAddSessionBinding
import com.ute.co_study.databinding.DialogReportUserBinding
import com.ute.co_study.databinding.DialogReviewSessionBinding
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.util.Calendar

class AddSessionDialogFragment : DialogFragment() {

    private val viewModel: CoStudyViewModel by activityViewModels()
    private var selectedTimeMillis: Long = System.currentTimeMillis() + 3_600_000L

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val partnerId = requireArguments().getLong(ARG_PARTNER_ID, -1L)
        selectedTimeMillis = savedInstanceState?.getLong(KEY_TIME) ?: selectedTimeMillis

        val binding = DialogAddSessionBinding.inflate(LayoutInflater.from(requireContext()))
        binding.edtMinutes.setText("60")
        binding.tvSelectedDateTime.text = "Thời gian: ${formatDateTime(selectedTimeMillis)}"

        binding.btnPickDateTime.setOnClickListener {
            val calendar = Calendar.getInstance().apply { timeInMillis = selectedTimeMillis }
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    TimePickerDialog(
                        requireContext(),
                        { _, hour, minute ->
                            calendar.set(Calendar.HOUR_OF_DAY, hour)
                            calendar.set(Calendar.MINUTE, minute)
                            calendar.set(Calendar.SECOND, 0)
                            selectedTimeMillis = calendar.timeInMillis
                            binding.tvSelectedDateTime.text = "Thời gian: ${formatDateTime(selectedTimeMillis)}"
                        },
                        calendar.get(Calendar.HOUR_OF_DAY),
                        calendar.get(Calendar.MINUTE),
                        true
                    ).show()
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        return AlertDialog.Builder(requireContext())
            .setTitle(R.string.dialog_add_session_title)
            .setView(binding.root)
            .setPositiveButton(R.string.action_send) { _, _ ->
                val subject = binding.edtSubject.trimmedText()
                val minutes = binding.edtMinutes.trimmedText().toIntOrNull() ?: 0
                val place = binding.edtPlace.trimmedText()
                if (partnerId > 0L) {
                    viewModel.proposeSession(partnerId, subject, selectedTimeMillis, minutes, place)
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .create()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_TIME, selectedTimeMillis)
    }

    companion object {
        private const val ARG_PARTNER_ID = "ARG_PARTNER_ID"
        private const val KEY_TIME = "KEY_TIME"

        fun newInstance(partnerId: Long) = AddSessionDialogFragment().apply {
            arguments = bundleOf(ARG_PARTNER_ID to partnerId)
        }
    }
}

class ReviewSessionDialogFragment : DialogFragment() {

    private val viewModel: CoStudyViewModel by activityViewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val sessionId = requireArguments().getLong(ARG_SESSION_ID, -1L)
        val binding = DialogReviewSessionBinding.inflate(LayoutInflater.from(requireContext()))

        return AlertDialog.Builder(requireContext())
            .setTitle(R.string.dialog_review_title)
            .setView(binding.root)
            .setPositiveButton(R.string.action_save) { _, _ ->
                val stars = when (binding.rgStars.checkedRadioButtonId) {
                    R.id.rbStar1 -> 1
                    R.id.rbStar2 -> 2
                    R.id.rbStar3 -> 3
                    R.id.rbStar4 -> 4
                    else -> 5
                }
                val comment = binding.edtComment.trimmedText()
                if (comment.isBlank()) {
                    requireContext().toast("Vui lòng nhập nhận xét")
                } else if (sessionId > 0L) {
                    viewModel.submitReview(sessionId, stars, comment)
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .create()
    }

    companion object {
        private const val ARG_SESSION_ID = "ARG_SESSION_ID"

        fun newInstance(sessionId: Long) = ReviewSessionDialogFragment().apply {
            arguments = bundleOf(ARG_SESSION_ID to sessionId)
        }
    }
}

class ReportUserDialogFragment : DialogFragment() {

    private val viewModel: CoStudyViewModel by activityViewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val targetId = requireArguments().getLong(ARG_TARGET_ID, -1L)
        val binding = DialogReportUserBinding.inflate(LayoutInflater.from(requireContext()))

        return AlertDialog.Builder(requireContext())
            .setTitle(R.string.dialog_report_title)
            .setView(binding.root)
            .setPositiveButton(R.string.action_send) { _, _ ->
                val reason = binding.edtReason.trimmedText()
                if (reason.isBlank()) {
                    requireContext().toast("Vui lòng nhập lý do báo cáo")
                } else if (targetId > 0L) {
                    viewModel.createReport(targetId, reason)
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .create()
    }

    companion object {
        private const val ARG_TARGET_ID = "ARG_TARGET_ID"

        fun newInstance(targetId: Long) = ReportUserDialogFragment().apply {
            arguments = bundleOf(ARG_TARGET_ID to targetId)
        }
    }
}
