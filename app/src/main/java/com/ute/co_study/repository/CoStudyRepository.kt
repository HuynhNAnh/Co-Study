package com.ute.co_study.repository

import com.ute.co_study.data.CoStudyDao
import com.ute.co_study.model.Account
import com.ute.co_study.model.AuditLog
import com.ute.co_study.model.ChatMessage
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.Review
import com.ute.co_study.model.Role
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.Skill
import com.ute.co_study.model.StudySession
import com.ute.co_study.model.SystemConfig
import kotlinx.coroutines.flow.Flow

class CoStudyRepository(private val dao: CoStudyDao) {

    val allAccounts: Flow<List<Account>> = dao.getAllAccounts()
    val allSkills: Flow<List<Skill>> = dao.getAllSkills()
    val allConnections: Flow<List<Connection>> = dao.getAllConnections()
    val allSessions: Flow<List<StudySession>> = dao.getAllSessions()
    val allMessages: Flow<List<ChatMessage>> = dao.getAllMessages()
    val allReports: Flow<List<Report>> = dao.getAllReports()
    val allReviews: Flow<List<Review>> = dao.getAllReviews()
    val systemConfig: Flow<SystemConfig?> = dao.getSystemConfig()
    val allAuditLogs: Flow<List<AuditLog>> = dao.getAllAuditLogs()

    fun getMessagesBetween(userA: Long, userB: Long): Flow<List<ChatMessage>> {
        return dao.getMessagesBetween(userA, userB)
    }

    suspend fun seedDefaultDataIfEmpty() {
        if (dao.getAccountCount() > 0) return

        val anhId = dao.insertAccount(
            Account(
                email = "anh@costudy.local",
                password = "123456",
                fullName = "Nguyễn Ngọc Anh",
                role = Role.LEARNER,
                bio = "Sinh viên CNTT yêu thích lập trình Android và trao đổi kỹ năng.",
                shareSkills = "Kotlin, Android XML",
                learnSkills = "SQL, Tiếng Anh"
            )
        )
        val binhId = dao.insertAccount(
            Account(
                email = "binh@costudy.local",
                password = "123456",
                fullName = "Trần Phước Bình",
                role = Role.LEARNER,
                bio = "Đang tìm bạn cùng luyện cơ sở dữ liệu và giao tiếp tiếng Anh.",
                shareSkills = "SQL, Thiết kế UI",
                learnSkills = "Kotlin, Room Database"
            )
        )
        dao.insertAccount(
            Account(
                email = "mod@costudy.local",
                password = "123456",
                fullName = "Lê Minh Kiểm Duyệt",
                role = Role.MODERATOR,
                bio = "Kiểm duyệt viên xử lý báo cáo vi phạm học tập."
            )
        )
        dao.insertAccount(
            Account(
                email = "admin@costudy.local",
                password = "123456",
                fullName = "Phạm Quản Trị Viên",
                role = Role.ADMIN,
                bio = "Quản trị viên quản lý tài khoản, kỹ năng và báo cáo chuyển cấp."
            )
        )

        listOf("Kotlin", "Android XML", "SQL", "Tiếng Anh", "Thiết kế UI").forEach { skillName ->
            dao.insertSkill(Skill(name = skillName))
        }

        // Tạo sẵn 1 báo cáo mẫu để Kiểm duyệt viên / Quản trị viên có dữ liệu xem ngay
        dao.insertReport(
            Report(
                authorId = anhId,
                targetId = binhId,
                reason = "Báo cáo mẫu: Hẹn lịch học nhưng chưa phản hồi đúng giờ.",
                status = ReportStatus.NEW
            )
        )
    }

    suspend fun login(email: String, password: String): Account {
        seedDefaultDataIfEmpty()
        val normalizedEmail = email.trim().lowercase()
        val account = dao.login(normalizedEmail, password)
            ?: throw IllegalArgumentException("Email hoặc mật khẩu không đúng")
        if (account.blocked) {
            throw IllegalStateException("Tài khoản đã bị Quản trị viên khóa")
        }
        return account
    }

