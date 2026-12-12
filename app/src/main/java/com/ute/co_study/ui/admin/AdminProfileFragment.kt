package com.ute.co_study.ui.admin

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentAdminProfileBinding
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.ui.auth.AuthIntentKeys
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.saveAvatarToInternalStorage
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.viewmodel.CoStudyViewModel

class AdminProfileFragment : Fragment() {

    private var _binding: FragmentAdminProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var selectedAvatarPath: String = ""
    private var formInitialized: Boolean = false
    private var currentFullName: String = ""
    private var shareSkillsKeep: String = ""
    private var learnSkillsKeep: String = ""

    private val selectAvatarLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { imageUri ->
            val userId = viewModel.currentUserId.value ?: 0L
            val savedPath = requireContext().saveAvatarToInternalStorage(userId, imageUri)
            if (savedPath != null) {
                selectedAvatarPath = savedPath
                bindAvatar(binding.imgAvatar, binding.tvAvatarInitial, currentFullName, selectedAvatarPath)
                requireContext().toast(getString(R.string.msg_avatar_updated))
            }
        } ?: run {
            requireContext().toast(getString(R.string.msg_avatar_canceled))
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        selectedAvatarPath = savedInstanceState?.getString(KEY_AVATAR_PATH).orEmpty()
        formInitialized = savedInstanceState?.getBoolean(KEY_FORM_INIT, false) ?: false

        binding.btnPickAvatar.setOnClickListener {
            selectAvatarLauncher.launch("image/*")
        }

        binding.btnSaveProfile.setOnClickListener {
            val fullName = binding.edtFullName.trimmedText()
            if (fullName.isBlank()) {
                binding.tilFullName.error = getString(R.string.err_name_empty)
                binding.edtFullName.requestFocus()
                return@setOnClickListener
            }
            binding.tilFullName.error = null
            viewModel.updateProfile(
                fullName = fullName,
                bio = binding.edtBio.trimmedText(),
                shareSkills = shareSkillsKeep,
                learnSkills = learnSkillsKeep,
                avatarPath = selectedAvatarPath
            )
        }

        binding.btnOpenConfig.setOnClickListener {
            (activity as? AdminActivity)?.openSystemConfig()
        }

        binding.btnOpenJournal.setOnClickListener {
            (activity as? AdminActivity)?.openAuditJournal()
        }

        binding.btnProfileLogout.setOnClickListener {
            requireContext().showConfirmDialog(
                title = getString(R.string.confirm_logout_title),
                message = getString(R.string.confirm_logout_message)
            ) {
                startActivity(AuthIntentKeys.createLogoutIntent(requireContext()))
                activity?.finish()
            }
        }

        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_AVATAR_PATH, selectedAvatarPath)
        outState.putBoolean(KEY_FORM_INIT, formInitialized)
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            val myId = viewModel.currentUserId.value ?: return@observe
            val me = accounts.find { it.id == myId } ?: return@observe

            currentFullName = me.fullName
            shareSkillsKeep = me.shareSkills
            learnSkillsKeep = me.learnSkills
            binding.tvProfileEmail.text = me.email
            binding.tvKpiAccounts.text = accounts.size.toString()

            if (!formInitialized) {
                binding.edtFullName.setText(me.fullName)
                binding.edtBio.setText(me.bio)
                selectedAvatarPath = me.avatarPath
                formInitialized = true
            }
            bindAvatar(binding.imgAvatar, binding.tvAvatarInitial, me.fullName, selectedAvatarPath)
        }

        viewModel.allSkills.observe(viewLifecycleOwner) { skills ->
            binding.tvKpiSkills.text = skills.size.toString()
        }

        viewModel.allReports.observe(viewLifecycleOwner) { reports ->
            val resolvedCount = reports.count {
                it.status == ReportStatus.RESOLVED || it.status == ReportStatus.DISMISSED
            }
            binding.tvKpiResolved.text = resolvedCount.toString()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_AVATAR_PATH = "KEY_AVATAR_PATH"
        private const val KEY_FORM_INIT = "KEY_FORM_INIT"
    }
}
