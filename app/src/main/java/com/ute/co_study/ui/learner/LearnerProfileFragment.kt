package com.ute.co_study.ui.learner

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentLearnerProfileBinding
import com.ute.co_study.databinding.ItemLearnerSkillProofBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.SkillProof
import com.ute.co_study.model.SkillProofStatus
import com.ute.co_study.model.StudySession
import com.ute.co_study.model.SystemConfig
import com.ute.co_study.model.buildLearningBadges
import com.ute.co_study.model.calculateLearningProgress
import com.ute.co_study.model.calculateLevelInfo
import com.ute.co_study.model.calculateProfileCompletionPercent
import com.ute.co_study.model.calculateWeekProgress
import com.ute.co_study.model.formatStudyDuration
import com.ute.co_study.utils.bindAvatar
import com.ute.co_study.utils.bindProofImage
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.parseSkillTokens
import com.ute.co_study.utils.saveAvatarToInternalStorage
import com.ute.co_study.utils.showFullImageDialog
import com.ute.co_study.utils.toProofStatusLabel
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class LearnerProfileFragment : Fragment() {

    private var _binding: FragmentLearnerProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()

    private var currentAccount: Account? = null
    private var cachedSessions: List<StudySession> = emptyList()
    private var cachedConfig: SystemConfig? = null
    private var cachedMyProofs: List<SkillProof> = emptyList()

    // Activity Result API GetContent (Bài 3) kết hợp lưu trực tiếp vào Internal Storage (Bài 9)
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
        _binding = FragmentLearnerProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        val openEditor = View.OnClickListener {
            if (childFragmentManager.findFragmentByTag(EditProfileBottomSheetFragment.TAG) == null) {
                EditProfileBottomSheetFragment().show(childFragmentManager, EditProfileBottomSheetFragment.TAG)
            }
        }
        with(binding) {
            btnEditProfileTop.setOnClickListener(openEditor)
            btnOpenEditProfile.setOnClickListener(openEditor)
            btnSubmitSkillProof.setOnClickListener {
                openSubmitSkillProofSheet(null)
            }
            btnLogoutTop.setOnClickListener {
                (activity as? LearnerActivity)?.requestLogout()
            }
            layoutAvatarPicker.setOnClickListener {
                selectAvatarLauncher.launch("image/*")
            }
            btnPickAvatar.setOnClickListener {
                selectAvatarLauncher.launch("image/*")
            }
        }
    }

    private fun openSubmitSkillProofSheet(presetSkill: String?) {
        if (childFragmentManager.findFragmentByTag(SubmitSkillProofBottomSheetFragment.TAG) == null) {
            SubmitSkillProofBottomSheetFragment.newInstance(presetSkill)
                .show(childFragmentManager, SubmitSkillProofBottomSheetFragment.TAG)
        }
    }

    private fun observeViewModel() {
        val myId = viewModel.currentUserId.value ?: 0L

        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            val me = accounts.find { it.id == myId } ?: return@observe
            currentAccount = me
            renderAccountHeaderAndSkills(me)
            renderSkillProofsSection()
        }

        viewModel.allSkillProofs.observe(viewLifecycleOwner) { proofs ->
            cachedMyProofs = proofs.filter { it.learnerId == myId }
            currentAccount?.let { renderAccountHeaderAndSkills(it) }
            renderSkillProofsSection()
        }

        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            cachedSessions = sessions
            renderProgress(myId)
        }

        viewModel.systemConfig.observe(viewLifecycleOwner) { config ->
            cachedConfig = config
            renderProgress(myId)
        }
    }

    private fun renderProgress(myId: Long) {
        if (_binding == null) return
        val sessions = cachedSessions
        val progress = calculateLearningProgress(sessions, myId, config = cachedConfig)
        val weekDays = calculateWeekProgress(sessions, myId)
        val levelInfo = calculateLevelInfo(progress)

        with(binding) {
            // Thẻ cấp độ & thanh tiến trình kinh nghiệm
            tvLevelMotivation.text = when {
                progress.currentStreak >= 3 -> getString(R.string.profile_motivate_strong)
                progress.completedSessions > 0 -> getString(R.string.profile_motivate_growing)
                else -> getString(R.string.profile_motivate_empty)
            }
            tvLevelLabel.text = getString(R.string.profile_level_label, levelInfo.level)
            progressLevelBar.setProgressCompat(levelInfo.progressPercent, true)
            tvLevelPercent.text = getString(R.string.profile_level_percent, levelInfo.progressPercent)

            // Thẻ Chuỗi học tập 7 ngày nổi bật tiến hóa theo nhiệt độ lửa
            val flameTier = StreakUiHelper.resolveTierForStreak(progress.currentStreak)
            val accentColor = ContextCompat.getColor(requireContext(), flameTier.accentColorRes)

            cardProgress.setCardBackgroundColor(accentColor)
            layoutProfileStreakBg.setBackgroundResource(flameTier.heroBgRes)
            StreakUiHelper.applyHeroFlameIcon(imgProfileStreakFlame, flameTier)

            tvStreakHeadline.text = if (progress.currentStreak > 0) {
                getString(R.string.streak_days_active, progress.currentStreak)
            } else {
                getString(R.string.streak_days_empty)
            }
            tvStreakSubtitle.text = StreakUiHelper.buildStreakSubtitle(requireContext(), progress, weekDays)
            tvStreakMilestone.text = StreakUiHelper.buildNextMilestoneText(requireContext(), progress, cachedConfig)
            tvRecordBadge.text = getString(R.string.streak_record_badge, progress.longestStreak)
            tvRecordBadge.setTextColor(accentColor)
            tvRecordBadge.background?.mutate()?.setTint(
                ContextCompat.getColor(requireContext(), R.color.white)
            )
            StreakUiHelper.renderHeroWeekDots(layoutStreakWeek, weekDays, flameTier)

            // Lưới thống kê Bento 1 + 2 (icon lửa cũng tiến hóa theo cấp hiện tại)
            imgStatStreakFlame.setImageResource(flameTier.iconRes)
            imgStatStreakFlame.imageTintList = null
            layoutStatStreakHalo.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), flameTier.badgeHaloColorRes)
            )
            val nextSessionGoal = when {
                progress.completedSessions < 5 -> 5
                progress.completedSessions < 10 -> 10
                progress.completedSessions < 20 -> 20
                else -> ((progress.completedSessions / 10) + 1) * 10
            }
            tvKpiCompleted.text = getString(
                R.string.profile_stat_sessions_format,
                progress.completedSessions,
                nextSessionGoal
            )
            tvKpiCurrent.text = getString(R.string.profile_stat_streak_value, progress.currentStreak)
            tvKpiTimeSpent.text = formatStudyDuration(progress.totalStudyMinutes)

            // Khu vực Thành tích & Huy hiệu
            val earnedSet = progress.badges.toSet()
            val allBadges = (buildLearningBadges(cachedConfig) + earnedSet).distinct()
            tvAchievementsCount.text = getString(
                R.string.profile_achievements_count,
                earnedSet.size,
                allBadges.size
            )
            tvAchievementsCount.background?.mutate()?.setTint(
                ContextCompat.getColor(requireContext(), R.color.profile_level_badge_bg)
            )
            renderAchievementCards(allBadges, earnedSet)
        }
    }

    private fun renderAccountHeaderAndSkills(me: Account) {
        val shareTokens = parseSkillTokens(me.shareSkills)
        val learnTokens = parseSkillTokens(me.learnSkills)
        val completion = calculateProfileCompletionPercent(me)

        with(binding) {
            tvGreetingName.text = me.fullName
            tvGreetingEmail.text = shareTokens.take(2).joinToString(" · ").ifBlank { me.email }
            bindAvatar(imgAvatar, tvAvatarInitial, me.fullName, me.avatarPath)

            progressProfileComplete.setProgressCompat(completion, true)
            tvProfileCompletePercent.text = getString(R.string.profile_level_percent, completion)

            tvSkillsSummary.text = if (me.bio.isNotBlank()) {
                me.bio
            } else if (shareTokens.isNotEmpty() || learnTokens.isNotEmpty()) {
                getString(
                    R.string.profile_card_skills_summary,
                    shareTokens.joinToString(", ").ifBlank { getString(R.string.label_not_updated) },
                    learnTokens.joinToString(", ").ifBlank { getString(R.string.label_not_updated) }
                )
            } else {
                getString(R.string.profile_card_skills_empty)
            }

            renderPreviewSkillChips(shareTokens, learnTokens)
        }
    }

    private fun renderPreviewSkillChips(shareTokens: List<String>, learnTokens: List<String>) {
        val ctx = requireContext()
        val group = binding.cgProfileSkillsPreview
        group.removeAllViews()

        val pendingSkills = cachedMyProofs
            .filter { it.status == SkillProofStatus.PENDING }
            .map { it.skillName.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

        val hasAny = shareTokens.isNotEmpty() || pendingSkills.isNotEmpty() || learnTokens.isNotEmpty()
        group.visibleIf(hasAny)
        if (!hasAny) return

        shareTokens.take(3).forEach { skill ->
            group.addView(
                Chip(ctx).apply {
                    text = skill
                    isClickable = false
                    isCheckable = false
                    setEnsureMinTouchTargetSize(false)
                    chipCornerRadius = resources.getDimension(R.dimen.radius_pill)
                    chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.chip_share_bg))
                    setTextColor(ContextCompat.getColor(ctx, R.color.chip_share_text))
                    chipStrokeWidth = 0f
                    textSize = 11.5f
                }
            )
        }
        pendingSkills.take(2).forEach { skill ->
            group.addView(
                Chip(ctx).apply {
                    text = getString(R.string.chip_pending_skill_format, skill)
                    isClickable = false
                    isCheckable = false
                    setEnsureMinTouchTargetSize(false)
                    chipCornerRadius = resources.getDimension(R.dimen.radius_pill)
                    chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.role_moderator_light))
                    setTextColor(ContextCompat.getColor(ctx, R.color.role_moderator))
                    chipStrokeWidth = 0f
                    textSize = 11.5f
                }
            )
        }
        learnTokens.take(3).forEach { skill ->
            group.addView(
                Chip(ctx).apply {
                    text = "Học: $skill"
                    isClickable = false
                    isCheckable = false
                    setEnsureMinTouchTargetSize(false)
                    chipCornerRadius = resources.getDimension(R.dimen.radius_pill)
                    chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.chip_learn_bg))
                    setTextColor(ContextCompat.getColor(ctx, R.color.chip_learn_text))
                    chipStrokeWidth = 0f
                    textSize = 11.5f
                }
            )
        }
    }

    private fun renderSkillProofsSection() {
        if (_binding == null) return
        val ctx = requireContext()
        val proofs = cachedMyProofs
        val pendingCount = proofs.count { it.status == SkillProofStatus.PENDING }

        binding.tvSkillProofsCount.text = if (pendingCount > 0) {
            getString(R.string.profile_proofs_count, pendingCount, proofs.size)
        } else {
            getString(R.string.profile_proofs_count_none, proofs.size)
        }
        val countBgRes = if (pendingCount > 0) R.color.role_moderator_light else R.color.profile_level_badge_bg
        val countFgRes = if (pendingCount > 0) R.color.role_moderator else R.color.profile_level_accent
        binding.tvSkillProofsCount.background?.mutate()?.setTint(ContextCompat.getColor(ctx, countBgRes))
        binding.tvSkillProofsCount.setTextColor(ContextCompat.getColor(ctx, countFgRes))

        binding.tvSkillProofsEmpty.visibleIf(proofs.isEmpty())
        val container = binding.layoutSkillProofsList
        container.removeAllViews()
        container.visibleIf(proofs.isNotEmpty())
        if (proofs.isEmpty()) return

        val approvedSkills = parseSkillTokens(currentAccount?.shareSkills.orEmpty())
        val pendingSkills = proofs
            .filter { it.status == SkillProofStatus.PENDING }
            .map { it.skillName.trim() }

        proofs.forEach { proof ->
            val itemBinding = ItemLearnerSkillProofBinding.inflate(layoutInflater, container, false)
            val (statusFg, statusBg) = when (proof.status) {
                SkillProofStatus.APPROVED -> R.color.status_success to R.color.status_success_bg
                SkillProofStatus.REJECTED -> R.color.status_danger to R.color.status_danger_bg
                else -> R.color.role_moderator to R.color.role_moderator_light
            }
            with(itemBinding) {
                tvItemProofSkill.text = proof.skillName
                tvItemProofSkill.background?.mutate()?.setTint(ContextCompat.getColor(ctx, R.color.chip_share_bg))
                tvItemProofStatus.text = proof.status.toProofStatusLabel()
                tvItemProofStatus.setTextColor(ContextCompat.getColor(ctx, statusFg))
                tvItemProofStatus.background?.mutate()?.setTint(ContextCompat.getColor(ctx, statusBg))

                tvItemProofTitle.text = proof.title
                tvItemProofTime.text = formatDateTime(proof.createdAt)
                tvItemProofDetail.text = proof.evidenceDetail

                val hasPhoto = bindProofImage(imgItemProofAttachment, proof.attachmentPath)
                if (hasPhoto) {
                    imgItemProofAttachment.setOnClickListener {
                        ctx.showFullImageDialog(proof.title, proof.attachmentPath)
                    }
                }

                val showReviewNote = proof.status != SkillProofStatus.PENDING && proof.reviewNote.isNotBlank()
                tvItemProofReviewNote.visibleIf(showReviewNote)
                if (showReviewNote) {
                    tvItemProofReviewNote.text = getString(
                        R.string.proof_review_result_format,
                        proof.reviewedBy.ifBlank { getString(R.string.role_moderator) },
                        proof.reviewNote
                    )
                }

                val canResubmit = proof.status == SkillProofStatus.REJECTED &&
                    approvedSkills.none { it.equals(proof.skillName, ignoreCase = true) } &&
                    pendingSkills.none { it.equals(proof.skillName, ignoreCase = true) }
                btnResubmitProof.visibleIf(canResubmit)
                if (canResubmit) {
                    btnResubmitProof.setOnClickListener {
                        openSubmitSkillProofSheet(proof.skillName)
                    }
                }
            }
            container.addView(itemBinding.root)
        }
    }

    private fun renderAchievementCards(allBadges: List<String>, earnedSet: Set<String>) {
        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val container = binding.layoutAchievementsGrid
        container.removeAllViews()

        allBadges.chunked(2).forEachIndexed { rowIndex, rowItems ->
            val row = LinearLayout(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (rowIndex > 0) topMargin = (10 * density).toInt()
                }
                orientation = LinearLayout.HORIZONTAL
                weightSum = 2f
            }

            rowItems.forEachIndexed { colIndex, badgeName ->
                val earned = badgeName in earnedSet
                val badgeTier = StreakUiHelper.resolveTierForBadge(badgeName)

                val cardBgRes = when {
                    earned && badgeTier != null -> badgeTier.badgeBgColorRes
                    earned -> R.color.primary_light
                    else -> R.color.card_surface
                }
                val cardStrokeRes = when {
                    earned && badgeTier != null -> badgeTier.badgeBorderColorRes
                    earned -> R.color.primary_border
                    else -> R.color.border_stroke
                }
                val haloBgRes = when {
                    badgeTier != null && earned -> badgeTier.badgeHaloColorRes
                    badgeTier != null -> R.color.surface_muted
                    earned -> R.color.profile_time_bg
                    else -> R.color.surface_muted
                }
                val titleColorRes = when {
                    earned && badgeTier != null -> badgeTier.badgeTitleColorRes
                    earned -> R.color.primary_green_dark
                    else -> R.color.text_primary
                }
                val statusColorRes = when {
                    earned && badgeTier != null -> badgeTier.accentColorRes
                    earned -> R.color.primary_green
                    else -> R.color.text_secondary
                }

                val card = MaterialCardView(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (colIndex == 0) marginEnd = (5 * density).toInt() else marginStart = (5 * density).toInt()
                    }
                    radius = 16f * density
                    cardElevation = if (earned) 3f * density else 0f
                    strokeWidth = (if (earned) 1.5f * density else 1f * density).toInt()
                    setCardBackgroundColor(ContextCompat.getColor(ctx, cardBgRes))
                    strokeColor = ContextCompat.getColor(ctx, cardStrokeRes)
                }

                val inner = LinearLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    val pad = (14 * density).toInt()
                    setPadding(pad, pad, pad, pad)
                }

                // Vòng chứa ngọn lửa lớn dần theo cấp (3 ngày -> đỏ, 7 ngày -> xanh, 30 ngày -> tím)
                val haloSizeDp = badgeTier?.badgeHaloSizeDp ?: 46
                val iconSizeDp = badgeTier?.badgeIconSizeDp ?: 24
                val iconWrap = FrameLayout(ctx).apply {
                    val size = (haloSizeDp * density).toInt()
                    layoutParams = LinearLayout.LayoutParams(size, size)
                    setBackgroundResource(R.drawable.bg_circle_avatar)
                    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, haloBgRes))
                }
                val icon = ImageView(ctx).apply {
                    val iconSize = (iconSizeDp * density).toInt()
                    layoutParams = FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
                    if (badgeTier != null) {
                        setImageResource(badgeTier.iconRes)
                        imageTintList = null
                        alpha = if (earned) 1f else 0.42f
                    } else {
                        setImageResource(R.drawable.ic_trophy_24)
                        imageTintList = ColorStateList.valueOf(
                            ContextCompat.getColor(
                                ctx,
                                if (earned) R.color.star_gold else R.color.text_secondary
                            )
                        )
                        alpha = if (earned) 1f else 0.45f
                    }
                }
                iconWrap.addView(icon)

                val tvTitle = TextView(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = (8 * density).toInt() }
                    gravity = Gravity.CENTER
                    text = badgeName
                    textSize = 13f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(ctx, titleColorRes))
                }

                val tvStatus = TextView(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = (4 * density).toInt() }
                    gravity = Gravity.CENTER
                    text = getString(if (earned) R.string.profile_badge_earned else R.string.profile_badge_locked)
                    textSize = 11f
                    setTypeface(typeface, if (earned) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(ContextCompat.getColor(ctx, statusColorRes))
                }

                inner.addView(iconWrap)
                inner.addView(tvTitle)
                inner.addView(tvStatus)
                card.addView(inner)
                row.addView(card)
            }

            if (rowItems.size == 1) {
                row.addView(View(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f).apply {
                        marginStart = (5 * density).toInt()
                    }
                })
            }

            container.addView(row)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