    suspend fun registerLearner(fullName: String, email: String, password: String): Account {
        seedDefaultDataIfEmpty()
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        require(cleanName.isNotEmpty()) { "Họ tên không được để trống" }
        require(EMAIL_REGEX.matches(cleanEmail)) { "Địa chỉ email không đúng định dạng" }
        require(password.length >= 6) { "Mật khẩu tối thiểu 6 ký tự" }

        val newAccount = Account(
            email = cleanEmail,
            password = password,
            fullName = cleanName,
            role = Role.LEARNER
        )
        val id = dao.insertAccount(newAccount)
        return newAccount.copy(id = id)
    }

    private suspend fun requireActiveActor(actorId: Long): Account {
        val account = dao.getAccountById(actorId)
            ?: throw IllegalStateException("Không tìm thấy tài khoản đang đăng nhập")
        require(!account.blocked) { "Tài khoản đã bị khóa" }
        return account
    }

    suspend fun updateProfile(
        actorId: Long,
        fullName: String,
        bio: String,
        shareSkills: String,
        learnSkills: String,
        avatarPath: String
    ) {
        val actor = requireActiveActor(actorId)
        require(fullName.isNotBlank()) { "Họ tên không được để trống" }
        dao.updateAccount(
            actor.copy(
                fullName = fullName.trim(),
                bio = bio.trim(),
                shareSkills = shareSkills.trim(),
                learnSkills = learnSkills.trim(),
                avatarPath = avatarPath
            )
        )
    }

    suspend fun sendConnectionRequest(senderId: Long, recipientId: Long) {
        val sender = requireActiveActor(senderId)
        val recipient = requireActiveActor(recipientId)
        require(sender.role == Role.LEARNER && recipient.role == Role.LEARNER && senderId != recipientId) {
            "Chỉ học viên mới có thể gửi lời mời kết nối cho nhau"
        }
        require(dao.getConnectionBetween(senderId, recipientId) == null) {
            "Đã có lời mời hoặc kết nối với bạn học này"
        }
        dao.insertConnection(Connection(senderId = senderId, recipientId = recipientId))
    }

    suspend fun respondConnection(actorId: Long, partnerId: Long, accept: Boolean) {
        requireActiveActor(actorId)
        val connection = dao.getConnectionBetween(actorId, partnerId)
            ?: throw IllegalStateException("Không tìm thấy lời mời kết nối")
        require(connection.recipientId == actorId && connection.status == ConnectionStatus.PENDING) {
            "Bạn không có quyền xử lý lời mời này"
        }
        val nextStatus = if (accept) ConnectionStatus.ACCEPTED else ConnectionStatus.DECLINED
        dao.updateConnection(connection.copy(status = nextStatus))
    }

    private suspend fun requireConnected(actorId: Long, partnerId: Long) {
        requireActiveActor(actorId)
        requireActiveActor(partnerId)
        val connection = dao.getConnectionBetween(actorId, partnerId)
        require(connection?.status == ConnectionStatus.ACCEPTED) {
            "Cần chấp nhận kết nối trước khi thực hiện thao tác này"
        }
    }

    suspend fun sendMessage(senderId: Long, recipientId: Long, content: String) {
        requireConnected(senderId, recipientId)
        require(content.isNotBlank()) { "Tin nhắn không được để trống" }
        dao.insertMessage(
            ChatMessage(
                senderId = senderId,
                recipientId = recipientId,
                content = content.trim()
            )
        )
    }

    suspend fun proposeSession(
        ownerId: Long,
        partnerId: Long,
        subject: String,
        startAt: Long,
        minutes: Int,
        place: String
    ) {
        requireConnected(ownerId, partnerId)
        require(subject.isNotBlank() && place.isNotBlank()) { "Vui lòng nhập chủ đề và địa điểm" }
        require(minutes in 15..480) { "Thời lượng buổi học phải từ 15 đến 480 phút" }
        require(startAt > System.currentTimeMillis()) { "Thời gian bắt đầu phải ở tương lai" }

        dao.insertSession(
            StudySession(
                ownerId = ownerId,
                partnerId = partnerId,
                subject = subject.trim(),
                startAt = startAt,
                minutes = minutes,
                place = place.trim()
            )
        )
    }

