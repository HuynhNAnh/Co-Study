package com.ute.co_study.model

data class LearningProgress(
    val currentStreak: Int,
    val longestStreak: Int,
    val completedSessions: Int,
    val badges: List<String>,
    val totalStudyMinutes: Int = 0
)

data class LearnerLevelInfo(
    val level: Int,
    val progressPercent: Int,
    val currentXp: Int,
    val nextLevelXp: Int
)

data class WeekDayProgress(
    val dayIndex: Int,
    val studied: Boolean,
    val isToday: Boolean
)

val ALL_LEARNING_BADGES = listOf(
    "Chuỗi 3 ngày",
    "Chuỗi 7 ngày",
    "Chuỗi 30 ngày",
    "5 buổi cùng bạn"
)

fun buildLearningBadges(config: SystemConfig? = null): List<String> {
    val m1 = config?.streakMilestone1 ?: 3
    val m2 = config?.streakMilestone2 ?: 7
    val m3 = config?.streakMilestone3 ?: 30
    val partnerCount = config?.partnerSessionBadgeCount ?: 5
    return listOf(
        "Chuỗi $m1 ngày",
        "Chuỗi $m2 ngày",
        "Chuỗi $m3 ngày",
        "$partnerCount buổi cùng bạn"
    )
}

private fun toVietnamDayNumber(timestamp: Long): Long = (timestamp + 7 * 3_600_000L) / 86_400_000L

/** Tính chuỗi học tập và huy hiệu từ các buổi học đã hoàn thành (theo ngày Việt Nam UTC+7). */
fun calculateLearningProgress(
    sessions: List<StudySession>,
    userId: Long,
    now: Long = System.currentTimeMillis(),
    config: SystemConfig? = null
): LearningProgress {
    val completed = sessions.filter {
        it.status == SessionStatus.COMPLETED && (it.ownerId == userId || it.partnerId == userId)
    }

    val today = toVietnamDayNumber(now)
    val studyDays = completed
        .map { toVietnamDayNumber(it.startAt + it.minutes * 60_000L) }
        .filter { it <= today }
        .distinct()
        .sorted()

    var longest = 0
    var streak = 0
    var previous = Long.MIN_VALUE
    for (day in studyDays) {
        streak = if (day == previous + 1) streak + 1 else 1
        if (streak > longest) longest = streak
        previous = day
    }

    var current = 0
    val lastDay = studyDays.lastOrNull()
    if (lastDay == today || lastDay == today - 1) {
        var expected = lastDay
        for (day in studyDays.asReversed()) {
            if (day != expected) break
            current++
            expected--
        }
    }

    val milestones = config?.let {
        listOf(it.streakMilestone1, it.streakMilestone2, it.streakMilestone3)
    } ?: listOf(3, 7, 30)
    val partnerThreshold = config?.partnerSessionBadgeCount ?: 5

    val badges = mutableListOf<String>()
    milestones.forEach { milestone ->
        if (longest >= milestone) badges.add("Chuỗi $milestone ngày")
    }
    val hasEnoughWithSamePartner = completed
        .groupBy { if (it.ownerId == userId) it.partnerId else it.ownerId }
        .any { it.value.size >= partnerThreshold }
    if (hasEnoughWithSamePartner) {
        badges.add("$partnerThreshold buổi cùng bạn")
    }

    return LearningProgress(
        currentStreak = current,
        longestStreak = longest,
        completedSessions = completed.size,
        badges = badges,
        totalStudyMinutes = completed.sumOf { it.minutes }
    )
}

/** Tính cấp độ học tập (Level & %) từ tiến độ thực tế của học viên. */
fun calculateLevelInfo(progress: LearningProgress): LearnerLevelInfo {
    val xpPerLevel = 180
    val totalXp = progress.completedSessions * 40 +
        progress.longestStreak * 25 +
        progress.badges.size * 60 +
        (progress.totalStudyMinutes / 10) * 3
    val level = (totalXp / xpPerLevel) + 1
    val currentXp = totalXp % xpPerLevel
    val progressPercent = ((currentXp * 100) / xpPerLevel).coerceIn(0, 99)
    return LearnerLevelInfo(
        level = level,
        progressPercent = progressPercent,
        currentXp = currentXp,
        nextLevelXp = xpPerLevel
    )
}

/** Tính mức độ hoàn thiện hồ sơ cá nhân (%) dựa trên 5 trường thông tin cốt lõi. */
fun calculateProfileCompletionPercent(account: Account?): Int {
    if (account == null) return 0
    var score = 0
    if (account.fullName.isNotBlank()) score += 20
    if (account.bio.isNotBlank()) score += 20
    if (account.shareSkills.isNotBlank()) score += 20
    if (account.learnSkills.isNotBlank()) score += 20
    if (account.avatarPath.isNotBlank()) score += 20
    return score
}

/** Định dạng tổng thời lượng học gọn gàng (ví dụ: 4g 30p, 45p). */
fun formatStudyDuration(totalMinutes: Int): String {
    if (totalMinutes <= 0) return "0p"
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        hours > 0 && mins > 0 -> "${hours}g ${mins}p"
        hours > 0 -> "${hours}g"
        else -> "${mins}p"
    }
}

/** Trả về trạng thái 7 ngày (T2..CN) trong tuần hiện tại theo giờ Việt Nam (UTC+7). */
fun calculateWeekProgress(
    sessions: List<StudySession>,
    userId: Long,
    now: Long = System.currentTimeMillis()
): List<WeekDayProgress> {
    val today = toVietnamDayNumber(now)
    // 1970-01-01 là Thứ 5 (index 3 nếu T2 = 0)
    val todayIndexInWeek = ((today + 3) % 7 + 7).toInt() % 7
    val mondayDayNumber = today - todayIndexInWeek

    val completedDaySet = sessions
        .asSequence()
        .filter { it.status == SessionStatus.COMPLETED && (it.ownerId == userId || it.partnerId == userId) }
        .map { toVietnamDayNumber(it.startAt + it.minutes * 60_000L) }
        .toSet()

    return (0..6).map { offset ->
        val dayNum = mondayDayNumber + offset
        WeekDayProgress(
            dayIndex = offset,
            studied = dayNum in completedDaySet,
            isToday = offset == todayIndexInWeek
        )
    }
}
