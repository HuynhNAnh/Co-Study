package com.ute.co_study.ui.learner

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.ute.co_study.R
import com.ute.co_study.model.LearningProgress
import com.ute.co_study.model.SystemConfig
import com.ute.co_study.model.WeekDayProgress

/**
 * Cấp độ tiến hóa ngọn lửa theo số ngày chuỗi:
 * Đốm nhỏ (0) -> Lửa vàng ấm (1-2) -> Lửa đỏ rực (3-6) -> Lửa xanh siêu nhiệt (7-29) -> Lửa tím cực đại (30+).
 */
data class FlameTierStyle(
    val level: Int,
    @param:StringRes val nameRes: Int,
    @param:DrawableRes val iconRes: Int,
    @param:DrawableRes val heroBgRes: Int,
    val heroIconSizeDp: Int,
    val badgeIconSizeDp: Int,
    val badgeHaloSizeDp: Int,
    @param:ColorRes val accentColorRes: Int,
    @param:ColorRes val badgeBgColorRes: Int,
    @param:ColorRes val badgeBorderColorRes: Int,
    @param:ColorRes val badgeHaloColorRes: Int,
    @param:ColorRes val badgeTitleColorRes: Int
)

/**
 * Tiện ích hiển thị dải 7 ngày (T2..CN), tiến hóa ngọn lửa theo nhiệt độ/kích thước
 * và thông điệp truyền động lực cho thẻ Chuỗi học tập ở Trang chủ và Cá nhân.
 */
object StreakUiHelper {

    private val TIER_0 = FlameTierStyle(
        level = 0,
        nameRes = R.string.streak_tier_0_name,
        iconRes = R.drawable.ic_flame_tier_0_spark,
        heroBgRes = R.drawable.bg_streak_hero_tier_0,
        heroIconSizeDp = 22,
        badgeIconSizeDp = 20,
        badgeHaloSizeDp = 42,
        accentColorRes = R.color.flame_t0_accent,
        badgeBgColorRes = R.color.streak_bg,
        badgeBorderColorRes = R.color.streak_border,
        badgeHaloColorRes = R.color.profile_time_bg,
        badgeTitleColorRes = R.color.streak_text
    )

    private val TIER_1 = FlameTierStyle(
        level = 1,
        nameRes = R.string.streak_tier_1_name,
        iconRes = R.drawable.ic_flame_tier_1_yellow,
        heroBgRes = R.drawable.bg_streak_hero_tier_1,
        heroIconSizeDp = 26,
        badgeIconSizeDp = 22,
        badgeHaloSizeDp = 44,
        accentColorRes = R.color.flame_t1_accent,
        badgeBgColorRes = R.color.streak_bg,
        badgeBorderColorRes = R.color.streak_border,
        badgeHaloColorRes = R.color.profile_time_bg,
        badgeTitleColorRes = R.color.streak_text
    )

    private val TIER_2 = FlameTierStyle(
        level = 2,
        nameRes = R.string.streak_tier_2_name,
        iconRes = R.drawable.ic_flame_tier_2_red,
        heroBgRes = R.drawable.bg_streak_hero_tier_2,
        heroIconSizeDp = 30,
        badgeIconSizeDp = 26,
        badgeHaloSizeDp = 46,
        accentColorRes = R.color.flame_t2_accent,
        badgeBgColorRes = R.color.flame_t2_bg,
        badgeBorderColorRes = R.color.flame_t2_border,
        badgeHaloColorRes = R.color.flame_t2_halo,
        badgeTitleColorRes = R.color.flame_t2_text
    )

    private val TIER_3 = FlameTierStyle(
        level = 3,
        nameRes = R.string.streak_tier_3_name,
        iconRes = R.drawable.ic_flame_tier_3_blue,
        heroBgRes = R.drawable.bg_streak_hero_tier_3,
        heroIconSizeDp = 34,
        badgeIconSizeDp = 30,
        badgeHaloSizeDp = 50,
        accentColorRes = R.color.flame_t3_accent,
        badgeBgColorRes = R.color.flame_t3_bg,
        badgeBorderColorRes = R.color.flame_t3_border,
        badgeHaloColorRes = R.color.flame_t3_halo,
        badgeTitleColorRes = R.color.flame_t3_text
    )

    private val TIER_4 = FlameTierStyle(
        level = 4,
        nameRes = R.string.streak_tier_4_name,
        iconRes = R.drawable.ic_flame_tier_4_violet,
        heroBgRes = R.drawable.bg_streak_hero_tier_4,
        heroIconSizeDp = 38,
        badgeIconSizeDp = 34,
        badgeHaloSizeDp = 54,
        accentColorRes = R.color.flame_t4_accent,
        badgeBgColorRes = R.color.flame_t4_bg,
        badgeBorderColorRes = R.color.flame_t4_border,
        badgeHaloColorRes = R.color.flame_t4_halo,
        badgeTitleColorRes = R.color.flame_t4_text
    )