    suspend fun updateSessionStatus(actorId: Long, sessionId: Long, action: String) {
        requireActiveActor(actorId)
        val session = dao.getSessionById(sessionId)
            ?: throw IllegalStateException("Không tìm thấy buổi học")
        require(actorId == session.ownerId || actorId == session.partnerId) {
            "Bạn không thuộc buổi học này"
        }
        val nextStatus = when (action) {
            "accept" -> {
                require(actorId == session.partnerId && session.status == SessionStatus.PENDING) {
                    "Chỉ bạn học được mời mới có thể xác nhận lịch"
                }
                SessionStatus.CONFIRMED
            }
            "cancel" -> {
                require(session.status == SessionStatus.PENDING || session.status == SessionStatus.CONFIRMED) {
                    "Không thể hủy buổi học ở trạng thái hiện tại"
                }
                SessionStatus.CANCELED
            }
            "complete" -> {
                val endTime = session.startAt + session.minutes * 60_000L
                require(session.status == SessionStatus.CONFIRMED && System.currentTimeMillis() >= endTime) {
                    "Chỉ hoàn thành sau khi buổi học đã xác nhận và qua giờ kết thúc"
                }
                SessionStatus.COMPLETED
            }
            else -> throw IllegalArgumentException("Thao tác không hợp lệ")
        }
        dao.updateSession(session.copy(status = nextStatus))
    }

    suspend fun submitReview(authorId: Long, sessionId: Long, stars: Int, comment: String) {
        requireActiveActor(authorId)
        val session = dao.getSessionById(sessionId)
            ?: throw IllegalStateException("Không tìm thấy buổi học")
        require(authorId == session.ownerId || authorId == session.partnerId) {
            "Bạn không thuộc buổi học này"
        }
        require(session.status == SessionStatus.COMPLETED) { "Chỉ đánh giá buổi học đã hoàn thành" }
        require(stars in 1..5 && comment.isNotBlank()) { "Chọn 1–5 sao và nhập nhận xét" }
        dao.insertReview(
            Review(
                sessionId = sessionId,
                authorId = authorId,
                stars = stars,
                comment = comment.trim()
            )
        )
    }

    suspend fun createReport(authorId: Long, targetId: Long, reason: String) {
        requireActiveActor(authorId)
        requireActiveActor(targetId)
        require(authorId != targetId) { "Không thể tự báo cáo chính mình" }
        require(reason.isNotBlank()) { "Vui lòng nhập lý do báo cáo" }
        dao.insertReport(
            Report(
                authorId = authorId,
                targetId = targetId,
                reason = reason.trim()
            )
        )
    }

    suspend fun handleReport(actorId: Long, reportId: Long, nextStatus: String, decision: String) {
        val actor = requireActiveActor(actorId)
        require(actor.role == Role.MODERATOR || actor.role == Role.ADMIN) {
            "Chỉ Kiểm duyệt viên hoặc Quản trị viên mới được xử lý báo cáo"
        }
        val report = dao.getReportById(reportId)
            ?: throw IllegalStateException("Không tìm thấy báo cáo")
        require(report.status != ReportStatus.RESOLVED && report.status != ReportStatus.DISMISSED) {
            "Báo cáo này đã đóng"
        }
        if (report.status == ReportStatus.ESCALATED) {
            require(actor.role == Role.ADMIN) {
                "Báo cáo đã chuyển cấp chỉ Quản trị viên mới được xử lý"
            }
        }
        require(
            nextStatus in listOf(
                ReportStatus.IN_REVIEW,
                ReportStatus.ESCALATED,
                ReportStatus.RESOLVED,
                ReportStatus.DISMISSED
            )
        ) { "Trạng thái xử lý không hợp lệ" }
        require(decision.isNotBlank()) { "Vui lòng nhập ghi chú xử lý" }

        dao.updateReport(
            report.copy(
                status = nextStatus,
                decision = "${actor.fullName}: ${decision.trim()}"
            )
        )
        if (actor.role == Role.ADMIN) {
            dao.insertAuditLog(
                AuditLog(
                    actorId = actor.id,
                    actorName = actor.fullName,
                    action = "Xử lý báo cáo ($nextStatus)",
                    targetLabel = "Báo cáo #${report.id}",
                    reason = decision.trim()
                )
            )
        }
    }

