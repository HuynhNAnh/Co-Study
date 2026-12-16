package com.ute.co_study.data.remote

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SupabaseApiService {

    // ============================ ACCOUNTS ============================

    @GET("rest/v1/accounts")
    suspend fun getAllAccounts(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<AccountRowDto>

    @GET("rest/v1/accounts")
    suspend fun getAccountByEmail(
        @Query("email") emailFilter: String,
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 1
    ): List<AccountRowDto>

    @GET("rest/v1/accounts")
    suspend fun getAccountById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 1
    ): List<AccountRowDto>

    @POST("rest/v1/accounts")
    suspend fun insertAccount(
        @Body body: AccountInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<AccountRowDto>

    @PATCH("rest/v1/accounts")
    suspend fun updateAccount(
        @Query("id") idFilter: String,
        @Body body: AccountUpdateDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<AccountRowDto>

    // ============================ SKILLS ============================

    @GET("rest/v1/skills")
    suspend fun getAllSkills(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<SkillRowDto>

    @POST("rest/v1/skills")
    suspend fun insertSkill(
        @Body body: SkillInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<SkillRowDto>

    @PATCH("rest/v1/skills")
    suspend fun updateSkill(
        @Query("id") idFilter: String,
        @Body body: SkillInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<SkillRowDto>

    @DELETE("rest/v1/skills")
    suspend fun deleteSkill(
        @Query("id") idFilter: String
    ): Response<Unit>

    // ============================ CONNECTIONS ============================

    @GET("rest/v1/connections")
    suspend fun getAllConnections(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<ConnectionRowDto>

    @POST("rest/v1/connections")
    suspend fun insertConnection(
        @Body body: ConnectionInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ConnectionRowDto>

    @PATCH("rest/v1/connections")
    suspend fun updateConnection(
        @Query("id") idFilter: String,
        @Body body: ConnectionUpdateDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ConnectionRowDto>

    // ============================ SESSIONS ============================

    @GET("rest/v1/sessions")
    suspend fun getAllSessions(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<StudySessionRowDto>

    @GET("rest/v1/sessions")
    suspend fun getSessionById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 1
    ): List<StudySessionRowDto>

    @POST("rest/v1/sessions")
    suspend fun insertSession(
        @Body body: StudySessionInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<StudySessionRowDto>

    @PATCH("rest/v1/sessions")
    suspend fun updateSession(
        @Query("id") idFilter: String,
        @Body body: StudySessionUpdateDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<StudySessionRowDto>

    // ============================ MESSAGES ============================

    @GET("rest/v1/messages")
    suspend fun getAllMessages(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<ChatMessageRowDto>

    @POST("rest/v1/messages")
    suspend fun insertMessage(
        @Body body: ChatMessageInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ChatMessageRowDto>

    // ============================ REPORTS ============================

    @GET("rest/v1/reports")
    suspend fun getAllReports(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<ReportRowDto>

    @GET("rest/v1/reports")
    suspend fun getReportById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 1
    ): List<ReportRowDto>

    @POST("rest/v1/reports")
    suspend fun insertReport(
        @Body body: ReportInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ReportRowDto>

    @PATCH("rest/v1/reports")
    suspend fun updateReport(
        @Query("id") idFilter: String,
        @Body body: ReportUpdateDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ReportRowDto>

    // ============================ REPORT HISTORY ============================

    @GET("rest/v1/report_history")
    suspend fun getAllReportHistories(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<ReportHistoryRowDto>

    @POST("rest/v1/report_history")
    suspend fun insertReportHistory(
        @Body body: ReportHistoryInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ReportHistoryRowDto>

    // ============================ SKILL PROOFS ============================

    @GET("rest/v1/skill_proofs")
    suspend fun getAllSkillProofs(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<SkillProofRowDto>

    @GET("rest/v1/skill_proofs")
    suspend fun getSkillProofById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 1
    ): List<SkillProofRowDto>

    @POST("rest/v1/skill_proofs")
    suspend fun insertSkillProof(
        @Body body: SkillProofInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<SkillProofRowDto>

    @PATCH("rest/v1/skill_proofs")
    suspend fun updateSkillProof(
        @Query("id") idFilter: String,
        @Body body: SkillProofUpdateDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<SkillProofRowDto>

    // ============================ MODERATION NOTIFICATIONS ============================

    @GET("rest/v1/moderation_notifications")
    suspend fun getAllModerationNotifications(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<ModerationNotificationRowDto>

    @POST("rest/v1/moderation_notifications")
    suspend fun insertModerationNotification(
        @Body body: ModerationNotificationInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ModerationNotificationRowDto>

    @PATCH("rest/v1/moderation_notifications")
    suspend fun markNotificationRead(
        @Query("id") idFilter: String,
        @Body body: NotificationReadPatchDto = NotificationReadPatchDto(true),
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ModerationNotificationRowDto>

    @PATCH("rest/v1/moderation_notifications")
    suspend fun markAllNotificationsRead(
        @Query("is_read") isReadFilter: String = "eq.false",
        @Body body: NotificationReadPatchDto = NotificationReadPatchDto(true),
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ModerationNotificationRowDto>

    // ============================ REVIEWS ============================

    @GET("rest/v1/reviews")
    suspend fun getAllReviews(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<ReviewRowDto>

    @POST("rest/v1/reviews")
    suspend fun insertReview(
        @Body body: ReviewInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ReviewRowDto>

    // ============================ SYSTEM CONFIG ============================

    @GET("rest/v1/system_config")
    suspend fun getAllSystemConfigs(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<SystemConfigDto>

    @POST("rest/v1/system_config")
    suspend fun upsertSystemConfig(
        @Body body: SystemConfigDto,
        @Header("Prefer") prefer: String = PREFER_UPSERT_REPRESENTATION
    ): List<SystemConfigDto>

    // ============================ AUDIT LOGS ============================

    @GET("rest/v1/audit_logs")
    suspend fun getAllAuditLogs(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.asc"
    ): List<AuditLogRowDto>

    @POST("rest/v1/audit_logs")
    suspend fun insertAuditLog(
        @Body body: AuditLogInsertDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<AuditLogRowDto>

    // ============================ SUPABASE STORAGE ============================

    @POST("storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}/{objectPath}")
    suspend fun uploadStorageObject(
        @Path(value = "objectPath", encoded = true) objectPath: String,
        @Body body: RequestBody,
        @Header("x-upsert") upsert: String = "true"
    ): Response<ResponseBody>

    companion object {
        const val PREFER_RETURN_REPRESENTATION = "return=representation"
        const val PREFER_UPSERT_REPRESENTATION = "resolution=merge-duplicates,return=representation"
    }
}
