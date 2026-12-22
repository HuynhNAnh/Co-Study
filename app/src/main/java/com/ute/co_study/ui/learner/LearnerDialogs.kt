package com.ute.co_study.ui.learner

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Filter
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.DialogAddSessionBinding
import com.ute.co_study.databinding.DialogAppealLockBinding
import com.ute.co_study.databinding.DialogReportUserBinding
import com.ute.co_study.databinding.DialogReviewSessionBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.parseSkillTokens
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.util.Calendar

class AddSessionDialogFragment : DialogFragment() {

    private val viewModel: CoStudyViewModel by activityViewModels()
    private var selectedTimeMillis: Long = System.currentTimeMillis() + 3_600_000L
    private var selectedPartnerId: Long = -1L

    private data class PartnerOption(
        val id: Long,
        val label: String
    ) {
        override fun toString(): String = label
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val fixedPartnerId = arguments?.getLong(ARG_PARTNER_ID, -1L) ?: -1L
        val initialTimeArg = arguments?.getLong(ARG_INITIAL_TIME, -1L) ?: -1L
        selectedTimeMillis = savedInstanceState?.getLong(KEY_TIME)
            ?: initialTimeArg.takeIf { it > System.currentTimeMillis() }
            ?: (System.currentTimeMillis() + 3_600_000L)
        selectedPartnerId = savedInstanceState?.getLong(KEY_PARTNER_ID, fixedPartnerId) ?: fixedPartnerId

        val minMinutes = viewModel.systemConfig.value?.minStudyMinutes ?: 15
        val binding = DialogAddSessionBinding.inflate(layoutInflater)
        binding.tilMinutes.hint = getString(R.string.hint_session_minutes_dynamic, minMinutes)
        binding.edtMinutes.setText(maxOf(60, minMinutes).toString())
        binding.tvSelectedDateTime.text = "Thời gian: ${formatDateTime(selectedTimeMillis)}"

        var partnerOptions: List<PartnerOption> = emptyList()
        var lastRenderedOptions: List<PartnerOption>? = null

        fun buildConnectedPartnerOptions(
            accounts: List<Account>,
            connections: List<Connection>
        ): List<PartnerOption> {
            val myId = viewModel.currentUserId.value ?: 0L
            val acceptedIds = connections
                .filter {
                    it.status == ConnectionStatus.ACCEPTED &&
                        (it.senderId == myId || it.recipientId == myId)
                }
                .map { if (it.senderId == myId) it.recipientId else it.senderId }
                .distinct()

            val partners = acceptedIds
                .mapNotNull { id -> accounts.find { it.id == id && !it.blocked } }
                .sortedBy { it.fullName.lowercase() }

            val nameCounts = partners.groupingBy { it.fullName.trim().lowercase() }.eachCount()
            return partners.map { partner ->
                val hasDuplicateName = (nameCounts[partner.fullName.trim().lowercase()] ?: 0) > 1
                val firstSkill = parseSkillTokens(partner.shareSkills).firstOrNull()
                val label = when {
                    hasDuplicateName -> "${partner.fullName} (${partner.email})"
                    !firstSkill.isNullOrBlank() -> "${partner.fullName} · $firstSkill"
                    else -> partner.fullName
                }
                PartnerOption(id = partner.id, label = label)
            }
        }

        fun bindPartnerSection(
            accounts: List<Account>,
            connections: List<Connection>
        ) {
            if (fixedPartnerId > 0L) {
                binding.tilPartner.visibleIf(false)
                val partnerName = accounts.find { it.id == fixedPartnerId }?.fullName
                binding.tvFixedPartner.visibleIf(!partnerName.isNullOrBlank())
                if (!partnerName.isNullOrBlank()) {
                    binding.tvFixedPartner.text = getString(R.string.session_partner_fixed, partnerName)
                }
                selectedPartnerId = fixedPartnerId
                return
            }

            binding.tvFixedPartner.visibleIf(false)
            binding.tilPartner.visibleIf(true)
            val newOptions = buildConnectedPartnerOptions(accounts, connections)
            if (newOptions == lastRenderedOptions) return
            partnerOptions = newOptions
            lastRenderedOptions = newOptions
            val adapter = object : ArrayAdapter<PartnerOption>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                partnerOptions
            ) {
                override fun getFilter(): Filter = object : Filter() {
                    override fun performFiltering(constraint: CharSequence?): FilterResults {
                        return FilterResults().apply {
                            values = partnerOptions
                            count = partnerOptions.size
                        }
                    }

                    override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                        notifyDataSetChanged()
                    }
                }
            }
            binding.actvPartner.setAdapter(adapter)