    suspend fun returnReportToModerator(adminId: Long, reportId: Long, reason: String) {
        val admin = requireActiveActor(adminId)
        require(admin.role == Role.ADMIN) { "Chỉ Quản trị viên mới được trả báo cáo cho Kiểm duyệt" }
        val report = dao.getReportById(reportId)
            ?: throw IllegalStateException("Không tìm thấy báo cáo")
        require(report.status == ReportStatus.ESCALATED) {
            "Chỉ trả lại báo cáo đang ở trạng thái Chuyển Quản trị"
        }
        require(reason.isNotBlank()) { "Vui lòng nhập lý do yêu cầu bổ sung" }

        dao.updateReport(
            report.copy(
                status = ReportStatus.IN_REVIEW,
                decision = "${admin.fullName} (Trả bổ sung): ${reason.trim()}"
            )
        )
        dao.insertAuditLog(
            AuditLog(
                actorId = admin.id,
                actorName = admin.fullName,
                action = "Trả báo cáo bổ sung",
                targetLabel = "Báo cáo #${report.id}",
                reason = reason.trim()
            )
        )
    }

    suspend fun resolveReportAndLock(
        adminId: Long,
        reportId: Long,
        decision: String,
        lockReason: String
    ) {
        val admin = requireActiveActor(adminId)
        require(admin.role == Role.ADMIN) { "Chỉ Quản trị viên mới có quyền xử lý và khóa tài khoản" }
        val report = dao.getReportById(reportId)
            ?: throw IllegalStateException("Không tìm thấy báo cáo")
        require(report.status != ReportStatus.RESOLVED && report.status != ReportStatus.DISMISSED) {
            "Báo cáo này đã đóng"
        }
        require(decision.isNotBlank()) { "Vui lòng nhập ghi chú xử lý" }
        val effectiveLockReason = lockReason.ifBlank { decision }.trim()
        val target = dao.getAccountById(report.targetId)
            ?: throw IllegalStateException("Không tìm thấy tài khoản bị báo cáo")
        require(target.id != adminId && target.role != Role.ADMIN) {
            "Không thể khóa tài khoản Quản trị viên"
        }

        if (!target.blocked) {
            dao.updateAccount(target.copy(blocked = true, lockReason = effectiveLockReason))
        }
        dao.updateReport(
            report.copy(
                status = ReportStatus.RESOLVED,
                decision = "${admin.fullName} (Đã khóa tài khoản): ${decision.trim()}"
            )
        )
        dao.insertAuditLog(
            AuditLog(
                actorId = admin.id,
                actorName = admin.fullName,
                action = "Xử lý & Khóa tài khoản",
                targetLabel = "${target.fullName} · Báo cáo #${report.id}",
                reason = effectiveLockReason
            )
        )
    }

    suspend fun toggleBlockAccount(adminId: Long, targetId: Long, reason: String = "") {
        val admin = requireActiveActor(adminId)
        require(admin.role == Role.ADMIN) { "Chỉ Quản trị viên mới có quyền khóa/mở tài khoản" }
        require(adminId != targetId) { "Không thể tự khóa tài khoản đang đăng nhập" }
        val target = dao.getAccountById(targetId)
            ?: throw IllegalStateException("Không tìm thấy tài khoản")
        val nextBlocked = !target.blocked
        val note = reason.trim().ifBlank {
            if (nextBlocked) "Khóa tài khoản vi phạm" else "Mở khóa tài khoản"
        }
        dao.updateAccount(
            target.copy(
                blocked = nextBlocked,
                lockReason = if (nextBlocked) note else ""
            )
        )
        dao.insertAuditLog(
            AuditLog(
                actorId = admin.id,
                actorName = admin.fullName,
                action = if (nextBlocked) "Khóa tài khoản" else "Mở khóa tài khoản",
                targetLabel = "${target.fullName} (${target.email})",
                reason = note
            )
        )
    }

    suspend fun changeAccountRole(adminId: Long, targetId: Long, newRole: String) {
        val admin = requireActiveActor(adminId)
        require(admin.role == Role.ADMIN) { "Chỉ Quản trị viên mới có quyền phân quyền" }
        require(adminId != targetId) { "Không thể tự thay đổi vai trò tài khoản đang đăng nhập" }
        require(newRole == Role.LEARNER || newRole == Role.MODERATOR) {
            "Chỉ có thể chuyển đổi giữa Học viên và Kiểm duyệt viên"
        }
        val target = dao.getAccountById(targetId)
            ?: throw IllegalStateException("Không tìm thấy tài khoản")
        require(target.role != Role.ADMIN) { "Không thể thay đổi vai trò của Quản trị viên" }
        require(!target.blocked) { "Hãy mở khóa tài khoản trước khi phân quyền" }
        require(target.role != newRole) { "Tài khoản đang giữ vai trò này" }
        dao.updateAccount(target.copy(role = newRole))
        dao.insertAuditLog(
            AuditLog(
                actorId = admin.id,
                actorName = admin.fullName,
                action = "Phân quyền (${target.role} → $newRole)",
                targetLabel = "${target.fullName} (${target.email})",
                reason = "Cập nhật vai trò thành $newRole"
            )
        )
    }

