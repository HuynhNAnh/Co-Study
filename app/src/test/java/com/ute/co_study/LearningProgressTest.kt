package com.ute.co_study

import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.StudySession
import com.ute.co_study.model.calculateLearningProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningProgressTest {

    private fun completedSession(day: Long, id: Long = day): StudySession = StudySession(
        id = id,
        ownerId = 1L,
        partnerId = 2L,
        subject = "Kotlin",
        startAt = day * 86_400_000L,
        minutes = 60,
        place = "Thư viện",
        status = SessionStatus.COMPLETED
    )

    @Test
    fun duplicateDayDoesNotIncreaseStreak() {
        val sessions = listOf(
            completedSession(10),
            completedSession(11),
            completedSession(11, id = 50),
            completedSession(12)
        )
        val result = calculateLearningProgress(sessions, userId = 1L, now = 12 * 86_400_000L)
        assertEquals(3, result.currentStreak)
        assertEquals(3, result.longestStreak)
        assertEquals(4, result.completedSessions)
        assertTrue(result.badges.contains("Chuỗi 3 ngày"))
    }

    @Test
    fun missingDayBreaksCurrentStreakButKeepsLongest() {
        val sessions = listOf(
            completedSession(10),
            completedSession(11),
            completedSession(12)
        )
        val result = calculateLearningProgress(sessions, userId = 1L, now = 15 * 86_400_000L)
        assertEquals(0, result.currentStreak)
        assertEquals(3, result.longestStreak)
    }

    @Test
    fun unrelatedAndCanceledSessionsDoNotCount() {
        val sessions = listOf(
            completedSession(10).copy(ownerId = 3L, partnerId = 4L),
            completedSession(11).copy(status = SessionStatus.CANCELED)
        )
        val result = calculateLearningProgress(sessions, userId = 1L, now = 12 * 86_400_000L)
        assertEquals(0, result.completedSessions)
        assertEquals(0, result.currentStreak)
    }
}
