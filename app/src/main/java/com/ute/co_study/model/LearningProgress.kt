package com.ute.co_study.model

data class LearningProgress(
    val currentStreak: Int,
    val longestStreak: Int,
    val completedSessions: Int,
    val badges: List<String>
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

private fun toVietnamDayNumber(timestamp: Long): Long = (timestamp + 7 * 3_600_000L) / 86_400_000L

/** Tính chuỗi học tập và huy hiệu từ các buổi học đã hoàn thành (theo ngày Việt Nam UTC+7). */
fun calculateLearningProgress(
    sessions: List<StudySession>,
    userId: Long,
    now: Long = System.currentTimeMillis()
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

    val badges = mutableListOf<String>()
    listOf(3, 7, 30).forEach { milestone ->
        if (longest >= milestone) badges.add("Chuỗi $milestone ngày")
    }
    val hasFiveWithSamePartner = completed
        .groupBy { if (it.ownerId == userId) it.partnerId else it.ownerId }
        .any { it.value.size >= 5 }
    if (hasFiveWithSamePartner) {
        badges.add("5 buổi cùng bạn")
    }

    return LearningProgress(
        currentStreak = current,
        longestStreak = longest,
        completedSessions = completed.size,
        badges = badges
    )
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
