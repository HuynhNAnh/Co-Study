package com.ute.co_study

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ute.co_study.data.CoStudyDatabase
import com.ute.co_study.model.ModerationAction
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.SkillProofStatus
import com.ute.co_study.repository.CoStudyRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModeratorRoomTest {

    private lateinit var db: CoStudyDatabase
    private lateinit var repo: CoStudyRepository

    @Before
    fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            CoStudyDatabase::class.java
        ).build()
        repo = CoStudyRepository(db.coStudyDao())
        repo.ensureModeratorDemoData()
    }

    @After
    fun close() {
        db.close()
    }

    @Test
    fun reportNeedInfoAndMultiStepHistoryPreserved() = runBlocking {
        val anh = repo.login("anh@costudy.local", "123456").id
        val binh = repo.login("binh@costudy.local", "123456").id
        val mod = repo.login("mod@costudy.local", "123456").id

        repo.createReport(anh, binh, "Gửi tin nhắn rác liên tục")
        val reportId = repo.allReports.first().first { it.reason == "Gửi tin nhắn rác liên tục" }.id

        repo.handleReport(mod, reportId, ReportStatus.IN_REVIEW, "Đang kiểm tra nội dung")
        repo.handleReport(mod, reportId, ReportStatus.NEED_INFO, "Yêu cầu bổ sung ảnh chụp")
        repo.handleReport(
            mod,
            reportId,
            ReportStatus.RESOLVED,
            "Đã cảnh báo và ẩn nội dung vi phạm",
            ModerationAction.WARNING_AND_HIDE
        )

        val updated = db.coStudyDao().getReportById(reportId)!!
        assertEquals(ReportStatus.RESOLVED, updated.status)
        assertEquals(ModerationAction.WARNING_AND_HIDE, updated.actionTaken)

        val histories = repo.getReportHistory(reportId).first()
        assertEquals(3, histories.size)
    }

    @Test
    fun escalateReturnByAdminAndResubmitFlow() = runBlocking {
        val anh = repo.login("anh@costudy.local", "123456").id
        val binh = repo.login("binh@costudy.local", "123456").id
        val mod = repo.login("mod@costudy.local", "123456").id
        val admin = repo.login("admin@costudy.local", "123456").id

        repo.createReport(anh, binh, "Vi phạm nghiêm trọng cần chuyển cấp")
        val reportId = repo.allReports.first().first { it.reason == "Vi phạm nghiêm trọng cần chuyển cấp" }.id

        repo.handleReport(mod, reportId, ReportStatus.ESCALATED, "Chuyển Admin xem xét")
        assertTrue(runCatching { repo.handleReport(mod, reportId, ReportStatus.RESOLVED, "Sai quyền") }.isFailure)

        repo.handleReport(admin, reportId, ReportStatus.ADMIN_NEED_INFO, "Cần thêm bằng chứng tái phạm")
        assertEquals(ReportStatus.ADMIN_NEED_INFO, db.coStudyDao().getReportById(reportId)!!.status)
        assertTrue(repo.allModerationNotifications.first().any { it.targetId == reportId && !it.isRead })

        // Sau khi Admin trả về, Kiểm duyệt viên phải bổ sung và chuyển lại chứ không tự đóng
        assertTrue(runCatching { repo.handleReport(mod, reportId, ReportStatus.RESOLVED, "Tự đóng") }.isFailure)
        repo.handleReport(mod, reportId, ReportStatus.ESCALATED, "Đã bổ sung đủ lịch sử vi phạm")
        repo.handleReport(admin, reportId, ReportStatus.RESOLVED, "Đã xử lý dứt điểm", ModerationAction.WARNING)

        assertEquals(ReportStatus.RESOLVED, db.coStudyDao().getReportById(reportId)!!.status)
    }

    @Test
    fun skillProofApproveUpdatesLearnerShareSkillsAndRejectWorks() = runBlocking {
        val mod = repo.login("mod@costudy.local", "123456").id
        val pendingProofs = repo.allSkillProofs.first().filter { it.status == SkillProofStatus.PENDING }
        assertTrue(pendingProofs.size >= 2)

        val firstProof = pendingProofs[0]
        val secondProof = pendingProofs[1]

        repo.reviewSkillProof(mod, firstProof.id, approve = true, note = "Minh chứng đầy đủ")
        assertEquals(SkillProofStatus.APPROVED, db.coStudyDao().getSkillProofById(firstProof.id)!!.status)
        assertTrue(runCatching { repo.reviewSkillProof(mod, firstProof.id, approve = false, note = "Duyệt lại") }.isFailure)

        val learner = db.coStudyDao().getAccountById(firstProof.learnerId)!!
        assertTrue(learner.shareSkills.contains(firstProof.skillName, ignoreCase = true))

        repo.reviewSkillProof(mod, secondProof.id, approve = false, note = "Thiếu đường dẫn xác minh")
        assertEquals(SkillProofStatus.REJECTED, db.coStudyDao().getSkillProofById(secondProof.id)!!.status)
    }

    @Test
    fun notificationsMarkReadAndMarkAllRead() = runBlocking {
        val unreadBefore = repo.allModerationNotifications.first().filter { !it.isRead }
        assertTrue(unreadBefore.isNotEmpty())

        repo.markNotificationRead(unreadBefore.first().id)
        val afterOne = repo.allModerationNotifications.first().filter { !it.isRead }
        assertEquals(unreadBefore.size - 1, afterOne.size)

        repo.markAllNotificationsRead()
        val afterAll = repo.allModerationNotifications.first().filter { !it.isRead }
        assertEquals(0, afterAll.size)
    }
}
