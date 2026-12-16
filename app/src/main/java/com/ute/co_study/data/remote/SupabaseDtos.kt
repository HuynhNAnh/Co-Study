package com.ute.co_study.data.remote

import com.google.gson.annotations.SerializedName
import com.ute.co_study.model.Account
import com.ute.co_study.model.AuditLog
import com.ute.co_study.model.ChatMessage
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.ModerationAction
import com.ute.co_study.model.ModerationNotification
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

// ============================ 1. ACCOUNTS ============================

data class AccountRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("email") val email: String = "",
    @SerializedName("password") val password: String = "",
    @SerializedName("full_name") val fullName: String = "",
    @SerializedName("role") val role: String = Role.LEARNER,
    @SerializedName("bio") val bio: String = "",
    @SerializedName("share_skills") val shareSkills: String = "",
    @SerializedName("learn_skills") val learnSkills: String = "",
    @SerializedName("blocked") val blocked: Boolean = false,
    @SerializedName("lock_reason") val lockReason: String = "",
    @SerializedName("avatar_path") val avatarPath: String = ""
)

data class AccountInsertDto(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("role") val role: String = Role.LEARNER,
    @SerializedName("bio") val bio: String = "",
    @SerializedName("share_skills") val shareSkills: String = "",
    @SerializedName("learn_skills") val learnSkills: String = "",
    @SerializedName("blocked") val blocked: Boolean = false,
    @SerializedName("lock_reason") val lockReason: String = "",
    @SerializedName("avatar_path") val avatarPath: String = ""
)

data class AccountUpdateDto(
    @SerializedName("full_name") val fullName: String,
    @SerializedName("role") val role: String,
    @SerializedName("bio") val bio: String,
    @SerializedName("share_skills") val shareSkills: String,
    @SerializedName("learn_skills") val learnSkills: String,
    @SerializedName("blocked") val blocked: Boolean,
    @SerializedName("lock_reason") val lockReason: String,
    @SerializedName("avatar_path") val avatarPath: String
)

fun AccountRowDto.toEntity() = Account(
    id = id,
    email = email,
    password = password,
    fullName = fullName,
    role = role,
    bio = bio,
    shareSkills = shareSkills,
    learnSkills = learnSkills,
    blocked = blocked,
    lockReason = lockReason,
    avatarPath = avatarPath
)

fun Account.toInsertDto() = AccountInsertDto(
    email = email,
    password = password,
    fullName = fullName,
    role = role,
    bio = bio,
    shareSkills = shareSkills,
    learnSkills = learnSkills,
    blocked = blocked,
    lockReason = lockReason,
    avatarPath = avatarPath
)

fun Account.toUpdateDto() = AccountUpdateDto(
    fullName = fullName,
    role = role,
    bio = bio,
    shareSkills = shareSkills,
    learnSkills = learnSkills,
    blocked = blocked,
    lockReason = lockReason,
    avatarPath = avatarPath
)

// ============================ 2. SKILLS ============================

data class SkillRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String = ""
)

data class SkillInsertDto(
    @SerializedName("name") val name: String
)

fun SkillRowDto.toEntity() = Skill(id = id, name = name)
fun Skill.toInsertDto() = SkillInsertDto(name = name)

// ============================ 3. CONNECTIONS ============================

data class ConnectionRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("sender_id") val senderId: Long = 0L,
    @SerializedName("recipient_id") val recipientId: Long = 0L,
    @SerializedName("status") val status: String = ConnectionStatus.PENDING
)

data class ConnectionInsertDto(
    @SerializedName("sender_id") val senderId: Long,
    @SerializedName("recipient_id") val recipientId: Long,
    @SerializedName("status") val status: String = ConnectionStatus.PENDING
)

data class ConnectionUpdateDto(
    @SerializedName("status") val status: String
)

fun ConnectionRowDto.toEntity() = Connection(
    id = id,
    senderId = senderId,
    recipientId = recipientId,
    status = status
)

fun Connection.toInsertDto() = ConnectionInsertDto(
    senderId = senderId,
    recipientId = recipientId,
    status = status
)

// ============================ 4. SESSIONS ============================

data class StudySessionRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("owner_id") val ownerId: Long = 0L,
    @SerializedName("partner_id") val partnerId: Long = 0L,
    @SerializedName("subject") val subject: String = "",
    @SerializedName("start_at") val startAt: Long = 0L,
    @SerializedName("minutes") val minutes: Int = 0,
    @SerializedName("place") val place: String = "",
    @SerializedName("status") val status: String = SessionStatus.PENDING
)

