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
import com.ute.co_study.model.Account
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.saveAvatarToInternalStorage
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class AdminProfileFragment : Fragment() {

    private var _binding: FragmentAdminProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var formInitialized: Boolean = false
    private var editExpanded: Boolean = false
    private var currentAccount: Account? = null

    private val selectAvatarLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { imageUri ->
            val me = currentAccount
            val userId = viewModel.currentUserId.value ?: 0L
            val savedPath = requireContext().saveAvatarToInternalStorage(userId, imageUri)
            if (savedPath != null && me != null) {
                bindAvatar(binding.imgAvatar, binding.tvAvatarInitial, me.fullName, savedPath)
                viewModel.updateProfile(
                    fullName = me.fullName,
                    bio = me.bio,
                    shareSkills = me.shareSkills,
                    learnSkills = me.learnSkills,
                    avatarPath = savedPath
                )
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
        formInitialized = savedInstanceState?.getBoolean(KEY_FORM_INIT, false) ?: false
        editExpanded = savedInstanceState?.getBoolean(KEY_EDIT_EXPANDED, false) ?: false
        binding.cardAdminProfileEdit.visibleIf(editExpanded)

        setupListeners()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_FORM_INIT, formInitialized)
        outState.putBoolean(KEY_EDIT_EXPANDED, editExpanded)
    }

    private fun toggleEditSection(forceOpen: Boolean = false) {
        editExpanded = if (forceOpen) true else !editExpanded
        binding.cardAdminProfileEdit.visibleIf(editExpanded)
        if (editExpanded) {
            binding.scrollAdminProfile.post {
                binding.scrollAdminProfile.fullScroll(View.FOCUS_DOWN)
            }
        }
    }

    private fun setupListeners() {
        with(binding) {
            btnEditAdminProfileTop.setOnClickListener { toggleEditSection() }
            btnToggleAdminEdit.setOnClickListener { toggleEditSection(forceOpen = true) }
            btnCancelAdminEdit.setOnClickListener {
                editExpanded = false
                cardAdminProfileEdit.visibleIf(false)
            }
            layoutAvatarPicker.setOnClickListener {
                selectAvatarLauncher.launch("image/*")
            }
            btnPickAvatar.setOnClickListener {
                selectAvatarLauncher.launch("image/*")
            }
            btnLogoutTop.setOnClickListener {
                (activity as? AdminActivity)?.requestLogout()
            }
            btnSaveProfile.setOnClickListener {
                val fullName = edtFullName.trimmedText()
                if (fullName.isBlank()) {
                    tilFullName.error = getString(R.string.err_name_empty)
                    edtFullName.requestFocus()
                    return@setOnClickListener
                }
                tilFullName.error = null
                val me = currentAccount
                viewModel.updateProfile(
                    fullName = fullName,
                    bio = edtBio.trimmedText(),
                    shareSkills = me?.shareSkills.orEmpty(),
                    learnSkills = me?.learnSkills.orEmpty(),
                    avatarPath = me?.avatarPath.orEmpty()
                )
                editExpanded = false
                cardAdminProfileEdit.visibleIf(false)
            }
            btnOpenConfig.setOnClickListener {
                (activity as? AdminActivity)?.openSystemConfig()
            }
            btnOpenJournal.setOnClickListener {
                (activity as? AdminActivity)?.openAuditJournal()
            }
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            val myId = viewModel.currentUserId.value ?: return@observe
            val me = accounts.find { it.id == myId } ?: return@observe

            currentAccount = me
            binding.tvProfileName.text = me.fullName
            binding.tvProfileEmail.text = me.email
            binding.tvProfileBioPreview.text = me.bio.ifBlank { getString(R.string.admin_greeting_sub) }
            binding.tvKpiAccounts.text = accounts.size.toString()

            if (!formInitialized) {
                binding.edtFullName.setText(me.fullName)
                binding.edtBio.setText(me.bio)
                formInitialized = true
            }
            bindAvatar(binding.imgAvatar, binding.tvAvatarInitial, me.fullName, me.avatarPath)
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
        private const val KEY_FORM_INIT = "KEY_FORM_INIT"
        private const val KEY_EDIT_EXPANDED = "KEY_EDIT_EXPANDED"
    }
}