    suspend fun addSkill(adminId: Long, skillName: String) {
        val admin = requireActiveActor(adminId)
        require(admin.role == Role.ADMIN) { "Chỉ Quản trị viên mới được thêm kỹ năng" }
        require(skillName.isNotBlank()) { "Tên kỹ năng không được để trống" }
        val trimmed = skillName.trim()
        dao.insertSkill(Skill(name = trimmed))
        dao.insertAuditLog(
            AuditLog(
                actorId = admin.id,
                actorName = admin.fullName,
                action = "Thêm kỹ năng",
                targetLabel = trimmed,
                reason = "Bổ sung vào danh mục kỹ năng"
            )
        )
    }

    suspend fun updateSkill(adminId: Long, skill: Skill, newName: String) {
        val admin = requireActiveActor(adminId)
        require(admin.role == Role.ADMIN) { "Chỉ Quản trị viên mới được sửa kỹ năng" }
        require(newName.isNotBlank()) { "Tên kỹ năng không được để trống" }
        val trimmed = newName.trim()
        dao.updateSkill(skill.copy(name = trimmed))
        dao.insertAuditLog(
            AuditLog(
                actorId = admin.id,
                actorName = admin.fullName,
                action = "Cập nhật kỹ năng",
                targetLabel = "${skill.name} → $trimmed",
                reason = "Đổi tên danh mục kỹ năng"
            )
        )
    }

    suspend fun deleteSkill(adminId: Long, skill: Skill) {
        val admin = requireActiveActor(adminId)
        require(admin.role == Role.ADMIN) { "Chỉ Quản trị viên mới được xóa kỹ năng" }
        dao.deleteSkill(skill)
        dao.insertAuditLog(
            AuditLog(
                actorId = admin.id,
                actorName = admin.fullName,
                action = "Xóa kỹ năng",
                targetLabel = skill.name,
                reason = "Xóa khỏi danh mục kỹ năng"
            )
        )
    }

    suspend fun updateSystemConfig(adminId: Long, config: SystemConfig, reason: String) {
        val admin = requireActiveActor(adminId)
        require(admin.role == Role.ADMIN) { "Chỉ Quản trị viên mới được cập nhật cấu hình hệ thống" }
        require(reason.isNotBlank()) { "Vui lòng nhập lý do thay đổi cấu hình" }
        require(config.dailyInviteLimit in 1..100) { "Hạn mức lời mời/ngày phải từ 1 đến 100" }
        require(config.minStudyMinutes in 5..240) { "Thời lượng tối thiểu phải từ 5 đến 240 phút" }
        require(config.confirmHours in 1..168) { "Hạn xác nhận buổi học phải từ 1 đến 168 giờ" }
        require(config.reportDeadlineHours in 1..720) { "Hạn xử lý báo cáo phải từ 1 đến 720 giờ" }
        require(config.partnerSessionBadgeCount in 1..100) { "Số buổi cùng bạn mở huy hiệu phải từ 1 đến 100" }
        require(
            config.streakMilestone1 in 1..365 &&
                config.streakMilestone2 in (config.streakMilestone1 + 1)..365 &&
                config.streakMilestone3 in (config.streakMilestone2 + 1)..365
        ) { "Các mốc streak phải tăng dần hợp lệ (1–365 ngày)" }

        dao.upsertSystemConfig(config.copy(id = 1L))
        dao.insertAuditLog(
            AuditLog(
                actorId = admin.id,
                actorName = admin.fullName,
                action = "Cập nhật cấu hình hệ thống",
                targetLabel = "Lời mời ${config.dailyInviteLimit}/ngày · ${config.minStudyMinutes} phút · Streak ${config.streakMilestone1}/${config.streakMilestone2}/${config.streakMilestone3}",
                reason = reason.trim()
            )
        )
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}
