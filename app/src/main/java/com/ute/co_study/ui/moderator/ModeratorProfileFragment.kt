package com.ute.co_study.ui.moderator

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentModeratorProfileBinding
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.viewmodel.CoStudyViewModel

class ModeratorProfileFragment : Fragment() {

    private var _binding: FragmentModeratorProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var formInitialized: Boolean = false
    private var currentAvatarPath: String = ""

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

        binding.tvModRoleBadge.background?.mutate()?.setTint(
            ContextCompat.getColor(requireContext(), R.color.role_moderator_light)
        )

        setupSettings()
        setupListeners()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_FORM_INIT, formInitialized)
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

    private fun setupListeners() {
        binding.btnSaveModProfile.setOnClickListener {
            val fullName = binding.edtModFullName.trimmedText()
            if (fullName.isBlank()) {
                binding.tilModFullName.error = getString(R.string.err_name_empty)
                binding.edtModFullName.requestFocus()
                return@setOnClickListener
            }
            binding.tilModFullName.error = null
            viewModel.updateProfile(
                fullName = fullName,
                bio = binding.edtModBio.trimmedText(),
                shareSkills = "",
                learnSkills = "",
                avatarPath = currentAvatarPath
            )
        }

        binding.btnModProfileLogout.setOnClickListener {
            (activity as? ModeratorActivity)?.requestLogout()
        }
    }

    private fun observeViewModel() {
        val myId = viewModel.currentUserId.value ?: 0L
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            val me = accounts.find { it.id == myId } ?: return@observe
            currentAvatarPath = me.avatarPath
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
    }
}
