package com.ute.co_study.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.ute.co_study.model.Account
import com.ute.co_study.model.AuditLog
import com.ute.co_study.model.ChatMessage
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ModerationNotification
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportHistory
import com.ute.co_study.model.Review
import com.ute.co_study.model.Skill
import com.ute.co_study.model.SkillProof
import com.ute.co_study.model.StudySession
import com.ute.co_study.model.SystemConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface CoStudyDao {

    // 1. Truy vấn đọc dạng Flow (tự động phát dữ liệu mới khi DB thay đổi)
    @Query("SELECT * FROM accounts ORDER BY full_name ASC")
    fun getAllAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM skills ORDER BY name ASC")
    fun getAllSkills(): Flow<List<Skill>>

    @Query("SELECT * FROM connections ORDER BY id DESC")
    fun getAllConnections(): Flow<List<Connection>>

    @Query("SELECT * FROM sessions ORDER BY start_at DESC")
    fun getAllSessions(): Flow<List<StudySession>>

    @Query("SELECT * FROM messages ORDER BY created_at DESC, id DESC")
    fun getAllMessages(): Flow<List<ChatMessage>>

    @Query(
        "SELECT * FROM messages WHERE (sender_id = :userA AND recipient_id = :userB) " +
            "OR (sender_id = :userB AND recipient_id = :userA) ORDER BY created_at ASC, id ASC"
    )
    fun getMessagesBetween(userA: Long, userB: Long): Flow<List<ChatMessage>>

    @Query("SELECT * FROM reports ORDER BY id DESC")
    fun getAllReports(): Flow<List<Report>>

    @Query("SELECT * FROM report_history WHERE report_id = :reportId ORDER BY created_at DESC, id DESC")
    fun getReportHistory(reportId: Long): Flow<List<ReportHistory>>

    @Query("SELECT * FROM skill_proofs ORDER BY created_at DESC, id DESC")
    fun getAllSkillProofs(): Flow<List<SkillProof>>

    @Query("SELECT * FROM moderation_notifications ORDER BY created_at DESC, id DESC")
    fun getAllModerationNotifications(): Flow<List<ModerationNotification>>

    @Query("SELECT * FROM reviews ORDER BY id DESC")
    fun getAllReviews(): Flow<List<Review>>

    @Query("SELECT * FROM system_config WHERE id = 1 LIMIT 1")
    fun getSystemConfig(): Flow<SystemConfig?>

    @Query("SELECT * FROM system_config WHERE id = 1 LIMIT 1")
    suspend fun getSystemConfigOnce(): SystemConfig?

    @Query("SELECT * FROM audit_logs ORDER BY created_at DESC, id DESC")
    fun getAllAuditLogs(): Flow<List<AuditLog>>

    // 2. Truy vấn đọc đơn lẻ (suspend fun)
    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): Account?

    @Query("SELECT * FROM accounts WHERE email = :email AND password = :password LIMIT 1")
    suspend fun login(email: String, password: String): Account?

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun getAccountCount(): Int

    @Query(
        "SELECT * FROM connections WHERE (sender_id = :userA AND recipient_id = :userB) " +
            "OR (sender_id = :userB AND recipient_id = :userA) LIMIT 1"
    )
    suspend fun getConnectionBetween(userA: Long, userB: Long): Connection?

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Long): StudySession?

    @Query("SELECT * FROM reports WHERE id = :id LIMIT 1")
    suspend fun getReportById(id: Long): Report?

    @Query(
        "SELECT * FROM reports WHERE author_id = :learnerId AND target_id = :learnerId " +
            "AND category = :category AND status NOT IN ('RESOLVED', 'DISMISSED') " +
            "ORDER BY created_at DESC, id DESC LIMIT 1"
    )
    suspend fun getOpenLockAppeal(learnerId: Long, category: String): Report?

    @Query("SELECT COUNT(*) FROM reports")
    suspend fun getReportCount(): Int

    @Query("SELECT * FROM skill_proofs WHERE id = :id LIMIT 1")
    suspend fun getSkillProofById(id: Long): SkillProof?

    @Query(
        "SELECT * FROM skill_proofs WHERE learner_id = :learnerId " +
            "AND LOWER(skill_name) = LOWER(:skillName) AND status = 'PENDING' LIMIT 1"
    )
    suspend fun getPendingSkillProof(learnerId: Long, skillName: String): SkillProof?

    @Query("SELECT COUNT(*) FROM skill_proofs")
    suspend fun getSkillProofCount(): Int

    @Query("SELECT COUNT(*) FROM moderation_notifications")
    suspend fun getNotificationCount(): Int

    @Query("SELECT COUNT(*) FROM sessions")
    suspend fun getSessionCount(): Int

    @Query("SELECT COUNT(*) FROM sessions WHERE owner_id = :userId OR partner_id = :userId")
    suspend fun getSessionCountForUser(userId: Long): Int

    @Query("SELECT COUNT(*) FROM connections")
    suspend fun getConnectionCount(): Int

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun getMessageCount(): Int

    @Query("SELECT COUNT(*) FROM reviews")
    suspend fun getReviewCount(): Int

    @Query("SELECT * FROM skills WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getSkillByName(name: String): Skill?

    @Query("SELECT * FROM accounts WHERE email = :email LIMIT 1")
    suspend fun getAccountByEmail(email: String): Account?

    // 3. Thao tác ghi CRUD (suspend fun chạy trên Dispatchers.IO)
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(account: Account): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSkill(skill: Skill): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertConnection(connection: Connection): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSession(session: StudySession): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMessage(message: ChatMessage): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReport(report: Report): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReportHistory(history: ReportHistory): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSkillProof(proof: SkillProof): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertModerationNotification(notification: ModerationNotification): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReview(review: Review): Long

    @Update
    suspend fun updateAccount(account: Account)

    @Update
    suspend fun updateSkill(skill: Skill)

    @Update
    suspend fun updateConnection(connection: Connection)

    @Update
    suspend fun updateSession(session: StudySession)

    @Update
    suspend fun updateReport(report: Report)

    @Update
    suspend fun updateSkillProof(proof: SkillProof)

    @Query("UPDATE moderation_notifications SET is_read = 1 WHERE id = :notificationId")
    suspend fun markNotificationRead(notificationId: Long)

    @Query("UPDATE moderation_notifications SET is_read = 1 WHERE is_read = 0")
    suspend fun markAllNotificationsRead()

    @Delete
    suspend fun deleteSkill(skill: Skill)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSystemConfig(config: SystemConfig)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(log: AuditLog): Long

    // 4. Thao tác @Upsert an toàn khóa ngoại (KHÔNG kích hoạt ON DELETE CASCADE) phục vụ đồng bộ Supabase -> Room
    @Upsert
    suspend fun upsertAccount(account: Account)

    @Upsert
    suspend fun upsertAccounts(items: List<Account>)

    @Upsert
    suspend fun upsertSkill(skill: Skill)

    @Upsert
    suspend fun upsertSkills(items: List<Skill>)

    @Upsert
    suspend fun upsertConnection(connection: Connection)

    @Upsert
    suspend fun upsertConnections(items: List<Connection>)

    @Upsert
    suspend fun upsertSession(session: StudySession)

    @Upsert
    suspend fun upsertSessions(items: List<StudySession>)

    @Upsert
    suspend fun upsertMessage(message: ChatMessage)

    @Upsert
    suspend fun upsertMessages(items: List<ChatMessage>)

    @Upsert
    suspend fun upsertReport(report: Report)

    @Upsert
    suspend fun upsertReports(items: List<Report>)

    @Upsert
    suspend fun upsertReportHistory(history: ReportHistory)

    @Upsert
    suspend fun upsertReportHistories(items: List<ReportHistory>)

    @Upsert
    suspend fun upsertSkillProof(proof: SkillProof)

    @Upsert
    suspend fun upsertSkillProofs(items: List<SkillProof>)

    @Upsert
    suspend fun upsertModerationNotification(notification: ModerationNotification)

    @Upsert
    suspend fun upsertModerationNotifications(items: List<ModerationNotification>)

    @Upsert
    suspend fun upsertReview(review: Review)

    @Upsert
    suspend fun upsertReviews(items: List<Review>)

    @Upsert
    suspend fun upsertSystemConfigs(items: List<SystemConfig>)

    @Upsert
    suspend fun upsertAuditLog(log: AuditLog)

    @Upsert
    suspend fun upsertAuditLogs(items: List<AuditLog>)

    // 5. Truy vấn ID và xóa có chọn lọc phục vụ đồng bộ snapshot giữa 3 máy
    @Query("SELECT id FROM accounts")
    suspend fun getAllAccountIds(): List<Long>

    @Query("DELETE FROM accounts WHERE id IN (:ids)")
    suspend fun deleteAccountsByIds(ids: List<Long>)

    @Query("SELECT id FROM skills")
    suspend fun getAllSkillIds(): List<Long>

    @Query("DELETE FROM skills WHERE id IN (:ids)")
    suspend fun deleteSkillsByIds(ids: List<Long>)

    @Query("SELECT id FROM connections")
    suspend fun getAllConnectionIds(): List<Long>

    @Query("DELETE FROM connections WHERE id IN (:ids)")
    suspend fun deleteConnectionsByIds(ids: List<Long>)

    @Query("SELECT id FROM sessions")
    suspend fun getAllSessionIds(): List<Long>

    @Query("DELETE FROM sessions WHERE id IN (:ids)")
    suspend fun deleteSessionsByIds(ids: List<Long>)

    @Query("SELECT id FROM messages")
    suspend fun getAllMessageIds(): List<Long>

    @Query("DELETE FROM messages WHERE id IN (:ids)")
    suspend fun deleteMessagesByIds(ids: List<Long>)

    @Query("SELECT id FROM reports")
    suspend fun getAllReportIds(): List<Long>

    @Query("DELETE FROM reports WHERE id IN (:ids)")
    suspend fun deleteReportsByIds(ids: List<Long>)

    @Query("SELECT id FROM report_history")
    suspend fun getAllReportHistoryIds(): List<Long>

    @Query("DELETE FROM report_history WHERE id IN (:ids)")
    suspend fun deleteReportHistoriesByIds(ids: List<Long>)

    @Query("SELECT id FROM skill_proofs")
    suspend fun getAllSkillProofIds(): List<Long>

    @Query("DELETE FROM skill_proofs WHERE id IN (:ids)")
    suspend fun deleteSkillProofsByIds(ids: List<Long>)

    @Query("SELECT id FROM moderation_notifications")
    suspend fun getAllModerationNotificationIds(): List<Long>

    @Query("DELETE FROM moderation_notifications WHERE id IN (:ids)")
    suspend fun deleteModerationNotificationsByIds(ids: List<Long>)

    @Query("SELECT id FROM reviews")
    suspend fun getAllReviewIds(): List<Long>

    @Query("DELETE FROM reviews WHERE id IN (:ids)")
    suspend fun deleteReviewsByIds(ids: List<Long>)

    @Query("SELECT id FROM system_config")
    suspend fun getAllSystemConfigIds(): List<Long>

    @Query("DELETE FROM system_config WHERE id IN (:ids)")
    suspend fun deleteSystemConfigsByIds(ids: List<Long>)

    @Query("SELECT id FROM audit_logs")
    suspend fun getAllAuditLogIds(): List<Long>

    @Query("DELETE FROM audit_logs WHERE id IN (:ids)")
    suspend fun deleteAuditLogsByIds(ids: List<Long>)

    // 6. Xóa sạch cache cục bộ theo thứ tự con -> cha khi khởi tạo lần đầu từ DB offline cũ sang Supabase
    @Query("DELETE FROM reviews")
    suspend fun clearReviews()

    @Query("DELETE FROM report_history")
    suspend fun clearReportHistory()

    @Query("DELETE FROM connections")
    suspend fun clearConnections()

    @Query("DELETE FROM sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("DELETE FROM reports")
    suspend fun clearReports()

    @Query("DELETE FROM skill_proofs")
    suspend fun clearSkillProofs()

    @Query("DELETE FROM moderation_notifications")
    suspend fun clearModerationNotifications()

    @Query("DELETE FROM audit_logs")
    suspend fun clearAuditLogs()

    @Query("DELETE FROM skills")
    suspend fun clearSkills()

    @Query("DELETE FROM system_config")
    suspend fun clearSystemConfig()

    @Query("DELETE FROM accounts")
    suspend fun clearAccounts()
}