data class StudySessionInsertDto(
    @SerializedName("owner_id") val ownerId: Long,
    @SerializedName("partner_id") val partnerId: Long,
    @SerializedName("subject") val subject: String,
    @SerializedName("start_at") val startAt: Long,
    @SerializedName("minutes") val minutes: Int,
    @SerializedName("place") val place: String,
    @SerializedName("status") val status: String = SessionStatus.PENDING
)

data class StudySessionUpdateDto(
    @SerializedName("status") val status: String
)

fun StudySessionRowDto.toEntity() = StudySession(
    id = id,
    ownerId = ownerId,
    partnerId = partnerId,
    subject = subject,
    startAt = startAt,
    minutes = minutes,
    place = place,
    status = status
)

fun StudySession.toInsertDto() = StudySessionInsertDto(
    ownerId = ownerId,
    partnerId = partnerId,
    subject = subject,
    startAt = startAt,
    minutes = minutes,
    place = place,
    status = status
)

// ============================ 5. MESSAGES ============================

data class ChatMessageRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("sender_id") val senderId: Long = 0L,
    @SerializedName("recipient_id") val recipientId: Long = 0L,
    @SerializedName("content") val content: String = "",
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class ChatMessageInsertDto(
    @SerializedName("sender_id") val senderId: Long,
    @SerializedName("recipient_id") val recipientId: Long,
    @SerializedName("content") val content: String,
    @SerializedName("created_at") val createdAt: Long
)

fun ChatMessageRowDto.toEntity() = ChatMessage(
    id = id,
    senderId = senderId,
    recipientId = recipientId,
    content = content,
    createdAt = createdAt
)

fun ChatMessage.toInsertDto() = ChatMessageInsertDto(
    senderId = senderId,
    recipientId = recipientId,
    content = content,
    createdAt = createdAt
)

// ============================ 6. REPORTS ============================

data class ReportRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("author_id") val authorId: Long = 0L,
    @SerializedName("target_id") val targetId: Long = 0L,
    @SerializedName("reason") val reason: String = "",
    @SerializedName("status") val status: String = ReportStatus.NEW,
    @SerializedName("decision") val decision: String = "",
    @SerializedName("category") val category: String = "Khác",
    @SerializedName("evidence") val evidence: String = "",
    @SerializedName("action_taken") val actionTaken: String = ModerationAction.NONE,
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class ReportInsertDto(
    @SerializedName("author_id") val authorId: Long,
    @SerializedName("target_id") val targetId: Long,
    @SerializedName("reason") val reason: String,
    @SerializedName("status") val status: String = ReportStatus.NEW,
    @SerializedName("decision") val decision: String = "",
    @SerializedName("category") val category: String = "Khác",
    @SerializedName("evidence") val evidence: String = "",
    @SerializedName("action_taken") val actionTaken: String = ModerationAction.NONE,
    @SerializedName("created_at") val createdAt: Long
)

data class ReportUpdateDto(
    @SerializedName("status") val status: String,
    @SerializedName("decision") val decision: String,
    @SerializedName("action_taken") val actionTaken: String
)

fun ReportRowDto.toEntity() = Report(
    id = id,
    authorId = authorId,
    targetId = targetId,
    reason = reason,
    status = status,
    decision = decision,
    category = category,
    evidence = evidence,
    actionTaken = actionTaken,
    createdAt = createdAt
)

fun Report.toInsertDto() = ReportInsertDto(
    authorId = authorId,
    targetId = targetId,
    reason = reason,
    status = status,
    decision = decision,
    category = category,
    evidence = evidence,
    actionTaken = actionTaken,
    createdAt = createdAt
)

fun Report.toUpdateDto() = ReportUpdateDto(
    status = status,
    decision = decision,
    actionTaken = actionTaken
)

// ============================ 7. REPORT HISTORY ============================

