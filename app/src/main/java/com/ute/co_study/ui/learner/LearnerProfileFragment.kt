package com.ute.co_study.ui.learner

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.chip.Chip
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentLearnerProfileBinding
import com.ute.co_study.model.ALL_LEARNING_BADGES
import com.ute.co_study.model.WeekDayProgress
import com.ute.co_study.model.calculateLearningProgress
import com.ute.co_study.model.calculateWeekProgress
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.parseSkillTokens
import com.ute.co_study.utils.saveAvatarToInternalStorage
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class LearnerProfileFragment : Fragment() {

    private var _binding: FragmentLearnerProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var selectedAvatarPath: String = ""
    private var formInitialized: Boolean = false
    private var editingLearnSkills: Boolean = false
    private var currentFullName: String = ""

    // Activity Result API GetContent (Bài 3) kết hợp lưu Internal Storage (Bài 9)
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

        binding.edtShareSkills.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                editingLearnSkills = false
                updateSkillTargetHint()
            }
        }
        binding.edtLearnSkills.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                editingLearnSkills = true
                updateSkillTargetHint()
            }
        }
        binding.tvSkillTargetHint.setOnClickListener {
            editingLearnSkills = !editingLearnSkills
            updateSkillTargetHint()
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
                shareSkills = binding.edtShareSkills.trimmedText(),
                learnSkills = binding.edtLearnSkills.trimmedText(),
                avatarPath = selectedAvatarPath
            )
        }

        updateSkillTargetHint()
        observeViewModel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_AVATAR_PATH, selectedAvatarPath)
        outState.putBoolean(KEY_FORM_INIT, formInitialized)
    }

    private fun updateSkillTargetHint() {
        val ctx = requireContext()
        binding.tvSkillTargetHint.text = getString(
            if (editingLearnSkills) R.string.profile_target_learn else R.string.profile_target_share
        )
        binding.tvSkillTargetHint.setTextColor(
            ContextCompat.getColor(
                ctx,
                if (editingLearnSkills) R.color.chip_learn_text else R.color.chip_share_text
            )
        )
    }

    private fun observeViewModel() {
        val myId = viewModel.currentUserId.value ?: 0L

        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            val me = accounts.find { it.id == myId } ?: return@observe
            currentFullName = me.fullName
            binding.tvGreetingName.text = getString(R.string.greeting_learner, me.fullName)
            binding.tvGreetingEmail.text = me.email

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
            bindAvatar(binding.imgAvatar, binding.tvAvatarInitial, me.fullName, selectedAvatarPath)
        }

        viewModel.allSkills.observe(viewLifecycleOwner) { skills ->
            renderSkillCatalogChips(skills.map { it.name })
        }

        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            val progress = calculateLearningProgress(sessions, myId)
            val weekDays = calculateWeekProgress(sessions, myId)

            with(binding) {
                tvStreakHeadline.text = if (progress.currentStreak > 0) {
                    getString(R.string.streak_days_active, progress.currentStreak)
                } else {
                    getString(R.string.streak_days_empty)
                }
                tvRecordBadge.text = getString(R.string.streak_record_badge, progress.longestStreak)
                tvRecordBadge.background?.mutate()?.setTint(
                    ContextCompat.getColor(requireContext(), R.color.card_surface)
                )
                tvStreakHint.visibleIf(progress.currentStreak == 0)

                tvKpiCurrent.text = progress.currentStreak.toString()
                tvKpiLongest.text = progress.longestStreak.toString()
                tvKpiCompleted.text = progress.completedSessions.toString()

                renderWeekStreakTimeline(weekDays)
                renderBadges(progress.badges.toSet())
            }
        }
    }

    private fun renderWeekStreakTimeline(weekDays: List<WeekDayProgress>) {
        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val dotSize = (28 * density).toInt()
        val iconPad = (6 * density).toInt()
        val labelMarginTop = (6 * density).toInt()

        val labels = listOf(
            getString(R.string.day_mon),
            getString(R.string.day_tue),
            getString(R.string.day_wed),
            getString(R.string.day_thu),
            getString(R.string.day_fri),
            getString(R.string.day_sat),
            getString(R.string.day_sun)
        )

        val container = binding.layoutStreakWeek
        container.removeAllViews()

        weekDays.forEachIndexed { index, day ->
            val col = LinearLayout(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }

            val circle = ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dotSize, dotSize)
                setPadding(iconPad, iconPad, iconPad, iconPad)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                when {
                    day.studied -> {
                        setBackgroundResource(R.drawable.bg_streak_dot_done)
                        setImageResource(R.drawable.ic_check_white)
                    }
                    day.isToday -> {
                        setBackgroundResource(R.drawable.bg_streak_dot_today)
                        setImageDrawable(null)
                    }
                    else -> {
                        setBackgroundResource(R.drawable.bg_streak_dot_empty)
                        setImageDrawable(null)
                    }
                }
            }

            val tvDay = TextView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = labelMarginTop
                }
                text = labels.getOrElse(index) { "" }
                textSize = 11f
                if (day.studied || day.isToday) {
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(ctx, R.color.streak_accent))
                } else {
                    setTextColor(ContextCompat.getColor(ctx, R.color.streak_text))
                }
            }

            col.addView(circle)
            col.addView(tvDay)
            container.addView(col)
        }
    }

    private fun renderBadges(earnedSet: Set<String>) {
        val ctx = requireContext()
        val group = binding.cgBadges
        group.removeAllViews()

        val allBadges = (ALL_LEARNING_BADGES + earnedSet).distinct()
        allBadges.forEach { badgeName ->
            val earned = badgeName in earnedSet
            val chip = Chip(ctx).apply {
                text = if (earned) "✓ $badgeName" else badgeName
                isClickable = false
                isCheckable = false
                chipCornerRadius = resources.getDimension(R.dimen.radius_pill)
                textSize = 12f
                setEnsureMinTouchTargetSize(false)
                if (earned) {
                    chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.streak_accent))
                    setTextColor(ContextCompat.getColor(ctx, R.color.white))
                    chipStrokeWidth = 0f
                } else {
                    chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_surface))
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                    chipStrokeWidth = resources.getDimension(R.dimen.stroke_width)
                    chipStrokeColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.streak_border))
                }
            }
            group.addView(chip)
        }
    }

    private fun renderSkillCatalogChips(skillNames: List<String>) {
        val ctx = requireContext()
        val group = binding.cgSkillCatalog
        group.removeAllViews()

        skillNames.forEach { skillName ->
            val chip = Chip(ctx).apply {
                text = "+ $skillName"
                isCheckable = false
                chipCornerRadius = resources.getDimension(R.dimen.radius_pill)
                chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.chip_share_bg))
                setTextColor(ContextCompat.getColor(ctx, R.color.chip_share_text))
                chipStrokeWidth = 0f
                textSize = 12f
                setOnClickListener {
                    toggleSkillInTargetField(skillName)
                }
            }
            group.addView(chip)
        }
    }

    private fun toggleSkillInTargetField(skillName: String) {
        val targetEdit = if (editingLearnSkills) binding.edtLearnSkills else binding.edtShareSkills
        val existing = parseSkillTokens(targetEdit.trimmedText()).toMutableList()
        val idx = existing.indexOfFirst { it.equals(skillName, ignoreCase = true) }
        if (idx >= 0) {
            existing.removeAt(idx)
        } else {
            existing.add(skillName)
        }
        val nextText = existing.joinToString(", ")
        targetEdit.setText(nextText)
        targetEdit.setSelection(nextText.length)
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