            val matched = partnerOptions.find { it.id == selectedPartnerId }
            when {
                matched != null -> binding.actvPartner.setText(matched.label, false)
                partnerOptions.size == 1 -> {
                    val onlyPartner = partnerOptions.first()
                    selectedPartnerId = onlyPartner.id
                    binding.actvPartner.setText(onlyPartner.label, false)
                    binding.tilPartner.error = null
                }
                else -> {
                    selectedPartnerId = -1L
                    binding.actvPartner.setText("", false)
                }
            }
        }

        if (fixedPartnerId <= 0L) {
            binding.actvPartner.setOnItemClickListener { _, _, position, _ ->
                partnerOptions.getOrNull(position)?.let { option ->
                    selectedPartnerId = option.id
                    binding.tilPartner.error = null
                }
            }
            binding.actvPartner.setOnClickListener {
                if (partnerOptions.isNotEmpty()) {
                    binding.actvPartner.showDropDown()
                }
            }
        }

        bindPartnerSection(
            viewModel.allAccounts.value.orEmpty(),
            viewModel.allConnections.value.orEmpty()
        )
        viewModel.allAccounts.observe(this) { accounts ->
            bindPartnerSection(accounts, viewModel.allConnections.value.orEmpty())
        }
        viewModel.allConnections.observe(this) { connections ->
            bindPartnerSection(viewModel.allAccounts.value.orEmpty(), connections)
        }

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
                val targetPartnerId = if (fixedPartnerId > 0L) fixedPartnerId else selectedPartnerId
                val subject = binding.edtSubject.trimmedText()
                val minutes = binding.edtMinutes.trimmedText().toIntOrNull() ?: 0
                val place = binding.edtPlace.trimmedText()

                binding.tilPartner.error = null
                binding.tilSubject.error = null
                binding.tilMinutes.error = null
                binding.tilPlace.error = null

                when {
                    targetPartnerId <= 0L -> {
                        binding.tilPartner.error = getString(R.string.err_session_partner)
                        binding.actvPartner.requestFocus()
                    }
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
                        viewModel.proposeSession(targetPartnerId, subject, selectedTimeMillis, minutes, place)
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
        outState.putLong(KEY_PARTNER_ID, selectedPartnerId)
    }

    companion object {
        private const val ARG_PARTNER_ID = "ARG_PARTNER_ID"
        private const val ARG_INITIAL_TIME = "ARG_INITIAL_TIME"
        private const val KEY_TIME = "KEY_TIME"
        private const val KEY_PARTNER_ID = "KEY_PARTNER_ID"

        fun newInstance(partnerId: Long = -1L, initialTimeMillis: Long = -1L) =
            AddSessionDialogFragment().apply {
                arguments = bundleOf(
                    ARG_PARTNER_ID to partnerId,
                    ARG_INITIAL_TIME to initialTimeMillis
                )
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

class AppealLockDialogFragment : DialogFragment() {

    private val viewModel: CoStudyViewModel by activityViewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogAppealLockBinding.inflate(layoutInflater)

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.dialog_appeal_title)
            .setView(binding.root)
            .setPositiveButton(R.string.action_send, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val content = binding.edtAppealContent.trimmedText()
                if (content.isBlank()) {
                    binding.tilAppealContent.error = getString(R.string.err_appeal_empty)
                    binding.edtAppealContent.requestFocus()
                    return@setOnClickListener
                }
                binding.tilAppealContent.error = null
                viewModel.submitLockAppeal(content)
                dialog.dismiss()
            }
        }
        return dialog
    }

    companion object {
        const val TAG = "APPEAL_LOCK_DIALOG"
    }
}
