package com.ute.co_study.repository

import com.ute.co_study.data.CoStudyDao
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CoStudyRepository(private val dao: CoStudyDao) {

    val allAccounts: Flow<List<Account>> = dao.getAllAccounts()
    val allSkills: Flow<List<Skill>> = dao.getAllSkills()
    val allConnections: Flow<List<Connection>> = dao.getAllConnections()
    val allSessions: Flow<List<StudySession>> = dao.getAllSessions()
    val allMessages: Flow<List<ChatMessage>> = dao.getAllMessages()
    val allReports: Flow<List<Report>> = dao.getAllReports()
    val allSkillProofs: Flow<List<SkillProof>> = dao.getAllSkillProofs()
    val allModerationNotifications: Flow<List<ModerationNotification>> = dao.getAllModerationNotifications()
    val allReviews: Flow<List<Review>> = dao.getAllReviews()
    val systemConfig: Flow<SystemConfig?> = dao.getSystemConfig()
    val allAuditLogs: Flow<List<AuditLog>> = dao.getAllAuditLogs()

    fun getMessagesBetween(userA: Long, userB: Long): Flow<List<ChatMessage>> {
        return dao.getMessagesBetween(userA, userB)
    }

    fun getReportHistory(reportId: Long): Flow<List<ReportHistory>> {
        return dao.getReportHistory(reportId)
    }

    suspend fun seedDefaultDataIfEmpty() = seedMutex.withLock {
        seedDefaultDataWithoutLock()
    }

    // Tạo thêm dữ liệu mẫu cho màn Kiểm duyệt (tách học viên Chi riêng để không đụng luồng Anh - Bình)
    suspend fun ensureModeratorDemoData() = seedMutex.withLock {
        seedDefaultDataWithoutLock()

        val anh = dao.getAccountByEmail("anh@costudy.local") ?: return@withLock
        val binh = dao.getAccountByEmail("binh@costudy.local") ?: return@withLock
        val mod = dao.getAccountByEmail("mod@costudy.local")?.let { currentMod ->
            if (currentMod.fullName == "Lê Minh Kiểm Duyệt") {
                val renamed = currentMod.copy(fullName = "Bùi Tá Lanh")
                dao.updateAccount(renamed)
                renamed
            } else {
                currentMod
            }
        } ?: return@withLock
        val admin = dao.getAccountByEmail("admin@costudy.local") ?: return@withLock

        val chi = dao.getAccountByEmail("chi@costudy.local") ?: run {
            val id = dao.insertAccount(
                Account(
                    email = "chi@costudy.local",
                    password = "123456",
                    fullName = "Phạm Minh Chi",
                    role = Role.LEARNER,
                    bio = "Sinh viên năm 3 thích chia sẻ Tiếng Anh giao tiếp và Thiết kế UI.",
                    shareSkills = "Tiếng Anh, Thiết kế UI",
                    learnSkills = "Kotlin, SQL"
                )
            )
            dao.getAccountById(id) ?: return@withLock
        }

        val dung = dao.getAccountByEmail("dung@costudy.local") ?: run {
            val id = dao.insertAccount(
                Account(
                    email = "dung@costudy.local",
                    password = "123456",
                    fullName = "Đỗ Hoàng Dũng",
                    role = Role.LEARNER,
                    bio = "Tập trung luyện Android XML và cấu trúc dữ liệu.",
                    shareSkills = "Android XML",
                    learnSkills = "Tiếng Anh, SQL"
                )
            )
            dao.getAccountById(id) ?: return@withLock
        }

        val hanh = dao.getAccountByEmail("hanh@costudy.local") ?: run {
            val id = dao.insertAccount(
                Account(
                    email = "hanh@costudy.local",
                    password = "123456",
                    fullName = "Võ Mỹ Hạnh",
                    role = Role.LEARNER,
                    bio = "Đam mê thiết kế giao diện và quản lý mã nguồn với Git.",
                    shareSkills = "Thiết kế UI",
                    learnSkills = "Kotlin, Android XML"
                )
            )
            dao.getAccountById(id) ?: return@withLock
        }

        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 86_400_000L

        var adminReturnReportId = 0L
        var newReportId = 0L

        if (dao.getReportCount() < 2) {
            val r2 = dao.insertReport(
                Report(
                    authorId = chi.id,
                    targetId = binh.id,
                    reason = "Gửi tin nhắn quảng cáo liên kết ngoài nội dung học tập nhiều lần.",
                    status = ReportStatus.IN_REVIEW,
                    decision = "${mod.fullName}: Đã tiếp nhận kiểm tra lịch sử trò chuyện.",
                    category = "Spam / Quảng cáo",
                    evidence = "Trích đoạn tin nhắn: 'Tham gia nhóm kiếm tiền nhanh...' gửi lúc 20:15.",
                    createdAt = now - 5 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = r2,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.IN_REVIEW,
                    note = "Đã tiếp nhận kiểm tra lịch sử trò chuyện.",
                    createdAt = now - 4 * hour
                )
            )

            val r3 = dao.insertReport(
                Report(
                    authorId = anh.id,
                    targetId = chi.id,
                    reason = "Phản ánh buổi học hoàn thành nhưng chưa thấy cập nhật chuỗi ngày học.",
                    status = ReportStatus.NEED_INFO,
                    decision = "${mod.fullName}: Đề nghị người gửi bổ sung giờ kết thúc buổi học để đối chiếu.",
                    category = "Buổi học & Huy hiệu",
                    evidence = "Người dùng báo đã học xong môn Kotlin nhưng mục Streak chưa cộng ngày.",
                    createdAt = now - 10 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = r3,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.NEED_INFO,
                    note = "Đề nghị người gửi bổ sung giờ kết thúc buổi học để đối chiếu.",
                    createdAt = now - 8 * hour
                )
            )

            val r4 = dao.insertReport(
                Report(
                    authorId = binh.id,
                    targetId = chi.id,
                    reason = "Nghi ngờ chia sẻ tài liệu sai bản quyền và có dấu hiệu tái phạm nhiều lần.",
                    status = ReportStatus.ADMIN_NEED_INFO,
                    decision = "${admin.fullName}: Đề nghị Kiểm duyệt viên bổ sung thêm lịch sử vi phạm trước khi khóa tài khoản.",
                    category = "Vi phạm nghiêm trọng",
                    evidence = "Ảnh chụp đường dẫn chia sẻ tài liệu không rõ nguồn trong phòng chat nhóm.",
                    createdAt = now - 1 * day
                )
            )
            adminReturnReportId = r4
            dao.insertReportHistory(
                ReportHistory(
                    reportId = r4,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.ESCALATED,
                    note = "Chuyển Quản trị viên xem xét hình thức khóa tài khoản do dấu hiệu tái phạm.",
                    createdAt = now - 18 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = r4,
                    actorId = admin.id,
                    actorName = admin.fullName,
                    actorRole = admin.role,
                    status = ReportStatus.ADMIN_NEED_INFO,
                    note = "Đề nghị Kiểm duyệt viên bổ sung thêm lịch sử vi phạm trước khi khóa tài khoản.",
                    createdAt = now - 6 * hour
                )
            )

            val r5 = dao.insertReport(
                Report(
                    authorId = chi.id,
                    targetId = anh.id,
                    reason = "Ngôn từ trao đổi trong buổi học chưa lịch sự với bạn học mới.",
                    status = ReportStatus.RESOLVED,
                    decision = "${mod.fullName}: Đã gửi cảnh báo nhắc nhở tuân thủ quy tắc cộng đồng.",
                    category = "Ứng xử",
                    evidence = "Bản ghi nhận xét và tin nhắn trao đổi ngày 10/12.",
                    actionTaken = ModerationAction.WARNING,
                    createdAt = now - 2 * day
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = r5,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.RESOLVED,
                    actionTaken = ModerationAction.WARNING,
                    note = "Đã gửi cảnh báo nhắc nhở tuân thủ quy tắc cộng đồng.",
                    createdAt = now - 36 * hour
                )
            )

            val r6 = dao.insertReport(
                Report(
                    authorId = binh.id,
                    targetId = anh.id,
                    reason = "Báo cáo nhầm tài khoản khi đặt trùng lịch học.",
                    status = ReportStatus.DISMISSED,
                    decision = "${mod.fullName}: Đã xác minh hai bên tự điều chỉnh lịch thành công, bác bỏ báo cáo.",
                    category = "Lịch học",
                    evidence = "Người báo cáo đã xác nhận gửi nhầm.",
                    createdAt = now - 3 * day
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = r6,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.DISMISSED,
                    note = "Đã xác minh hai bên tự điều chỉnh lịch thành công, bác bỏ báo cáo.",
                    createdAt = now - 60 * hour
                )
            )

            newReportId = dao.insertReport(
                Report(
                    authorId = chi.id,
                    targetId = binh.id,
                    reason = "Đăng nội dung mô tả hồ sơ có chứa số điện thoại quảng cáo dịch vụ làm hộ bài tập.",
                    status = ReportStatus.NEW,
                    category = "Nội dung không phù hợp",
                    evidence = "Mục giới thiệu hồ sơ chứa nội dung quảng cáo không đúng mục đích học tập.",
                    createdAt = now - 2 * hour
                )
            )
        }

        var extraNewReportId = 0L
        var extraAdminReturnId = 0L
        if (dao.getReportCount() < 10) {
            extraNewReportId = dao.insertReport(
                Report(
                    authorId = hanh.id,
                    targetId = dung.id,
                    reason = "Sử dụng lời lẽ xúc phạm bạn học trong đoạn trao đổi sau buổi học nhóm.",
                    status = ReportStatus.NEW,
                    category = "Ứng xử",
                    evidence = "Đoạn tin nhắn lúc 21:10 có nhiều từ ngữ công kích cá nhân khi góp ý bài tập.",
                    createdAt = now - 50 * 60_000L
                )
            )
            dao.insertReport(
                Report(
                    authorId = anh.id,
                    targetId = dung.id,
                    reason = "Hủy lịch học sát giờ liên tục 3 lần mà không thông báo trước.",
                    status = ReportStatus.NEW,
                    category = "Lịch học",
                    evidence = "Các buổi ngày 08/12, 10/12 và 12/12 đều bị hủy trước giờ học chưa đầy 10 phút.",
                    createdAt = now - 90 * 60_000L
                )
            )

            val rInReview2 = dao.insertReport(
                Report(
                    authorId = chi.id,
                    targetId = dung.id,
                    reason = "Sao chép nội dung mô tả hồ sơ và ảnh đại diện của học viên khác.",
                    status = ReportStatus.IN_REVIEW,
                    decision = "${mod.fullName}: Đã tiếp nhận và đang đối chiếu thời điểm cập nhật hồ sơ.",
                    category = "Giả mạo",
                    evidence = "Hồ sơ của Đỗ Hoàng Dũng trùng hoàn toàn tiểu sử với tài khoản Phạm Minh Chi.",
                    createdAt = now - 4 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = rInReview2,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.IN_REVIEW,
                    note = "Đã tiếp nhận và đang đối chiếu thời điểm cập nhật hồ sơ.",
                    createdAt = now - 3 * hour
                )
            )

            val rNeedInfo2 = dao.insertReport(
                Report(
                    authorId = dung.id,
                    targetId = hanh.id,
                    reason = "Báo cáo bị làm phiền ngoài giờ học nhưng chưa nêu rõ nội dung tin nhắn.",
                    status = ReportStatus.NEED_INFO,
                    decision = "${mod.fullName}: Đề nghị người báo cáo cung cấp thời gian và nội dung tin nhắn cụ thể.",
                    category = "Quấy rối",
                    evidence = "Chưa có trích đoạn tin nhắn hay thời điểm phát sinh cụ thể.",
                    createdAt = now - 11 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = rNeedInfo2,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.NEED_INFO,
                    note = "Đề nghị người báo cáo cung cấp thời gian và nội dung tin nhắn cụ thể.",
                    createdAt = now - 9 * hour
                )
            )

            val rEscalated = dao.insertReport(
                Report(
                    authorId = hanh.id,
                    targetId = binh.id,
                    reason = "Tài khoản tiếp tục gửi liên kết nghi lừa đảo sau khi đã từng bị nhắc nhở.",
                    status = ReportStatus.ESCALATED,
                    decision = "${mod.fullName}: Chuyển Quản trị viên xem xét khóa tài khoản vì tái phạm.",
                    category = "Vi phạm nghiêm trọng",
                    evidence = "Liên kết lạ gửi trong phòng chat lúc 18:40 yêu cầu đăng nhập tài khoản ngân hàng.",
                    createdAt = now - 14 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = rEscalated,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.ESCALATED,
                    note = "Chuyển Quản trị viên xem xét khóa tài khoản vì tái phạm.",
                    createdAt = now - 12 * hour
                )
            )

            extraAdminReturnId = dao.insertReport(
                Report(
                    authorId = anh.id,
                    targetId = hanh.id,
                    reason = "Nghi ngờ tạo nhiều buổi học ngắn bất thường để tăng nhanh số buổi và điểm đánh giá.",
                    status = ReportStatus.ADMIN_NEED_INFO,
                    decision = "${admin.fullName}: Nhờ Kiểm duyệt viên đối chiếu thêm lịch sử buổi học rồi chuyển lại.",
                    category = "Gian lận đánh giá",
                    evidence = "Có 4 buổi học liên tiếp được đánh giá 5 sao trong vòng 1 ngày.",
                    createdAt = now - 20 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = extraAdminReturnId,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.ESCALATED,
                    note = "Chuyển Quản trị viên đánh giá dấu hiệu gian lận đánh giá.",
                    createdAt = now - 16 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = extraAdminReturnId,
                    actorId = admin.id,
                    actorName = admin.fullName,
                    actorRole = admin.role,
                    status = ReportStatus.ADMIN_NEED_INFO,
                    note = "Nhờ Kiểm duyệt viên đối chiếu thêm lịch sử buổi học rồi chuyển lại.",
                    createdAt = now - 5 * hour
                )
            )
        }

        var batch3NewReportId = 0L
        var batch3AdminReturnId = 0L
        if (dao.getReportCount() < 20) {
            batch3NewReportId = dao.insertReport(
                Report(
                    authorId = binh.id,
                    targetId = dung.id,
                    reason = "Đăng tin bán tài khoản phần mềm không rõ nguồn gốc trong cuộc trò chuyện.",
                    status = ReportStatus.NEW,
                    category = "Spam / Quảng cáo",
                    evidence = "Tin nhắn rao bán tài khoản giá rẻ kèm số tài khoản chuyển tiền lúc 14:20.",
                    createdAt = now - 25 * 60_000L
                )
            )
            dao.insertReport(
                Report(
                    authorId = chi.id,
                    targetId = binh.id,
                    reason = "Chê bai trình độ tiếng Anh của bạn học bằng lời lẽ thiếu tôn trọng.",
                    status = ReportStatus.NEW,
                    category = "Ứng xử",
                    evidence = "Nhận xét sau buổi học có nhiều câu mỉa mai khiến bạn học không dám trao đổi tiếp.",
                    createdAt = now - 40 * 60_000L
                )
            )
            dao.insertReport(
                Report(
                    authorId = hanh.id,
                    targetId = anh.id,
                    reason = "Đề xuất buổi học 4 tiếng nhưng chỉ tham gia 15 phút rồi tự ý rời phòng.",
                    status = ReportStatus.NEW,
                    category = "Lịch học",
                    evidence = "Buổi học đặt từ 19:00 đến 23:00 nhưng rời cuộc họp lúc 19:15 không báo trước.",
                    createdAt = now - 65 * 60_000L
                )
            )
            dao.insertReport(
                Report(
                    authorId = anh.id,
                    targetId = dung.id,
                    reason = "Chèn liên kết trang web cá cược vào phần mô tả kỹ năng muốn học.",
                    status = ReportStatus.NEW,
                    category = "Nội dung không phù hợp",
                    evidence = "Mục kỹ năng muốn học chứa đường dẫn quảng cáo không liên quan tới học tập.",
                    createdAt = now - 110 * 60_000L
                )
            )
            dao.insertReport(
                Report(
                    authorId = dung.id,
                    targetId = chi.id,
                    reason = "Phản ánh đã hoàn thành 3 buổi học nhưng chưa thấy mở khóa huy hiệu Chuỗi 3 ngày.",
                    status = ReportStatus.NEW,
                    category = "Buổi học & Huy hiệu",
                    evidence = "Học viên có 2 buổi hoàn thành cùng 1 ngày nên thắc mắc số ngày chuỗi hiện tại.",
                    createdAt = now - 135 * 60_000L
                )
            )

            val rInReview3 = dao.insertReport(
                Report(
                    authorId = hanh.id,
                    targetId = dung.id,
                    reason = "Tự nhận là trợ giảng môn Android để thu phí kèm học riêng ngoài ứng dụng.",
                    status = ReportStatus.IN_REVIEW,
                    decision = "${mod.fullName}: Đã tiếp nhận và đang kiểm tra nội dung trao đổi liên quan.",
                    category = "Giả mạo",
                    evidence = "Tin nhắn yêu cầu chuyển khoản 200.000đ trước khi bắt đầu buổi học thử.",
                    createdAt = now - 5 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = rInReview3,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.IN_REVIEW,
                    note = "Đã tiếp nhận và đang kiểm tra nội dung trao đổi liên quan.",
                    createdAt = now - 4 * hour
                )
            )

            val rInReview4 = dao.insertReport(
                Report(
                    authorId = binh.id,
                    targetId = hanh.id,
                    reason = "Gửi hàng loạt lời mời kết nối kèm tin nhắn tuyển cộng tác viên bán hàng.",
                    status = ReportStatus.IN_REVIEW,
                    decision = "${mod.fullName}: Đang thống kê số lượng lời mời có nội dung quảng cáo.",
                    category = "Spam / Quảng cáo",
                    evidence = "Cùng 1 mẫu tin nhắn tuyển cộng tác viên gửi tới nhiều học viên trong ngày.",
                    createdAt = now - 6 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = rInReview4,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.IN_REVIEW,
                    note = "Đang thống kê số lượng lời mời có nội dung quảng cáo.",
                    createdAt = now - 5 * hour
                )
            )

            val rNeedInfo3 = dao.insertReport(
                Report(
                    authorId = chi.id,
                    targetId = hanh.id,
                    reason = "Báo cáo chia sẻ tài liệu khóa học trả phí có watermark nhưng chưa gửi bằng chứng cụ thể.",
                    status = ReportStatus.NEED_INFO,
                    decision = "${mod.fullName}: Đề nghị người báo cáo bổ sung tên tài liệu hoặc ảnh chụp liên kết.",
                    category = "Bản quyền tài liệu",
                    evidence = "Người báo cáo chỉ mô tả ngắn, chưa kèm tên tài liệu cụ thể.",
                    createdAt = now - 13 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = rNeedInfo3,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.NEED_INFO,
                    note = "Đề nghị người báo cáo bổ sung tên tài liệu hoặc ảnh chụp liên kết.",
                    createdAt = now - 11 * hour
                )
            )

            batch3AdminReturnId = dao.insertReport(
                Report(
                    authorId = binh.id,
                    targetId = dung.id,
                    reason = "Nhiều học viên phản ánh bị nhắn tin đe dọa sau khi từ chối lời mời kết nối.",
                    status = ReportStatus.ADMIN_NEED_INFO,
                    decision = "${admin.fullName}: Nhờ Kiểm duyệt viên tổng hợp thêm số lượng tài khoản bị ảnh hưởng trước khi khóa vĩnh viễn.",
                    category = "Vi phạm nghiêm trọng",
                    evidence = "Có 2 đoạn tin nhắn đe dọa gửi liên tiếp sau khi bị từ chối kết nối.",
                    createdAt = now - 22 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = batch3AdminReturnId,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.ESCALATED,
                    note = "Chuyển Quản trị viên do có hành vi đe dọa nhiều bạn học.",
                    createdAt = now - 19 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = batch3AdminReturnId,
                    actorId = admin.id,
                    actorName = admin.fullName,
                    actorRole = admin.role,
                    status = ReportStatus.ADMIN_NEED_INFO,
                    note = "Nhờ Kiểm duyệt viên tổng hợp thêm số lượng tài khoản bị ảnh hưởng trước khi khóa vĩnh viễn.",
                    createdAt = now - 3 * hour
                )
            )

            val rEscalated2 = dao.insertReport(
                Report(
                    authorId = chi.id,
                    targetId = dung.id,
                    reason = "Cố tình tạo nhiều lịch học ảo liên tiếp để gian lận số buổi hoàn thành và huy hiệu.",
                    status = ReportStatus.ESCALATED,
                    decision = "${mod.fullName}: Đã đối chiếu mục Tra cứu buổi học và chuyển Quản trị viên xử lý tài khoản.",
                    category = "Gian lận hệ thống",
                    evidence = "Tạo liên tục nhiều buổi 15 phút lặp lại cùng 1 chủ đề trong cùng khung giờ.",
                    createdAt = now - 15 * hour
                )
            )
            dao.insertReportHistory(
                ReportHistory(
                    reportId = rEscalated2,
                    actorId = mod.id,
                    actorName = mod.fullName,
                    actorRole = mod.role,
                    status = ReportStatus.ESCALATED,
                    note = "Đã đối chiếu mục Tra cứu buổi học và chuyển Quản trị viên xử lý tài khoản.",
                    createdAt = now - 13 * hour
                )
            )
        }

        var pendingProofId = 0L
        if (dao.getSkillProofCount() == 0) {
            pendingProofId = dao.insertSkillProof(
                SkillProof(
                    learnerId = anh.id,
                    skillName = "Kotlin",
                    title = "Đồ án ứng dụng Android Kotlin + Room",
                    evidenceDetail = "Link GitHub đồ án môn Lập trình thiết bị di động, đạt điểm 9.5/10 và chứng chỉ hoàn thành khóa Android Basics.",
                    status = SkillProofStatus.PENDING,
                    createdAt = now - 3 * hour
                )
            )
            dao.insertSkillProof(
                SkillProof(
                    learnerId = binh.id,
                    skillName = "SQL",
                    title = "Chứng chỉ cơ sở dữ liệu & tối ưu truy vấn SQL",
                    evidenceDetail = "Bảng điểm môn Hệ quản trị CSDL (9.0/10) kèm bài tập thiết kế lược đồ quan hệ chuẩn 3NF.",
                    status = SkillProofStatus.PENDING,
                    createdAt = now - 7 * hour
                )
            )
            dao.insertSkillProof(
                SkillProof(
                    learnerId = chi.id,
                    skillName = "Tiếng Anh",
                    title = "Chứng chỉ TOEIC 820 điểm",
                    evidenceDetail = "Phiếu điểm TOEIC còn hiệu lực kèm minh chứng từng dẫn câu lạc bộ tiếng Anh sinh viên.",
                    status = SkillProofStatus.APPROVED,
                    reviewNote = "Thông tin chứng chỉ rõ ràng, hợp lệ.",
                    reviewedBy = mod.fullName,
                    createdAt = now - 2 * day
                )
            )
            dao.insertSkillProof(
                SkillProof(
                    learnerId = binh.id,
                    skillName = "Thiết kế UI",
                    title = "Ảnh chụp màn hình chưa rõ tác giả",
                    evidenceDetail = "Gửi 1 ảnh giao diện nhưng chưa kèm đường dẫn Figma hoặc minh chứng sản phẩm tự thực hiện.",
                    status = SkillProofStatus.REJECTED,
                    reviewNote = "Vui lòng bổ sung link Figma hoặc tệp dự án gốc để xác minh.",
                    reviewedBy = mod.fullName,
                    createdAt = now - 3 * day
                )
            )
        }

        var extraPendingProofId = 0L
        if (dao.getSkillProofCount() < 6) {
            extraPendingProofId = dao.insertSkillProof(
                SkillProof(
                    learnerId = dung.id,
                    skillName = "Android XML",
                    title = "Bộ giao diện Material 3 và ConstraintLayout",
                    evidenceDetail = "Đính kèm repository bài tập thiết kế 10 màn hình XML chuẩn responsive kèm ảnh chạy thực tế trên máy ảo.",
                    status = SkillProofStatus.PENDING,
                    createdAt = now - 80 * 60_000L
                )
            )
            dao.insertSkillProof(
                SkillProof(
                    learnerId = hanh.id,
                    skillName = "Thiết kế UI",
                    title = "Hệ thống Design System trên Figma",
                    evidenceDetail = "Link tệp Figma công khai gồm bảng màu, bộ component nút/thẻ và prototype đầy đủ 20 màn hình.",
                    status = SkillProofStatus.PENDING,
                    createdAt = now - 4 * hour
                )
            )
            dao.insertSkillProof(
                SkillProof(
                    learnerId = chi.id,
                    skillName = "Kotlin",
                    title = "Bài tập lớn Room Database & LiveData",
                    evidenceDetail = "Hoàn thành bài kiểm tra thực hành Kotlin 9.2/10, kèm mã nguồn CRUD đầy đủ và unit test.",
                    status = SkillProofStatus.PENDING,
                    createdAt = now - 5 * hour
                )
            )
            dao.insertSkillProof(
                SkillProof(
                    learnerId = hanh.id,
                    skillName = "Tiếng Anh",
                    title = "Chứng chỉ IELTS 6.5 kỹ năng giao tiếp",
                    evidenceDetail = "Ảnh chụp chứng chỉ IELTS còn thời hạn kèm nhận xét từ giảng viên hướng dẫn CLB tiếng Anh.",
                    status = SkillProofStatus.PENDING,
                    createdAt = now - 8 * hour
                )
            )
        }

        if (dao.getSkillProofCount() < 12) {
            dao.insertSkillProof(
                SkillProof(
                    learnerId = hanh.id,
                    skillName = "SQL",
                    title = "Đồ án quản lý thư viện với SQLite & Room",
                    evidenceDetail = "Lược đồ 8 bảng chuẩn hóa kèm tệp script truy vấn JOIN và báo cáo đạt 9.0/10.",
                    status = SkillProofStatus.PENDING,
                    createdAt = now - 35 * 60_000L
                )
            )
            dao.insertSkillProof(
                SkillProof(
                    learnerId = anh.id,
                    skillName = "Android XML",
                    title = "Ứng dụng ghi chú hỗ trợ xoay màn hình & Material 3",
                    evidenceDetail = "Mã nguồn GitHub kèm ảnh chụp đầy đủ giao diện dọc/ngang và tối ưu ConstraintLayout.",
                    status = SkillProofStatus.PENDING,
                    createdAt = now - 95 * 60_000L
                )
            )
            dao.insertSkillProof(
                SkillProof(
                    learnerId = dung.id,
                    skillName = "Kotlin",
                    title = "Bài thực hành Coroutines, LiveData & ViewModel",
                    evidenceDetail = "Bài nộp thực hành đạt 8.8/10 kèm bộ Unit Test kiểm thử logic xử lý dữ liệu.",
                    status = SkillProofStatus.PENDING,
                    createdAt = now - 6 * hour
                )
            )
            dao.insertSkillProof(
                SkillProof(
                    learnerId = binh.id,
                    skillName = "Tiếng Anh",
                    title = "Bài thuyết trình chuyên ngành CNTT bằng tiếng Anh",
                    evidenceDetail = "Slide và bản ghi thuyết trình 15 phút về kiến trúc Android MVVM đạt điểm A.",
                    status = SkillProofStatus.PENDING,
                    createdAt = now - 10 * hour
                )
            )
        }

        if (dao.getSessionCount() == 0) {
            dao.insertSession(
                StudySession(
                    ownerId = anh.id,
                    partnerId = chi.id,
                    subject = "Ôn tập Kotlin & Room Database",
                    startAt = now - 2 * day - 2 * hour,
                    minutes = 60,
                    place = "Thư viện khu A",
                    status = SessionStatus.COMPLETED
                )
            )
            dao.insertSession(
                StudySession(
                    ownerId = anh.id,
                    partnerId = chi.id,
                    subject = "Thực hành RecyclerView & DiffUtil",
                    startAt = now - 1 * day - 2 * hour,
                    minutes = 90,
                    place = "Phòng tự học B2",
                    status = SessionStatus.COMPLETED
                )
            )
            dao.insertSession(
                StudySession(
                    ownerId = chi.id,
                    partnerId = anh.id,
                    subject = "Luyện phát âm Tiếng Anh CNTT",
                    startAt = now - 3 * hour,
                    minutes = 60,
                    place = "Google Meet",
                    status = SessionStatus.COMPLETED
                )
            )
            dao.insertSession(
                StudySession(
                    ownerId = binh.id,
                    partnerId = chi.id,
                    subject = "Thiết kế giao diện Figma",
                    startAt = now - 4 * day,
                    minutes = 45,
                    place = "Thư viện tầng 2",
                    status = SessionStatus.CANCELED
                )
            )
        }

        if (dao.getSessionCount() < 6) {
            // Hai buổi hoàn thành cùng ngày của Dũng để kiểm thử giải thích gộp trùng ngày theo UTC+7
            dao.insertSession(
                StudySession(
                    ownerId = dung.id,
                    partnerId = hanh.id,
                    subject = "Thực hành ConstraintLayout (ca sáng)",
                    startAt = now - 1 * day - 5 * hour,
                    minutes = 60,
                    place = "Phòng tự học A1",
                    status = SessionStatus.COMPLETED
                )
            )
            dao.insertSession(
                StudySession(
                    ownerId = dung.id,
                    partnerId = hanh.id,
                    subject = "Thực hành ViewBinding & Fragment (ca chiều)",
                    startAt = now - 1 * day - 2 * hour,
                    minutes = 60,
                    place = "Phòng tự học A1",
                    status = SessionStatus.COMPLETED
                )
            )
            dao.insertSession(
                StudySession(
                    ownerId = hanh.id,
                    partnerId = dung.id,
                    subject = "Ôn tập chuẩn bị kiểm tra giữa kỳ",
                    startAt = now + 6 * hour,
                    minutes = 60,
                    place = "Google Meet",
                    status = SessionStatus.PENDING
                )
            )
        }

        if (dao.getNotificationCount() == 0) {
            dao.insertModerationNotification(
                ModerationNotification(
                    title = "Quản trị viên yêu cầu bổ sung hồ sơ",
                    message = "Hồ sơ chuyển cấp cần bổ sung thêm lịch sử vi phạm trước khi Admin ra quyết định.",
                    targetType = NotificationTargetType.REPORT,
                    targetId = adminReturnReportId,
                    isRead = false,
                    createdAt = now - 6 * hour
                )
            )
            dao.insertModerationNotification(
                ModerationNotification(
                    title = "Báo cáo mới cần tiếp nhận",
                    message = "Phạm Minh Chi vừa gửi báo cáo về nội dung hồ sơ không phù hợp.",
                    targetType = NotificationTargetType.REPORT,
                    targetId = newReportId,
                    isRead = false,
                    createdAt = now - 2 * hour
                )
            )
            dao.insertModerationNotification(
                ModerationNotification(
                    title = "Minh chứng kỹ năng chờ duyệt",
                    message = "Nguyễn Ngọc Anh đã gửi minh chứng kỹ năng Kotlin đang chờ xác minh.",
                    targetType = NotificationTargetType.SKILL_PROOF,
                    targetId = pendingProofId,
                    isRead = false,
                    createdAt = now - 3 * hour
                )
            )
            dao.insertModerationNotification(
                ModerationNotification(
                    title = "Phản ánh ghi nhận buổi học / huy hiệu",
                    message = "Có phản ánh kiểm tra chuỗi ngày học của học viên — chạm để mở công cụ tra cứu.",
                    targetType = NotificationTargetType.PROGRESS,
                    targetId = anh.id,
                    isRead = true,
                    createdAt = now - 9 * hour
                )
            )
        }

        if (dao.getNotificationCount() < 6) {
            dao.insertModerationNotification(
                ModerationNotification(
                    title = "Báo cáo mới về ứng xử cần xử lý",
                    message = "Võ Mỹ Hạnh vừa báo cáo lời lẽ xúc phạm trong trao đổi nhóm.",
                    targetType = NotificationTargetType.REPORT,
                    targetId = extraNewReportId,
                    isRead = false,
                    createdAt = now - 45 * 60_000L
                )
            )
            dao.insertModerationNotification(
                ModerationNotification(
                    title = "Admin yêu cầu đối chiếu gian lận đánh giá",
                    message = "Hồ sơ nghi ngờ gian lận đánh giá vừa được Quản trị viên trả về để bổ sung.",
                    targetType = NotificationTargetType.REPORT,
                    targetId = extraAdminReturnId,
                    isRead = false,
                    createdAt = now - 5 * hour
                )
            )
            dao.insertModerationNotification(
                ModerationNotification(
                    title = "4 minh chứng kỹ năng mới chờ duyệt",
                    message = "Đỗ Hoàng Dũng, Võ Mỹ Hạnh và Phạm Minh Chi vừa nộp hồ sơ minh chứng mới.",
                    targetType = NotificationTargetType.SKILL_PROOF,
                    targetId = extraPendingProofId,
                    isRead = false,
                    createdAt = now - 75 * 60_000L
                )
            )
        }

        if (dao.getNotificationCount() < 9) {
            dao.insertModerationNotification(
                ModerationNotification(
                    title = "Báo cáo spam bán phần mềm vừa gửi",
                    message = "Trần Phước Bình vừa báo cáo hành vi rao bán tài khoản không rõ nguồn gốc.",
                    targetType = NotificationTargetType.REPORT,
                    targetId = batch3NewReportId,
                    isRead = false,
                    createdAt = now - 20 * 60_000L
                )
            )
            dao.insertModerationNotification(
                ModerationNotification(
                    title = "Admin trả lại hồ sơ đe dọa bạn học",
                    message = "Quản trị viên yêu cầu bổ sung số lượng tài khoản bị ảnh hưởng trước khi khóa vĩnh viễn.",
                    targetType = NotificationTargetType.REPORT,
                    targetId = batch3AdminReturnId,
                    isRead = false,
                    createdAt = now - 3 * hour
                )
            )
        }
    }

    private suspend fun seedDefaultDataWithoutLock() {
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
                fullName = "Bùi Tá Lanh",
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
        dao.insertReport(
            Report(
                authorId = anhId,
                targetId = binhId,
                reason = "Báo cáo mẫu: Hẹn lịch học nhưng chưa phản hồi đúng giờ.",
                status = ReportStatus.NEW,
                category = "Lịch học",
                evidence = "Lịch học hẹn lúc 19:00 ngày hôm qua tại thư viện nhưng chưa có phản hồi xác nhận."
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
        val author = requireActiveActor(authorId)
        requireActiveActor(targetId)
        require(authorId != targetId) { "Không thể tự báo cáo chính mình" }
        require(reason.isNotBlank()) { "Vui lòng nhập lý do báo cáo" }
        val reportId = dao.insertReport(
            Report(
                authorId = authorId,
                targetId = targetId,
                reason = reason.trim()
            )
        )
        dao.insertModerationNotification(
            ModerationNotification(
                title = "Báo cáo mới #$reportId",
                message = "${author.fullName} vừa gửi báo cáo vi phạm mới cần xem xét.",
                targetType = NotificationTargetType.REPORT,
                targetId = reportId
            )
        )
    }

    suspend fun handleReport(
        actorId: Long,
        reportId: Long,
        nextStatus: String,
        decision: String,
        actionTaken: String = ModerationAction.NONE
    ) {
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
            require(
                nextStatus in listOf(
                    ReportStatus.RESOLVED,
                    ReportStatus.DISMISSED,
                    ReportStatus.ADMIN_NEED_INFO
                )
            ) { "Trạng thái xử lý cho báo cáo chuyển cấp không hợp lệ" }
        } else if (report.status == ReportStatus.ADMIN_NEED_INFO) {
            require(
                nextStatus in listOf(
                    ReportStatus.ESCALATED,
                    ReportStatus.NEED_INFO,
                    ReportStatus.RESOLVED,
                    ReportStatus.DISMISSED
                )
            ) { "Hồ sơ đang chờ bổ sung từ Quản trị cần được bổ sung và chuyển lại" }
            if (actor.role == Role.MODERATOR) {
                require(nextStatus == ReportStatus.ESCALATED || nextStatus == ReportStatus.NEED_INFO) {
                    "Kiểm duyệt viên cần bổ sung thông tin và chuyển lại Quản trị viên"
                }
            }
        } else {
            require(
                nextStatus in listOf(
                    ReportStatus.IN_REVIEW,
                    ReportStatus.NEED_INFO,
                    ReportStatus.ESCALATED,
                    ReportStatus.RESOLVED,
                    ReportStatus.DISMISSED
                )
            ) { "Trạng thái xử lý không hợp lệ" }
        }
        if (nextStatus == ReportStatus.ADMIN_NEED_INFO) {
            require(actor.role == Role.ADMIN) {
                "Chỉ Quản trị viên mới có thể gửi yêu cầu bổ sung về Kiểm duyệt viên"
            }
        }
        require(decision.isNotBlank()) { "Vui lòng nhập ghi chú xử lý" }

        val cleanDecision = decision.trim()
        val effectiveAction = if (nextStatus == ReportStatus.RESOLVED) actionTaken else report.actionTaken
        dao.updateReport(
            report.copy(
                status = nextStatus,
                decision = "${actor.fullName}: $cleanDecision",
                actionTaken = effectiveAction
            )
        )
        if (actor.role == Role.ADMIN) {
            dao.insertAuditLog(
                AuditLog(
                    actorId = actor.id,
                    actorName = actor.fullName,
                    action = "Xử lý báo cáo ($nextStatus)",
                    targetLabel = "Báo cáo #${report.id}",
                    reason = cleanDecision
                )
            )
        }
        dao.insertReportHistory(
            ReportHistory(
                reportId = reportId,
                actorId = actor.id,
                actorName = actor.fullName,
                actorRole = actor.role,
                status = nextStatus,
                actionTaken = if (nextStatus == ReportStatus.RESOLVED) actionTaken else ModerationAction.NONE,
                note = cleanDecision
            )
        )
        if (nextStatus == ReportStatus.ADMIN_NEED_INFO) {
            dao.insertModerationNotification(
                ModerationNotification(
                    title = "Quản trị viên yêu cầu bổ sung hồ sơ #$reportId",
                    message = "${actor.fullName}: $cleanDecision",
                    targetType = NotificationTargetType.REPORT,
                    targetId = reportId
                )
            )
        }
    }

    suspend fun reviewSkillProof(actorId: Long, proofId: Long, approve: Boolean, note: String) {
        val actor = requireActiveActor(actorId)
        require(actor.role == Role.MODERATOR || actor.role == Role.ADMIN) {
            "Chỉ Kiểm duyệt viên hoặc Quản trị viên mới được duyệt minh chứng kỹ năng"
        }
        val proof = dao.getSkillProofById(proofId)
            ?: throw IllegalStateException("Không tìm thấy hồ sơ minh chứng kỹ năng")
        require(proof.status == SkillProofStatus.PENDING) {
            "Minh chứng kỹ năng này đã được xử lý trước đó"
        }
        require(note.isNotBlank()) { "Vui lòng nhập ghi chú kết quả duyệt" }

        val nextStatus = if (approve) SkillProofStatus.APPROVED else SkillProofStatus.REJECTED
        dao.updateSkillProof(
            proof.copy(
                status = nextStatus,
                reviewNote = note.trim(),
                reviewedBy = actor.fullName
            )
        )

        if (approve) {
            val learner = dao.getAccountById(proof.learnerId)
            if (learner != null) {
                val existingSkills = learner.shareSkills
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                val alreadyHas = existingSkills.any { it.equals(proof.skillName, ignoreCase = true) }
                if (!alreadyHas) {
                    val updatedSkills = (existingSkills + proof.skillName).joinToString(", ")
                    dao.updateAccount(learner.copy(shareSkills = updatedSkills))
                }
            }
        }
    }

    suspend fun markNotificationRead(notificationId: Long) {
        dao.markNotificationRead(notificationId)
    }

    suspend fun markAllNotificationsRead() {
        dao.markAllNotificationsRead()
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
        private val seedMutex = Mutex()
    }
}
