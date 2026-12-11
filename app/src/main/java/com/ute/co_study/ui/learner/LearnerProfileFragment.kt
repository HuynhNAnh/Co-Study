package com.ute.co_study.ui.learner

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentLearnerProfileBinding
import com.ute.co_study.model.calculateLearningProgress
import com.ute.co_study.utils.saveAvatarToInternalStorage
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.viewmodel.CoStudyViewModel
import java.io.File

class LearnerProfileFragment : Fragment() {

    private var _binding: FragmentLearnerProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var selectedAvatarPath: String = ""
    private var formInitialized: Boolean = false

    // Activity Result API GetContent (Bài 3) kết hợp lưu Internal Storage (Bài 9)
    private val selectAvatarLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { imageUri ->
            val userId = viewModel.currentUserId.value ?: 0L
            val savedPath = requireContext().saveAvatarToInternalStorage(userId, imageUri)
            if (savedPath != null) {
                selectedAvatarPath = savedPath
                binding.imgAvatar.setImageURI(Uri.fromFile(File(savedPath)))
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
        _binding = FragmentLearnerProfileBinding.inflate(inflater, container, false)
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
                binding.edtFullName.error = getString(R.string.err_name_empty)
                binding.edtFullName.requestFocus()
                return@setOnClickListener
            }
            viewModel.updateProfile(
                fullName = fullName,
                bio = binding.edtBio.trimmedText(),
                shareSkills = binding.edtShareSkills.trimmedText(),
                learnSkills = binding.edtLearnSkills.trimmedText(),
                avatarPath = selectedAvatarPath
            )
        }

        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_AVATAR_PATH, selectedAvatarPath)
        outState.putBoolean(KEY_FORM_INIT, formInitialized)
    }

    private fun observeViewModel() {
        val myId = viewModel.currentUserId.value ?: 0L

        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            val me = accounts.find { it.id == myId } ?: return@observe
            if (!formInitialized) {
                formInitialized = true
                with(binding) {
                    edtFullName.setText(me.fullName)
                    edtBio.setText(me.bio)
                    edtShareSkills.setText(me.shareSkills)
                    edtLearnSkills.setText(me.learnSkills)
                }
            }
            if (selectedAvatarPath.isEmpty()) {
                selectedAvatarPath = me.avatarPath
            }
            displayAvatarIfExists(selectedAvatarPath)
        }

        viewModel.allSkills.observe(viewLifecycleOwner) { skills ->
            val catalog = skills.joinToString(", ") { it.name }
            binding.tvSkillCatalog.text = "Gợi ý danh mục kỹ năng: $catalog"
        }

        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            val progress = calculateLearningProgress(sessions, myId)
            val badgesText = progress.badges.joinToString(", ").ifEmpty { "Chưa có" }
            binding.tvProgressStats.text =
                "Chuỗi hiện tại: ${progress.currentStreak} ngày · Dài nhất: ${progress.longestStreak} ngày\n" +
                    "Buổi học đã hoàn thành: ${progress.completedSessions}\n" +
                    "Huy hiệu: $badgesText"
        }
    }

    private fun displayAvatarIfExists(path: String) {
        if (path.isNotEmpty()) {
            val file = File(path)
            if (file.exists()) {
                binding.imgAvatar.setImageURI(Uri.fromFile(file))
            }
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
