package com.ute.co_study.data.remote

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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.File
import java.io.IOException

class SupabaseRemoteDataSource(
    val config: SupabaseConfig,
    private val api: SupabaseApiService
) {

    suspend fun fetchFullSnapshot(): RemoteDatabaseSnapshot = executeRemote {
        coroutineScope {
            val accountsDeferred = async { api.getAllAccounts().map { it.toEntity() } }
            val skillsDeferred = async { api.getAllSkills().map { it.toEntity() } }
            val connectionsDeferred = async { api.getAllConnections().map { it.toEntity() } }
            val sessionsDeferred = async { api.getAllSessions().map { it.toEntity() } }
            val messagesDeferred = async { api.getAllMessages().map { it.toEntity() } }
            val reportsDeferred = async { api.getAllReports().map { it.toEntity() } }
            val reportHistoriesDeferred = async { api.getAllReportHistories().map { it.toEntity() } }
            val skillProofsDeferred = async { api.getAllSkillProofs().map { it.toEntity() } }
            val notificationsDeferred = async { api.getAllModerationNotifications().map { it.toEntity() } }
            val reviewsDeferred = async { api.getAllReviews().map { it.toEntity() } }
            val configsDeferred = async { api.getAllSystemConfigs().map { it.toEntity() } }
            val auditLogsDeferred = async { api.getAllAuditLogs().map { it.toEntity() } }

            RemoteDatabaseSnapshot(
                accounts = accountsDeferred.await(),
                skills = skillsDeferred.await(),
                connections = connectionsDeferred.await(),
                sessions = sessionsDeferred.await(),
                messages = messagesDeferred.await(),
                reports = reportsDeferred.await(),
                reportHistories = reportHistoriesDeferred.await(),
                skillProofs = skillProofsDeferred.await(),
                moderationNotifications = notificationsDeferred.await(),
                reviews = reviewsDeferred.await(),
                systemConfigs = configsDeferred.await(),
                auditLogs = auditLogsDeferred.await()
            )
        }
    }

    suspend fun getAccountByEmail(email: String): Account? = executeRemote {
        api.getAccountByEmail("eq.$email").firstOrNull()?.toEntity()
    }

    suspend fun getAccountById(id: Long): Account? = executeRemote {
        api.getAccountById("eq.$id").firstOrNull()?.toEntity()
    }

    suspend fun insertAccount(account: Account): Account = executeRemote {
        api.insertAccount(account.toInsertDto()).first().toEntity()
    }

    suspend fun updateAccount(account: Account): Account = executeRemote {
        api.updateAccount("eq.${account.id}", account.toUpdateDto()).firstOrNull()?.toEntity() ?: account
    }

    suspend fun insertSkill(skill: Skill): Skill = executeRemote {
        api.insertSkill(skill.toInsertDto()).first().toEntity()
    }

    suspend fun updateSkill(skill: Skill): Skill = executeRemote {
        api.updateSkill("eq.${skill.id}", skill.toInsertDto()).firstOrNull()?.toEntity() ?: skill
    }

    suspend fun deleteSkill(skillId: Long) = executeRemote {
        val response = api.deleteSkill("eq.$skillId")
        if (!response.isSuccessful) {
            throw HttpException(response)
        }
    }

    suspend fun insertConnection(connection: Connection): Connection = executeRemote {
        api.insertConnection(connection.toInsertDto()).first().toEntity()
    }

    suspend fun updateConnection(connection: Connection): Connection = executeRemote {
        api.updateConnection("eq.${connection.id}", ConnectionUpdateDto(connection.status))
            .firstOrNull()?.toEntity() ?: connection
    }

    suspend fun getAllConnections(): List<Connection> = executeRemote {
        api.getAllConnections().map { it.toEntity() }
    }

    suspend fun getSessionById(sessionId: Long): StudySession? = executeRemote {
        api.getSessionById("eq.$sessionId").firstOrNull()?.toEntity()
    }

    suspend fun insertSession(session: StudySession): StudySession = executeRemote {
        api.insertSession(session.toInsertDto()).first().toEntity()
    }

    suspend fun updateSession(session: StudySession): StudySession = executeRemote {
        api.updateSession("eq.${session.id}", StudySessionUpdateDto(session.status))
            .firstOrNull()?.toEntity() ?: session
    }

    suspend fun insertMessage(message: ChatMessage): ChatMessage = executeRemote {
        api.insertMessage(message.toInsertDto()).first().toEntity()
    }

    suspend fun getReportById(reportId: Long): Report? = executeRemote {
        api.getReportById("eq.$reportId").firstOrNull()?.toEntity()
    }

    suspend fun getAllReports(): List<Report> = executeRemote {
        api.getAllReports().map { it.toEntity() }
    }

    suspend fun insertReport(report: Report): Report = executeRemote {
        api.insertReport(report.toInsertDto()).first().toEntity()
    }

    suspend fun updateReport(report: Report): Report = executeRemote {
        api.updateReport("eq.${report.id}", report.toUpdateDto())
            .firstOrNull()?.toEntity() ?: report
    }

    suspend fun insertReportHistory(history: ReportHistory): ReportHistory = executeRemote {
        api.insertReportHistory(history.toInsertDto()).first().toEntity()
    }

    suspend fun getSkillProofById(proofId: Long): SkillProof? = executeRemote {
        api.getSkillProofById("eq.$proofId").firstOrNull()?.toEntity()
    }

    suspend fun getAllSkillProofs(): List<SkillProof> = executeRemote {
        api.getAllSkillProofs().map { it.toEntity() }
    }

    suspend fun insertSkillProof(proof: SkillProof): SkillProof = executeRemote {
        api.insertSkillProof(proof.toInsertDto()).first().toEntity()
    }

    suspend fun updateSkillProof(proof: SkillProof): SkillProof = executeRemote {
        api.updateSkillProof("eq.${proof.id}", proof.toUpdateDto())
            .firstOrNull()?.toEntity() ?: proof
    }

    suspend fun insertModerationNotification(notification: ModerationNotification): ModerationNotification =
        executeRemote {
            api.insertModerationNotification(notification.toInsertDto()).first().toEntity()
        }

    suspend fun markNotificationRead(notificationId: Long): ModerationNotification? = executeRemote {
        api.markNotificationRead("eq.$notificationId").firstOrNull()?.toEntity()
    }

    suspend fun markAllNotificationsRead(): List<ModerationNotification> = executeRemote {
        api.markAllNotificationsRead().map { it.toEntity() }
    }

    suspend fun insertReview(review: Review): Review = executeRemote {
        api.insertReview(review.toInsertDto()).first().toEntity()
    }

    suspend fun getSystemConfigOnce(): SystemConfig? = executeRemote {
        api.getAllSystemConfigs().firstOrNull()?.toEntity()
    }

    suspend fun upsertSystemConfig(config: SystemConfig): SystemConfig = executeRemote {
        api.upsertSystemConfig(config.toDto()).firstOrNull()?.toEntity() ?: config
    }

    suspend fun insertAuditLog(log: AuditLog): AuditLog = executeRemote {
        api.insertAuditLog(log.toInsertDto()).first().toEntity()
    }

    /**
     * Tải ảnh cục bộ lên Supabase Storage bucket công khai (costudy-media) và trả về Public HTTPS URL
     * để cả 3 thiết bị hiển thị được cùng một ảnh đại diện / ảnh minh chứng kỹ năng.
     */
    suspend fun uploadImage(folder: String, fileName: String, localFile: File): String = executeRemote {
        require(localFile.exists() && localFile.length() > 0L) {
            "Không tìm thấy tệp ảnh để tải lên máy chủ"
        }
        val safeFolder = folder.trim('/').replace(Regex("[^a-zA-Z0-9_-]"), "")
        val safeName = fileName.trim('/').replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val objectPath = "$safeFolder/$safeName"
        val bytes = localFile.readBytes()
        val requestBody = bytes.toRequestBody("image/jpeg".toMediaType())

        val response = api.uploadStorageObject(objectPath = objectPath, body = requestBody)
        if (!response.isSuccessful) {
            val detail = response.errorBody()?.string().orEmpty()
            throw IllegalStateException(
                mapHttpError(response.code(), detail, defaultMessage = "Không tải được ảnh lên Supabase Storage")
            )
        }
        "${config.storagePublicBaseUrl}/$objectPath"
    }

    private suspend fun <T> executeRemote(block: suspend () -> T): T {
        return try {
            block()
        } catch (e: HttpException) {
            val errorBody = runCatching { e.response()?.errorBody()?.string().orEmpty() }.getOrDefault("")
            throw IllegalStateException(mapHttpError(e.code(), errorBody), e)
        } catch (e: IOException) {
            throw IllegalStateException(NETWORK_ERROR_MESSAGE, e)
        }
    }

    companion object {
        const val NETWORK_ERROR_MESSAGE =
            "Không có kết nối mạng. Vui lòng kiểm tra Wi-Fi/4G để đồng bộ dữ liệu chung."

        fun mapHttpError(
            statusCode: Int,
            errorBody: String,
            defaultMessage: String = "Lỗi đồng bộ dữ liệu máy chủ (HTTP $statusCode)"
        ): String {
            return when {
                statusCode == 409 || errorBody.contains("23505") ->
                    "Dữ liệu đã tồn tại hoặc đang được sử dụng"
                statusCode == 401 || statusCode == 403 ->
                    "Không có quyền truy cập CSDL Supabase (kiểm tra SUPABASE_ANON_KEY và chính sách RLS)"
                statusCode == 404 ->
                    "Không tìm thấy bảng hoặc Storage bucket trên Supabase (hãy chạy sql/supabase_schema.sql)"
                statusCode >= 500 ->
                    "Máy chủ Supabase đang tạm bận (HTTP $statusCode), vui lòng thử lại sau ít giây"
                else -> defaultMessage
            }
        }
    }
}
