package com.ute.co_study.model

data class LearningProgress(
    val currentStreak: Int,
    val longestStreak: Int,
    val completedSessions: Int,
    val badges: List<String>
)

/** Tính chuỗi học tập và huy hiệu từ các buổi học đã hoàn thành (theo ngày Việt Nam UTC+7). */
fun calculateLearningProgress(
    sessions: List<StudySession>,
    userId: Long,
    now: Long = System.currentTimeMillis()
): LearningProgress {
    val completed = sessions.filter {
        it.status == SessionStatus.COMPLETED && (it.ownerId == userId || it.partnerId == userId)
    }

    fun toDayNumber(timestamp: Long): Long = (timestamp + 7 * 3_600_000L) / 86_400_000L

    val today = toDayNumber(now)
    val studyDays = completed
        .map { toDayNumber(it.startAt + it.minutes * 60_000L) }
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
