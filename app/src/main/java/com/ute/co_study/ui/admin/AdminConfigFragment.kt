package com.ute.co_study.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentAdminConfigBinding
import com.ute.co_study.model.SystemConfig
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.viewmodel.CoStudyViewModel

class AdminConfigFragment : Fragment() {

    private var _binding: FragmentAdminConfigBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private var formInitialized: Boolean = false
    private var currentConfig: SystemConfig = SystemConfig()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminConfigBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        formInitialized = savedInstanceState?.getBoolean(KEY_INIT, false) ?: false

        (activity as? AdminActivity)?.updateSubScreenHeader(
            getString(R.string.admin_config_title),
            getString(R.string.toolbar_admin)
        )

        binding.btnSaveConfig.setOnClickListener { submitConfig() }

        viewModel.systemConfig.observe(viewLifecycleOwner) { saved ->
            val cfg = saved ?: SystemConfig()
            currentConfig = cfg
            if (!formInitialized) {
                binding.edtDailyInvites.setText(cfg.dailyInviteLimit.toString())
                binding.edtMinMinutes.setText(cfg.minStudyMinutes.toString())
                binding.edtConfirmHours.setText(cfg.confirmHours.toString())
                binding.edtReportHours.setText(cfg.reportDeadlineHours.toString())
                binding.edtStreak1.setText(cfg.streakMilestone1.toString())
                binding.edtStreak2.setText(cfg.streakMilestone2.toString())
                binding.edtStreak3.setText(cfg.streakMilestone3.toString())
                binding.edtPartnerSessions.setText(cfg.partnerSessionBadgeCount.toString())
                formInitialized = true
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_INIT, formInitialized)
    }

    private fun submitConfig() {
        val daily = binding.edtDailyInvites.trimmedText().toIntOrNull()
        val minutes = binding.edtMinMinutes.trimmedText().toIntOrNull()
        val confirm = binding.edtConfirmHours.trimmedText().toIntOrNull()
        val reportH = binding.edtReportHours.trimmedText().toIntOrNull()
        val s1 = binding.edtStreak1.trimmedText().toIntOrNull()
        val s2 = binding.edtStreak2.trimmedText().toIntOrNull()
        val s3 = binding.edtStreak3.trimmedText().toIntOrNull()
        val partnerCount = binding.edtPartnerSessions.trimmedText().toIntOrNull()
        val reason = binding.edtConfigReason.trimmedText()

        binding.tilConfigReason.error = null
        if (daily == null || minutes == null || confirm == null || reportH == null ||
            s1 == null || s2 == null || s3 == null || partnerCount == null
        ) {
            binding.tilConfigReason.error = "Vui lòng nhập đầy đủ giá trị số hợp lệ"
            return
        }
        if (reason.isBlank()) {
            binding.tilConfigReason.error = getString(R.string.hint_config_reason)
            binding.edtConfigReason.requestFocus()
            return
        }

        val next = SystemConfig(
            id = 1L,
            dailyInviteLimit = daily,
            minStudyMinutes = minutes,
            confirmHours = confirm,
            streakMilestone1 = s1,
            streakMilestone2 = s2,
            streakMilestone3 = s3,
            partnerSessionBadgeCount = partnerCount,
            reportDeadlineHours = reportH
        )

        val summary = buildString {
            appendLine("• Lời mời/ngày: ${currentConfig.dailyInviteLimit} → $daily")
            appendLine("• Thời lượng tối thiểu: ${currentConfig.minStudyMinutes} → $minutes phút")
            appendLine("• Hạn xác nhận: ${currentConfig.confirmHours} → $confirm giờ")
            appendLine("• Mốc streak: ${currentConfig.streakMilestone1}/${currentConfig.streakMilestone2}/${currentConfig.streakMilestone3} → $s1/$s2/$s3 ngày")
            appendLine("• Buổi cùng bạn: ${currentConfig.partnerSessionBadgeCount} → $partnerCount")
            append("Lý do: $reason")
        }

        requireContext().showConfirmDialog(
            title = getString(R.string.action_confirm),
            message = summary
        ) {
            viewModel.updateSystemConfig(next, reason)
            binding.edtConfigReason.text?.clear()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_INIT = "KEY_CONFIG_INIT"
    }
}
