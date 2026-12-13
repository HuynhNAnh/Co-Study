package com.ute.co_study.ui.moderator

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentModeratorProfileBinding
import com.ute.co_study.model.Account
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.saveAvatarToInternalStorage
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class ModeratorProfileFragment : Fragment() {

    private var _binding: FragmentModeratorProfileBinding? = null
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
                bindAvatar(
                    binding.imgModProfileAvatar,
                    binding.tvModProfileInitial,
                    me.fullName,
                    savedPath,
                    R.color.role_moderator
                )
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
        _binding = FragmentModeratorProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        formInitialized = savedInstanceState?.getBoolean(KEY_FORM_INIT, false) ?: false
        editExpanded = savedInstanceState?.getBoolean(KEY_EDIT_EXPANDED, false) ?: false

        binding.tvModRoleBadge.background?.mutate()?.setTint(
            ContextCompat.getColor(requireContext(), R.color.role_moderator_light)
        )
        binding.cardModProfileEdit.visibleIf(editExpanded)

        setupSettings()
        setupListeners()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_FORM_INIT, formInitialized)
        outState.putBoolean(KEY_EDIT_EXPANDED, editExpanded)
    }

    private fun setupSettings() {
        val ctx = requireContext()
        binding.switchConfirmAction.isChecked = ModeratorSettings.isConfirmActionEnabled(ctx)
        binding.switchDefaultOpenOnly.isChecked = ModeratorSettings.isDefaultOpenFilterEnabled(ctx)

        binding.switchConfirmAction.setOnCheckedChangeListener { _, isChecked ->
            ModeratorSettings.setConfirmActionEnabled(ctx, isChecked)
        }
        binding.switchDefaultOpenOnly.setOnCheckedChangeListener { _, isChecked ->
            ModeratorSettings.setDefaultOpenFilterEnabled(ctx, isChecked)
        }
    }

    private fun toggleEditSection(forceOpen: Boolean = false) {
        editExpanded = if (forceOpen) true else !editExpanded
        binding.cardModProfileEdit.visibleIf(editExpanded)
        if (editExpanded) {
            binding.scrollModProfile.post {
                binding.scrollModProfile.fullScroll(View.FOCUS_DOWN)
            }
        }
    }

    private fun setupListeners() {
        with(binding) {
            btnEditModProfileTop.setOnClickListener { toggleEditSection() }
            btnToggleModEdit.setOnClickListener { toggleEditSection(forceOpen = true) }
            btnCancelModEdit.setOnClickListener {
                editExpanded = false
                cardModProfileEdit.visibleIf(false)
            }
            layoutModAvatarPicker.setOnClickListener {
                selectAvatarLauncher.launch("image/*")
            }
            btnPickModAvatar.setOnClickListener {
                selectAvatarLauncher.launch("image/*")
            }
            btnLogoutTop.setOnClickListener {
                (activity as? ModeratorActivity)?.requestLogout()
            }
            btnSaveModProfile.setOnClickListener {
                val fullName = edtModFullName.trimmedText()
                if (fullName.isBlank()) {
                    tilModFullName.error = getString(R.string.err_name_empty)
                    edtModFullName.requestFocus()
                    return@setOnClickListener
                }
                tilModFullName.error = null
                val me = currentAccount
                viewModel.updateProfile(
                    fullName = fullName,
                    bio = edtModBio.trimmedText(),
                    shareSkills = me?.shareSkills.orEmpty(),
                    learnSkills = me?.learnSkills.orEmpty(),
                    avatarPath = me?.avatarPath.orEmpty()
                )
                editExpanded = false
                cardModProfileEdit.visibleIf(false)
            }
        }
    }

    private fun observeViewModel() {
        val myId = viewModel.currentUserId.value ?: 0L
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            val me = accounts.find { it.id == myId } ?: return@observe
            currentAccount = me
            binding.tvModProfileName.text = me.fullName
            binding.tvModProfileEmail.text = me.email
            bindAvatar(
                binding.imgModProfileAvatar,
                binding.tvModProfileInitial,
                me.fullName,
                me.avatarPath,
                R.color.role_moderator
            )

            if (!formInitialized) {
                formInitialized = true
                binding.edtModFullName.setText(me.fullName)
                binding.edtModBio.setText(me.bio)
            }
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
