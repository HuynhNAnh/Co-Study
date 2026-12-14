package com.ute.co_study

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ute.co_study.data.CoStudyDatabase
import com.ute.co_study.model.ModerationAction
import com.ute.co_study.model.NotificationTargetType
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

    @Test
    fun learnerSubmitSkillProofRequiresApprovalAndSyncsToModerator() = runBlocking {
        val anhAccount = repo.login("anh@costudy.local", "123456")
        val anh = anhAccount.id
        val mod = repo.login("mod@costudy.local", "123456").id

        // Không được tự chèn kỹ năng chia sẻ mới khi sửa hồ sơ mà chưa qua duyệt minh chứng
        assertTrue(
            runCatching {
                repo.updateProfile(
                    actorId = anh,
                    fullName = anhAccount.fullName,
                    bio = anhAccount.bio,
                    shareSkills = "${anhAccount.shareSkills}, Python",
                    learnSkills = anhAccount.learnSkills,
                    avatarPath = anhAccount.avatarPath
                )
            }.isFailure
        )

        // Không được nộp minh chứng cho kỹ năng đã có trong danh sách chia sẻ
        assertTrue(
            runCatching {
                repo.submitSkillProof(anh, "Kotlin", "Chứng chỉ trùng", "Đã có sẵn", "")
            }.isFailure
        )

        // Gửi minh chứng kỹ năng mới kèm ảnh đính kèm -> tạo hồ sơ PENDING & thông báo Mod
        val proofId = repo.submitSkillProof(
            actorId = anh,
            skillName = "Python",
            title = "Chứng chỉ lập trình Python cơ bản",
            evidenceDetail = "Hoàn thành khóa học Python Data Structures và đính kèm ảnh chứng chỉ.",
            attachmentPath = "/data/user/0/com.ute.co_study/files/skill_proof_test.jpg"
        )
        val created = db.coStudyDao().getSkillProofById(proofId)!!
        assertEquals(SkillProofStatus.PENDING, created.status)
        assertEquals("/data/user/0/com.ute.co_study/files/skill_proof_test.jpg", created.attachmentPath)
        assertTrue(
            repo.allModerationNotifications.first().any {
                it.targetType == NotificationTargetType.SKILL_PROOF && it.targetId == proofId && !it.isRead
            }
        )

        // Chặn nộp trùng minh chứng đang chờ duyệt cho cùng 1 kỹ năng
        assertTrue(
            runCatching {
                repo.submitSkillProof(anh, "Python", "Nộp trùng", "Chi tiết khác", "")
            }.isFailure
        )

        // Khi Kiểm duyệt viên duyệt -> tự động cộng kỹ năng vào shareSkills của Học viên
        repo.reviewSkillProof(mod, proofId, approve = true, note = "Ảnh chứng chỉ rõ ràng, hợp lệ")
        val updatedAnh = db.coStudyDao().getAccountById(anh)!!
        assertTrue(updatedAnh.shareSkills.contains("Python", ignoreCase = true))
    }
}