    /** Trả về cấp độ lửa tương ứng với số ngày chuỗi hiện tại. */
    fun resolveTierForStreak(streakDays: Int): FlameTierStyle = when {
        streakDays >= 30 -> TIER_4
        streakDays >= 7 -> TIER_3
        streakDays >= 3 -> TIER_2
        streakDays >= 1 -> TIER_1
        else -> TIER_0
    }

    /** Trả về cấp độ lửa đặc trưng cho từng huy hiệu chuỗi (3 -> đỏ, 7 -> xanh, 30 -> tím). */
    fun resolveTierForBadge(badgeName: String): FlameTierStyle? {
        if (!badgeName.contains("Chuỗi", ignoreCase = true)) return null
        val days = Regex("\\d+").find(badgeName)?.value?.toIntOrNull() ?: 3
        return when {
            days >= 30 -> TIER_4
            days >= 7 -> TIER_3
            days >= 3 -> TIER_2
            else -> TIER_1
        }
    }

    /** Áp dụng biểu tượng lửa & kích thước tiến hóa vào ImageView trong vòng hào quang của thẻ Streak. */
    fun applyHeroFlameIcon(iconView: ImageView, tier: FlameTierStyle) {
        val density = iconView.resources.displayMetrics.density
        val sizePx = (tier.heroIconSizeDp * density).toInt()
        val params = iconView.layoutParams
        if (params is FrameLayout.LayoutParams) {
            params.width = sizePx
            params.height = sizePx
            params.gravity = Gravity.CENTER
            iconView.layoutParams = params
        } else {
            iconView.layoutParams = FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER)
        }
        iconView.imageTintList = null
        iconView.setImageResource(tier.iconRes)
    }

    fun buildStreakSubtitle(ctx: Context, progress: LearningProgress, weekDays: List<WeekDayProgress>): String {
        val studiedToday = weekDays.any { it.isToday && it.studied }
        return when {
            studiedToday -> ctx.getString(R.string.streak_hero_subtitle_done_today)
            progress.currentStreak > 0 -> ctx.getString(R.string.streak_hero_subtitle_active)
            else -> ctx.getString(R.string.streak_hero_subtitle_empty)
        }
    }

    fun buildNextMilestoneText(
        ctx: Context,
        progress: LearningProgress,
        config: SystemConfig? = null
    ): String {
        val milestones = config?.let {
            listOf(it.streakMilestone1, it.streakMilestone2, it.streakMilestone3)
        } ?: listOf(3, 7, 30)
        val nextMilestone = milestones.firstOrNull { progress.currentStreak < it }
        return if (nextMilestone != null) {
            val remaining = (nextMilestone - progress.currentStreak).coerceAtLeast(1)
            ctx.getString(R.string.streak_milestone_next, remaining, nextMilestone)
        } else {
            ctx.getString(R.string.streak_milestone_max)
        }
    }

    fun renderHeroWeekDots(
        container: LinearLayout,
        weekDays: List<WeekDayProgress>,
        tier: FlameTierStyle = TIER_1
    ) {
        val ctx = container.context
        val density = ctx.resources.displayMetrics.density
        val dotSize = (32 * density).toInt()
        val iconPad = (6 * density).toInt()
        val labelMarginTop = (6 * density).toInt()
        val accentColor = ContextCompat.getColor(ctx, tier.accentColorRes)
        val labels = listOf(
            ctx.getString(R.string.day_mon),
            ctx.getString(R.string.day_tue),
            ctx.getString(R.string.day_wed),
            ctx.getString(R.string.day_thu),
            ctx.getString(R.string.day_fri),
            ctx.getString(R.string.day_sat),
            ctx.getString(R.string.day_sun)
        )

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
                        setBackgroundResource(R.drawable.bg_streak_dot_hero_done)
                        setImageResource(R.drawable.ic_check_white)
                        imageTintList = ColorStateList.valueOf(accentColor)
                        elevation = 3f * density
                    }
                    day.isToday -> {
                        setBackgroundResource(R.drawable.bg_streak_dot_hero_today)
                        setImageResource(tier.iconRes)
                        imageTintList = null
                        elevation = 2f * density
                    }
                    else -> {
                        setBackgroundResource(R.drawable.bg_streak_dot_hero_empty)
                        setImageDrawable(null)
                    }
                }
            }

            val tvDay = TextView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = labelMarginTop }
                text = labels.getOrElse(index) { "" }
                textSize = 11f
                when {
                    day.isToday -> {
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(ContextCompat.getColor(ctx, R.color.streak_hero_gold))
                    }
                    day.studied -> {
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(ContextCompat.getColor(ctx, R.color.white))
                    }
                    else -> {
                        setTextColor(ContextCompat.getColor(ctx, R.color.streak_hero_sub))
                    }
                }
            }

            col.addView(circle)
            col.addView(tvDay)
            container.addView(col)
        }
    }
}
