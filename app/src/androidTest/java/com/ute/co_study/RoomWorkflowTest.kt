package com.ute.co_study

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ute.co_study.data.CoStudyDatabase
import com.ute.co_study.model.ReportCategory
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.Role
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.SystemConfig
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
class RoomWorkflowTest {

    private lateinit var db: CoStudyDatabase
    private lateinit var repo: CoStudyRepository

    @Before
    fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            CoStudyDatabase::class.java
        ).build()
        repo = CoStudyRepository(db.coStudyDao())
        repo.seedDefaultDataIfEmpty()
    }

    @After
    fun close() {
        db.close()
    }

    @Test
    fun roleBasedLoginReturnsCorrectRoles() = runBlocking {
        val learner = repo.login("anh@costudy.local", "123456")
        val moderator = repo.login("mod@costudy.local", "123456")
        val admin = repo.login("admin@costudy.local", "123456")

        assertEquals(Role.LEARNER, learner.role)
        assertEquals(Role.MODERATOR, moderator.role)
        assertEquals(Role.ADMIN, admin.role)
    }

    @Test
    fun connectionAndChatAreEnforcedAndShared() = runBlocking {
        val anh = repo.login("anh@costudy.local", "123456").id
        val binh = repo.login("binh@costudy.local", "123456").id

        repo.sendConnectionRequest(anh, binh)
        assertTrue(runCatching { repo.sendMessage(anh, binh, "Chưa kết nối") }.isFailure)
        assertTrue(runCatching { repo.respondConnection(anh, binh, accept = true) }.isFailure)

        repo.respondConnection(binh, anh, accept = true)
        repo.sendMessage(anh, binh, "Cùng học Room nhé")

        val messages = repo.getMessagesBetween(anh, binh).first()
        assertEquals("Cùng học Room nhé", messages.single().content)
    }

    @Test
    fun adminPermissionsBlockAndSkillCrudWork() = runBlocking {
        val anh = repo.login("anh@costudy.local", "123456").id
        val admin = repo.login("admin@costudy.local", "123456").id

        assertTrue(runCatching { repo.addSkill(anh, "Sai quyền") }.isFailure)
        assertTrue(runCatching { repo.registerLearner("Trùng", "anh@costudy.local", "123456") }.isFailure)

        val mod = repo.login("mod@costudy.local", "123456").id

        repo.toggleBlockAccount(admin, anh, "Spam tin nhắn quảng cáo")
        val lockedLearner = repo.login("anh@costudy.local", "123456")
        assertTrue(lockedLearner.blocked)
        assertEquals("Spam tin nhắn quảng cáo", lockedLearner.lockReason)
        // Tài khoản bị khóa vẫn không thể thực hiện thao tác học tập bình thường
        assertTrue(runCatching { repo.updateProfile(anh, "Anh", "", "", "", "") }.isFailure)

        // Học viên gửi giải trình -> không cho gửi trùng -> Admin chấp nhận & mở khóa
        val appealId = repo.submitLockAppeal(anh, "Em đã xóa nội dung và cam kết không tái phạm")
        val appealReport = db.coStudyDao().getReportById(appealId)!!
        assertEquals(ReportCategory.LOCK_APPEAL, appealReport.category)
        assertEquals(ReportStatus.ESCALATED, appealReport.status)
        assertTrue(runCatching { repo.submitLockAppeal(anh, "Gửi trùng giải trình") }.isFailure)

        repo.resolveAppealAndUnlock(admin, appealId, "Chấp nhận giải trình và mở khóa")
        val unlockedLearner = repo.login("anh@costudy.local", "123456")
        assertTrue(!unlockedLearner.blocked)
        assertEquals("", unlockedLearner.lockReason)

        // Kiểm duyệt viên bị khóa vẫn bị chặn ngay từ màn Đăng nhập
        repo.toggleBlockAccount(admin, mod, "Tạm khóa kiểm duyệt")
        assertTrue(runCatching { repo.login("mod@costudy.local", "123456") }.isFailure)
        repo.toggleBlockAccount(admin, mod, "Mở khóa kiểm duyệt")

        repo.addSkill(admin, "Jetpack Room")
        val added = repo.allSkills.first().first { it.name == "Jetpack Room" }
        repo.updateSkill(admin, added, "Room ORM")
        val updated = repo.allSkills.first().first { it.id == added.id }
        assertEquals("Room ORM", updated.name)
        repo.deleteSkill(admin, updated)
        assertTrue(repo.allSkills.first().none { it.id == added.id })
    }

    @Test
    fun studySessionLifecycleAndUniqueReview() = runBlocking {
        val anh = repo.login("anh@costudy.local", "123456").id
        val binh = repo.login("binh@costudy.local", "123456").id

        repo.sendConnectionRequest(anh, binh)
        repo.respondConnection(binh, anh, accept = true)
        repo.proposeSession(anh, binh, "Kotlin", System.currentTimeMillis() + 86_400_000L, 60, "Thư viện")

        val sessionId = repo.allSessions.first().single().id
        assertTrue(runCatching { repo.updateSessionStatus(anh, sessionId, "accept") }.isFailure)

        repo.updateSessionStatus(binh, sessionId, "accept")
        assertTrue(runCatching { repo.updateSessionStatus(anh, sessionId, "complete") }.isFailure)

        val pastSession = db.coStudyDao().getSessionById(sessionId)!!
            .copy(startAt = System.currentTimeMillis() - 7_200_000L)
        db.coStudyDao().updateSession(pastSession)

        repo.updateSessionStatus(anh, sessionId, "complete")
        repo.submitReview(anh, sessionId, 5, "Buổi học hiệu quả")
        assertTrue(runCatching { repo.submitReview(anh, sessionId, 4, "Trùng đánh giá") }.isFailure)
        assertEquals(SessionStatus.COMPLETED, db.coStudyDao().getSessionById(sessionId)!!.status)
    }

    @Test
    fun reportEscalationOnlyAdminCanResolve() = runBlocking {
        val anh = repo.login("anh@costudy.local", "123456").id
        val binh = repo.login("binh@costudy.local", "123456").id
        val mod = repo.login("mod@costudy.local", "123456").id
        val admin = repo.login("admin@costudy.local", "123456").id

        repo.createReport(anh, binh, "Nội dung không phù hợp")
        val reportId = repo.allReports.first().first { it.reason == "Nội dung không phù hợp" }.id

        assertTrue(runCatching { repo.handleReport(anh, reportId, ReportStatus.RESOLVED, "Tự xử lý") }.isFailure)

        repo.handleReport(mod, reportId, ReportStatus.ESCALATED, "Cần Quản trị xem xét")
        assertTrue(runCatching { repo.handleReport(mod, reportId, ReportStatus.RESOLVED, "Sai quyền") }.isFailure)

        repo.handleReport(admin, reportId, ReportStatus.RESOLVED, "Đã nhắc nhở tài khoản")
        assertEquals(ReportStatus.RESOLVED, db.coStudyDao().getReportById(reportId)!!.status)
    }

    @Test
    fun adminCannotLockAnotherAdminAndResolveAndLockWritesHistory() = runBlocking {
        repo.ensureSampleCatalogData()
        val admin = repo.login("admin@costudy.local", "123456").id
        val admin2 = repo.login("admin2@costudy.local", "123456").id
        val anh = repo.login("anh@costudy.local", "123456").id
        val binh = repo.login("binh@costudy.local", "123456").id

        assertTrue(runCatching { repo.toggleBlockAccount(admin, admin2, "Thử khóa Admin khác") }.isFailure)

        repo.updateSystemConfig(
            adminId = admin,
            config = SystemConfig(minStudyMinutes = 30),
            reason = "Nâng thời lượng học tối thiểu"
        )
        repo.sendConnectionRequest(anh, binh)
        repo.respondConnection(binh, anh, accept = true)
        assertTrue(
            runCatching {
                repo.proposeSession(anh, binh, "Ngắn hơn cấu hình", System.currentTimeMillis() + 86_400_000L, 20, "Meet")
            }.isFailure
        )

        repo.createReport(anh, binh, "Vi phạm cần khóa tài khoản")
        val reportId = repo.allReports.first().first { it.reason == "Vi phạm cần khóa tài khoản" }.id
        repo.resolveReportAndLock(admin, reportId, "Xác minh vi phạm", "Tái phạm nhiều lần")
        val history = repo.getReportHistory(reportId).first()
        assertEquals(1, history.size)
        assertEquals(ReportStatus.RESOLVED, history.single().status)
    }
}