data class ReportHistoryRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("report_id") val reportId: Long = 0L,
    @SerializedName("actor_id") val actorId: Long = 0L,
    @SerializedName("actor_name") val actorName: String = "",
    @SerializedName("actor_role") val actorRole: String = "",
    @SerializedName("status") val status: String = "",
    @SerializedName("action_taken") val actionTaken: String = ModerationAction.NONE,
    @SerializedName("note") val note: String = "",
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class ReportHistoryInsertDto(
    @SerializedName("report_id") val reportId: Long,
    @SerializedName("actor_id") val actorId: Long,
    @SerializedName("actor_name") val actorName: String,
    @SerializedName("actor_role") val actorRole: String,
    @SerializedName("status") val status: String,
    @SerializedName("action_taken") val actionTaken: String,
    @SerializedName("note") val note: String,
    @SerializedName("created_at") val createdAt: Long
)

fun ReportHistoryRowDto.toEntity() = ReportHistory(
    id = id,
    reportId = reportId,
    actorId = actorId,
    actorName = actorName,
    actorRole = actorRole,
    status = status,
    actionTaken = actionTaken,
    note = note,
    createdAt = createdAt
)

fun ReportHistory.toInsertDto() = ReportHistoryInsertDto(
    reportId = reportId,
    actorId = actorId,
    actorName = actorName,
    actorRole = actorRole,
    status = status,
    actionTaken = actionTaken,
    note = note,
    createdAt = createdAt
)

// ============================ 8. SKILL PROOFS ============================

data class SkillProofRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("learner_id") val learnerId: Long = 0L,
    @SerializedName("skill_name") val skillName: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("evidence_detail") val evidenceDetail: String = "",
    @SerializedName("attachment_path") val attachmentPath: String = "",
    @SerializedName("status") val status: String = SkillProofStatus.PENDING,
    @SerializedName("review_note") val reviewNote: String = "",
    @SerializedName("reviewed_by") val reviewedBy: String = "",
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class SkillProofInsertDto(
    @SerializedName("learner_id") val learnerId: Long,
    @SerializedName("skill_name") val skillName: String,
    @SerializedName("title") val title: String,
    @SerializedName("evidence_detail") val evidenceDetail: String,
    @SerializedName("attachment_path") val attachmentPath: String,
    @SerializedName("status") val status: String = SkillProofStatus.PENDING,
    @SerializedName("review_note") val reviewNote: String = "",
    @SerializedName("reviewed_by") val reviewedBy: String = "",
    @SerializedName("created_at") val createdAt: Long
)

data class SkillProofUpdateDto(
    @SerializedName("status") val status: String,
    @SerializedName("review_note") val reviewNote: String,
    @SerializedName("reviewed_by") val reviewedBy: String
)

fun SkillProofRowDto.toEntity() = SkillProof(
    id = id,
    learnerId = learnerId,
    skillName = skillName,
    title = title,
    evidenceDetail = evidenceDetail,
    attachmentPath = attachmentPath,
    status = status,
    reviewNote = reviewNote,
    reviewedBy = reviewedBy,
    createdAt = createdAt
)

fun SkillProof.toInsertDto() = SkillProofInsertDto(
    learnerId = learnerId,
    skillName = skillName,
    title = title,
    evidenceDetail = evidenceDetail,
    attachmentPath = attachmentPath,
    status = status,
    reviewNote = reviewNote,
    reviewedBy = reviewedBy,
    createdAt = createdAt
)

fun SkillProof.toUpdateDto() = SkillProofUpdateDto(
    status = status,
    reviewNote = reviewNote,
    reviewedBy = reviewedBy
)

// ============================ 9. MODERATION NOTIFICATIONS ============================

data class ModerationNotificationRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("title") val title: String = "",
    @SerializedName("message") val message: String = "",
    @SerializedName("target_type") val targetType: String = "",
    @SerializedName("target_id") val targetId: Long = 0L,
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class ModerationNotificationInsertDto(
    @SerializedName("title") val title: String,
    @SerializedName("message") val message: String,
    @SerializedName("target_type") val targetType: String,
    @SerializedName("target_id") val targetId: Long,
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("created_at") val createdAt: Long
)

data class NotificationReadPatchDto(
    @SerializedName("is_read") val isRead: Boolean = true
)

fun ModerationNotificationRowDto.toEntity() = ModerationNotification(
    id = id,
    title = title,
    message = message,
    targetType = targetType,
    targetId = targetId,
    isRead = isRead,
    createdAt = createdAt
)

fun ModerationNotification.toInsertDto() = ModerationNotificationInsertDto(
    title = title,
    message = message,
    targetType = targetType,
    targetId = targetId,
    isRead = isRead,
    createdAt = createdAt
)

