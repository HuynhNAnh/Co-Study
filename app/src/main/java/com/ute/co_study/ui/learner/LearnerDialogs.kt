package com.ute.co_study.ui.learner

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.os.Bundle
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

        val minMinutes = viewModel.systemConfig.value?.minStudyMinutes ?: 15
        val binding = DialogAddSessionBinding.inflate(layoutInflater)
        binding.tilMinutes.hint = getString(R.string.hint_session_minutes_dynamic, minMinutes)
        binding.edtMinutes.setText(maxOf(60, minMinutes).toString())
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

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.dialog_add_session_title)
            .setView(binding.root)
            .setPositiveButton(R.string.action_send, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val subject = binding.edtSubject.trimmedText()
                val minutes = binding.edtMinutes.trimmedText().toIntOrNull() ?: 0
                val place = binding.edtPlace.trimmedText()

                binding.tilSubject.error = null
                binding.tilMinutes.error = null
                binding.tilPlace.error = null

                when {
                    subject.isBlank() -> {
                        binding.tilSubject.error = getString(R.string.err_session_subject)
                        binding.edtSubject.requestFocus()
                    }
                    minutes !in minMinutes..480 -> {
                        binding.tilMinutes.error = getString(R.string.err_session_minutes_dynamic, minMinutes)
                        binding.edtMinutes.requestFocus()
                    }
                    place.isBlank() -> {
                        binding.tilPlace.error = getString(R.string.err_session_place)
                        binding.edtPlace.requestFocus()
                    }
                    selectedTimeMillis <= System.currentTimeMillis() -> {
                        requireContext().toast(getString(R.string.err_session_past_time))
                    }
                    else -> {
                        if (partnerId > 0L) {
                            viewModel.proposeSession(partnerId, subject, selectedTimeMillis, minutes, place)
                        }
                        dialog.dismiss()
                    }
                }
            }
        }
        return dialog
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
        val binding = DialogReviewSessionBinding.inflate(layoutInflater)

        fun updateRatingLabel(stars: Int) {
            val label = when (stars) {
                1 -> "Chưa hài lòng"
                2 -> "Cần cải thiện"
                3 -> "Bình thường"
                4 -> "Hài lòng"
                else -> "Rất hài lòng"
            }
            binding.tvRatingValue.text = getString(R.string.rating_value_format, stars, label)
        }

        updateRatingLabel(5)
        binding.ratingBarSession.setOnRatingBarChangeListener { _, rating, _ ->
            val clamped = rating.toInt().coerceIn(1, 5)
            if (rating < 1f) binding.ratingBarSession.rating = 1f
            updateRatingLabel(clamped)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.dialog_review_title)
            .setView(binding.root)
            .setPositiveButton(R.string.action_save, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val stars = binding.ratingBarSession.rating.toInt().coerceIn(1, 5)
                val comment = binding.edtComment.trimmedText()
                if (comment.isBlank()) {
                    binding.tilComment.error = getString(R.string.err_review_comment)
                    binding.edtComment.requestFocus()
                    return@setOnClickListener
                }
                binding.tilComment.error = null
                if (sessionId > 0L) {
                    viewModel.submitReview(sessionId, stars, comment)
                }
                dialog.dismiss()
            }
        }
        return dialog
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
        val binding = DialogReportUserBinding.inflate(layoutInflater)

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.dialog_report_title)
            .setView(binding.root)
            .setPositiveButton(R.string.action_send, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reason = binding.edtReason.trimmedText()
                if (reason.isBlank()) {
                    binding.tilReason.error = getString(R.string.err_report_reason)
                    binding.edtReason.requestFocus()
                    return@setOnClickListener
                }
                binding.tilReason.error = null
                if (targetId > 0L) {
                    viewModel.createReport(targetId, reason)
                }
                dialog.dismiss()
            }
        }
        return dialog
    }

    companion object {
        private const val ARG_TARGET_ID = "ARG_TARGET_ID"

        fun newInstance(targetId: Long) = ReportUserDialogFragment().apply {
            arguments = bundleOf(ARG_TARGET_ID to targetId)
        }
    }
}
