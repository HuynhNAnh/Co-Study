package com.ute.co_study

import com.ute.co_study.model.ModerationAction
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.SkillProofStatus
import com.ute.co_study.model.StudySession
import com.ute.co_study.model.calculateLearningProgress
import com.ute.co_study.utils.toModerationActionLabel
import com.ute.co_study.utils.toProofStatusLabel
import com.ute.co_study.utils.toStatusLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class ModeratorLogicTest {

    @Test
    fun moderationStatusAndActionLabelsAreMapped() {
        assertEquals("Chờ User bổ sung", ReportStatus.NEED_INFO.toStatusLabel())
        assertEquals("Admin yêu cầu bổ sung", ReportStatus.ADMIN_NEED_INFO.toStatusLabel())
        assertEquals("Cảnh báo tài khoản", ModerationAction.WARNING.toModerationActionLabel())
        assertEquals("Ẩn nội dung vi phạm", ModerationAction.HIDE_CONTENT.toModerationActionLabel())
        assertEquals("Cảnh báo & Ẩn nội dung", ModerationAction.WARNING_AND_HIDE.toModerationActionLabel())
        assertEquals("Chờ duyệt", SkillProofStatus.PENDING.toProofStatusLabel())
        assertEquals("Đã duyệt", SkillProofStatus.APPROVED.toProofStatusLabel())
        assertEquals("Đã từ chối", SkillProofStatus.REJECTED.toProofStatusLabel())
    }

    @Test
    fun futureCompletedSessionIsIgnoredInStreakLookup() {
        val dayMs = 86_400_000L
        val now = 20 * dayMs
        val sessions = listOf(
            StudySession(
                id = 1L,
                ownerId = 1L,
                partnerId = 2L,
                subject = "Kotlin",
                startAt = 20 * dayMs - 3_600_000L,
                minutes = 60,
                place = "Thư viện",
                status = SessionStatus.COMPLETED
            ),
            StudySession(
                id = 2L,
                ownerId = 1L,
                partnerId = 2L,
                subject = "SQL",
                startAt = 22 * dayMs,
                minutes = 60,
                place = "Phòng B1",
                status = SessionStatus.COMPLETED
            )
        )

        val result = calculateLearningProgress(sessions, userId = 1L, now = now)
        assertEquals(1, result.currentStreak)
        assertEquals(2, result.completedSessions)
    }
}