// ============================ 10. REVIEWS ============================

data class ReviewRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("session_id") val sessionId: Long = 0L,
    @SerializedName("author_id") val authorId: Long = 0L,
    @SerializedName("stars") val stars: Int = 5,
    @SerializedName("comment") val comment: String = ""
)

data class ReviewInsertDto(
    @SerializedName("session_id") val sessionId: Long,
    @SerializedName("author_id") val authorId: Long,
    @SerializedName("stars") val stars: Int,
    @SerializedName("comment") val comment: String
)

fun ReviewRowDto.toEntity() = Review(
    id = id,
    sessionId = sessionId,
    authorId = authorId,
    stars = stars,
    comment = comment
)

fun Review.toInsertDto() = ReviewInsertDto(
    sessionId = sessionId,
    authorId = authorId,
    stars = stars,
    comment = comment
)

// ============================ 11. SYSTEM CONFIG ============================

data class SystemConfigDto(
    @SerializedName("id") val id: Long = 1L,
    @SerializedName("daily_invite_limit") val dailyInviteLimit: Int = 10,
    @SerializedName("min_study_minutes") val minStudyMinutes: Int = 25,
    @SerializedName("confirm_hours") val confirmHours: Int = 48,
    @SerializedName("streak_milestone_1") val streakMilestone1: Int = 3,
    @SerializedName("streak_milestone_2") val streakMilestone2: Int = 7,
    @SerializedName("streak_milestone_3") val streakMilestone3: Int = 30,
    @SerializedName("partner_session_badge_count") val partnerSessionBadgeCount: Int = 5,
    @SerializedName("report_deadline_hours") val reportDeadlineHours: Int = 168
)

fun SystemConfigDto.toEntity() = SystemConfig(
    id = id,
    dailyInviteLimit = dailyInviteLimit,
    minStudyMinutes = minStudyMinutes,
    confirmHours = confirmHours,
    streakMilestone1 = streakMilestone1,
    streakMilestone2 = streakMilestone2,
    streakMilestone3 = streakMilestone3,
    partnerSessionBadgeCount = partnerSessionBadgeCount,
    reportDeadlineHours = reportDeadlineHours
)

fun SystemConfig.toDto() = SystemConfigDto(
    id = id,
    dailyInviteLimit = dailyInviteLimit,
    minStudyMinutes = minStudyMinutes,
    confirmHours = confirmHours,
    streakMilestone1 = streakMilestone1,
    streakMilestone2 = streakMilestone2,
    streakMilestone3 = streakMilestone3,
    partnerSessionBadgeCount = partnerSessionBadgeCount,
    reportDeadlineHours = reportDeadlineHours
)

// ============================ 12. AUDIT LOGS ============================

data class AuditLogRowDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("actor_id") val actorId: Long = 0L,
    @SerializedName("actor_name") val actorName: String = "",
    @SerializedName("action") val action: String = "",
    @SerializedName("target_label") val targetLabel: String = "",
    @SerializedName("reason") val reason: String = "",
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class AuditLogInsertDto(
    @SerializedName("actor_id") val actorId: Long,
    @SerializedName("actor_name") val actorName: String,
    @SerializedName("action") val action: String,
    @SerializedName("target_label") val targetLabel: String,
    @SerializedName("reason") val reason: String,
    @SerializedName("created_at") val createdAt: Long
)

fun AuditLogRowDto.toEntity() = AuditLog(
    id = id,
    actorId = actorId,
    actorName = actorName,
    action = action,
    targetLabel = targetLabel,
    reason = reason,
    createdAt = createdAt
)

fun AuditLog.toInsertDto() = AuditLogInsertDto(
    actorId = actorId,
    actorName = actorName,
    action = action,
    targetLabel = targetLabel,
    reason = reason,
    createdAt = createdAt
)

data class RemoteDatabaseSnapshot(
    val accounts: List<Account>,
    val skills: List<Skill>,
    val connections: List<Connection>,
    val sessions: List<StudySession>,
    val messages: List<ChatMessage>,
    val reports: List<Report>,
    val reportHistories: List<ReportHistory>,
    val skillProofs: List<SkillProof>,
    val moderationNotifications: List<ModerationNotification>,
    val reviews: List<Review>,
    val systemConfigs: List<SystemConfig>,
    val auditLogs: List<AuditLog>
)
