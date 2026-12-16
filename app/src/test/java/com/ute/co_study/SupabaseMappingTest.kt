package com.ute.co_study

import com.google.gson.Gson
import com.ute.co_study.data.remote.AccountRowDto
import com.ute.co_study.data.remote.AuditLogRowDto
import com.ute.co_study.data.remote.ChatMessageRowDto
import com.ute.co_study.data.remote.ConnectionRowDto
import com.ute.co_study.data.remote.ModerationNotificationRowDto
import com.ute.co_study.data.remote.ReportHistoryRowDto
import com.ute.co_study.data.remote.ReportRowDto
import com.ute.co_study.data.remote.ReviewRowDto
import com.ute.co_study.data.remote.SkillProofRowDto
import com.ute.co_study.data.remote.SkillRowDto
import com.ute.co_study.data.remote.StudySessionRowDto
import com.ute.co_study.data.remote.SupabaseConfig
import com.ute.co_study.data.remote.SupabaseRemoteDataSource
import com.ute.co_study.data.remote.SystemConfigDto
import com.ute.co_study.data.remote.toDto
import com.ute.co_study.data.remote.toEntity
import com.ute.co_study.data.remote.toInsertDto
import com.ute.co_study.model.Account
import com.ute.co_study.model.AuditLog
import com.ute.co_study.model.ChatMessage
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.ModerationAction
import com.ute.co_study.model.ModerationNotification
import com.ute.co_study.model.NotificationTargetType
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportHistory
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.Review
import com.ute.co_study.model.Role
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.Skill
import com.ute.co_study.model.SkillProof
import com.ute.co_study.model.SkillProofStatus
import com.ute.co_study.model.StudySession
import com.ute.co_study.model.SystemConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseMappingTest {

    private val gson = Gson()

    @Test
    fun supabaseConfigDetectsConfiguredAndPlaceholderValues() {
        val empty = SupabaseConfig("", "")
        assertFalse(empty.isConfigured)

        val placeholder = SupabaseConfig("https://YOUR_PROJECT_REF.supabase.co", "YOUR_SUPABASE_KEY")
        assertFalse(placeholder.isConfigured)

        val valid = SupabaseConfig("https://abcd1234.supabase.co/", "sb_publishable_demo_key_123")
        assertTrue(valid.isConfigured)
        assertEquals("https://abcd1234.supabase.co/", valid.retrofitBaseUrl)
        assertEquals(
            "https://abcd1234.supabase.co/storage/v1/object/public/costudy-media",
            valid.storagePublicBaseUrl
        )
        assertEquals(
            "wss://abcd1234.supabase.co/realtime/v1/websocket?apikey=sb_publishable_demo_key_123&vsn=1.0.0",
            valid.realtimeWebSocketUrl
        )
    }

    @Test
    fun insertDtosOmitIdFieldAndUseSnakeCaseColumns() {
        val accountJson = gson.toJson(
            Account(
                id = 0L,
                email = "anh@costudy.local",
                password = "123456",
                fullName = "Huỳnh Ngọc Anh",
                role = Role.LEARNER,
                shareSkills = "Kotlin",
                learnSkills = "SQL",
                lockReason = "",
                avatarPath = "https://abcd.supabase.co/storage/v1/object/public/costudy-media/avatars/a.jpg"
            ).toInsertDto()
        )
        assertFalse("Insert DTO không được chứa trường id", accountJson.contains("\"id\""))
        assertTrue(accountJson.contains("\"full_name\""))
        assertTrue(accountJson.contains("\"share_skills\""))
        assertTrue(accountJson.contains("\"learn_skills\""))
        assertTrue(accountJson.contains("\"lock_reason\""))
        assertTrue(accountJson.contains("\"avatar_path\""))

        val proofJson = gson.toJson(
            SkillProof(
                learnerId = 1L,
                skillName = "Python",
                title = "Chứng chỉ",
                evidenceDetail = "Chi tiết",
                attachmentPath = "https://abcd.supabase.co/storage/v1/object/public/costudy-media/skill-proofs/p.jpg",
                createdAt = 1_700_000_000_000L
            ).toInsertDto()
        )
        assertFalse(proofJson.contains("\"id\""))
        assertTrue(proofJson.contains("\"learner_id\""))
        assertTrue(proofJson.contains("\"attachment_path\""))
    }

    @Test
    fun allTwelveTableDtosRoundTripCleanly() {
        val account = AccountRowDto(
            id = 1L,
            email = "anh@costudy.local",
            password = "123456",
            fullName = "Huỳnh Ngọc Anh",
            role = Role.LEARNER,
            bio = "Bio",
            shareSkills = "Kotlin",
            learnSkills = "SQL",
            blocked = false,
            lockReason = "",
            avatarPath = "https://example.supabase.co/a.jpg"
        ).toEntity()
        assertEquals("Huỳnh Ngọc Anh", account.fullName)
        assertEquals("https://example.supabase.co/a.jpg", account.avatarPath)

        assertEquals(Skill(2L, "Kotlin"), SkillRowDto(2L, "Kotlin").toEntity())
        assertEquals(
            Connection(3L, 1L, 2L, ConnectionStatus.ACCEPTED),
            ConnectionRowDto(3L, 1L, 2L, ConnectionStatus.ACCEPTED).toEntity()
        )
        assertEquals(
            StudySession(4L, 1L, 2L, "SQL", 1000L, 60, "Meet", SessionStatus.CONFIRMED),
            StudySessionRowDto(4L, 1L, 2L, "SQL", 1000L, 60, "Meet", SessionStatus.CONFIRMED).toEntity()
        )
        assertEquals(
            ChatMessage(5L, 1L, 2L, "Xin chào", 2000L),
            ChatMessageRowDto(5L, 1L, 2L, "Xin chào", 2000L).toEntity()
        )
        assertEquals(
            Report(6L, 1L, 2L, "Spam", ReportStatus.ESCALATED, "Note", "Spam", "Ev", ModerationAction.WARNING, 3000L),
            ReportRowDto(6L, 1L, 2L, "Spam", ReportStatus.ESCALATED, "Note", "Spam", "Ev", ModerationAction.WARNING, 3000L).toEntity()
        )
        assertEquals(
            ReportHistory(7L, 6L, 3L, "Bùi Tá Lanh", Role.MODERATOR, ReportStatus.ESCALATED, ModerationAction.NONE, "Chuyển cấp", 4000L),
            ReportHistoryRowDto(7L, 6L, 3L, "Bùi Tá Lanh", Role.MODERATOR, ReportStatus.ESCALATED, ModerationAction.NONE, "Chuyển cấp", 4000L).toEntity()
        )
        assertEquals(
            SkillProof(8L, 1L, "Python", "Tiêu đề", "Bằng chứng", "https://example.supabase.co/p.jpg", SkillProofStatus.PENDING, "", "", 5000L),
            SkillProofRowDto(8L, 1L, "Python", "Tiêu đề", "Bằng chứng", "https://example.supabase.co/p.jpg", SkillProofStatus.PENDING, "", "", 5000L).toEntity()
        )
        assertEquals(
            ModerationNotification(9L, "Tiêu đề", "Nội dung", NotificationTargetType.REPORT, 6L, false, 6000L),
            ModerationNotificationRowDto(9L, "Tiêu đề", "Nội dung", NotificationTargetType.REPORT, 6L, false, 6000L).toEntity()
        )
        assertEquals(
            Review(10L, 4L, 1L, 5, "Tốt"),
            ReviewRowDto(10L, 4L, 1L, 5, "Tốt").toEntity()
        )
        val config = SystemConfig(1L, 12, 30, 24, 3, 7, 30, 5, 168)
        assertEquals(config, gson.fromJson(gson.toJson(config.toDto()), SystemConfigDto::class.java).toEntity())
        assertEquals(
            AuditLog(11L, 4L, "Admin", "Khóa", "Target", "Lý do", 7000L),
            AuditLogRowDto(11L, 4L, "Admin", "Khóa", "Target", "Lý do", 7000L).toEntity()
        )
    }

    @Test
    fun httpErrorMapperFormatsConflictAndAuthErrorsInVietnamese() {
        val conflict = SupabaseRemoteDataSource.mapHttpError(409, """{"code":"23505"}""")
        assertTrue(conflict.contains("tồn tại", ignoreCase = true))

        val authErr = SupabaseRemoteDataSource.mapHttpError(401, "Invalid API key")
        assertTrue(authErr.contains("SUPABASE_ANON_KEY"))

        val notFound = SupabaseRemoteDataSource.mapHttpError(404, "Not found")
        assertTrue(notFound.contains("supabase_schema.sql"))
    }
}
