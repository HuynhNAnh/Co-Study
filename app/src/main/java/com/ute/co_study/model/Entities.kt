package com.ute.co_study.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "accounts",
    indices = [Index(value = ["email"], unique = true)]
)
data class Account(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "email")
    val email: String,
    @ColumnInfo(name = "password")
    val password: String,
    @ColumnInfo(name = "full_name")
    val fullName: String,
    @ColumnInfo(name = "role")
    val role: String = Role.LEARNER,
    @ColumnInfo(name = "bio")
    val bio: String = "",
    @ColumnInfo(name = "share_skills")
    val shareSkills: String = "",
    @ColumnInfo(name = "learn_skills")
    val learnSkills: String = "",
    @ColumnInfo(name = "blocked")
    val blocked: Boolean = false,
    @ColumnInfo(name = "lock_reason")
    val lockReason: String = "",
    @ColumnInfo(name = "avatar_path")
    val avatarPath: String = ""
)

@Entity(
    tableName = "skills",
    indices = [Index(value = ["name"], unique = true)]
)
data class Skill(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "name")
    val name: String
)

@Entity(
    tableName = "connections",
    foreignKeys = [
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["sender_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["recipient_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("sender_id"), Index("recipient_id"), Index(value = ["sender_id", "recipient_id"], unique = true)]
)
data class Connection(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "sender_id")
    val senderId: Long,
    @ColumnInfo(name = "recipient_id")
    val recipientId: Long,
    @ColumnInfo(name = "status")
    val status: String = ConnectionStatus.PENDING
)

@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["owner_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["partner_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("owner_id"), Index("partner_id")]
)
data class StudySession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "owner_id")
    val ownerId: Long,
    @ColumnInfo(name = "partner_id")
    val partnerId: Long,
    @ColumnInfo(name = "subject")
    val subject: String,
    @ColumnInfo(name = "start_at")
    val startAt: Long,
    @ColumnInfo(name = "minutes")
    val minutes: Int,
    @ColumnInfo(name = "place")
    val place: String,
    @ColumnInfo(name = "status")
    val status: String = SessionStatus.PENDING
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["sender_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["recipient_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("sender_id"), Index("recipient_id")]
)
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "sender_id")
    val senderId: Long,
    @ColumnInfo(name = "recipient_id")
    val recipientId: Long,
    @ColumnInfo(name = "content")
    val content: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reports",
    foreignKeys = [
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["author_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["target_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("author_id"), Index("target_id")]
)
data class Report(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "author_id")
    val authorId: Long,
    @ColumnInfo(name = "target_id")
    val targetId: Long,
    @ColumnInfo(name = "reason")
    val reason: String,
    @ColumnInfo(name = "status")
    val status: String = ReportStatus.NEW,
    @ColumnInfo(name = "decision")
    val decision: String = "",
    @ColumnInfo(name = "category")
    val category: String = "Khác",
    @ColumnInfo(name = "evidence")
    val evidence: String = "",
    @ColumnInfo(name = "action_taken")
    val actionTaken: String = ModerationAction.NONE,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "report_history",
    foreignKeys = [
        ForeignKey(entity = Report::class, parentColumns = ["id"], childColumns = ["report_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["actor_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("report_id"), Index("actor_id")]
)
data class ReportHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "report_id")
    val reportId: Long,
    @ColumnInfo(name = "actor_id")
    val actorId: Long,
    @ColumnInfo(name = "actor_name")
    val actorName: String,
    @ColumnInfo(name = "actor_role")
    val actorRole: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "action_taken")
    val actionTaken: String = ModerationAction.NONE,
    @ColumnInfo(name = "note")
    val note: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "skill_proofs",
    foreignKeys = [
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["learner_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("learner_id")]
)
data class SkillProof(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "learner_id")
    val learnerId: Long,
    @ColumnInfo(name = "skill_name")
    val skillName: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "evidence_detail")
    val evidenceDetail: String,
    @ColumnInfo(name = "attachment_path")
    val attachmentPath: String = "",
    @ColumnInfo(name = "status")
    val status: String = SkillProofStatus.PENDING,
    @ColumnInfo(name = "review_note")
    val reviewNote: String = "",
    @ColumnInfo(name = "reviewed_by")
    val reviewedBy: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "moderation_notifications")
data class ModerationNotification(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "message")
    val message: String,
    @ColumnInfo(name = "target_type")
    val targetType: String,
    @ColumnInfo(name = "target_id")
    val targetId: Long = 0L,
    @ColumnInfo(name = "is_read")
    val isRead: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reviews",
    foreignKeys = [
        ForeignKey(entity = StudySession::class, parentColumns = ["id"], childColumns = ["session_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["author_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("session_id"), Index("author_id"), Index(value = ["session_id", "author_id"], unique = true)]
)
data class Review(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "session_id")
    val sessionId: Long,
    @ColumnInfo(name = "author_id")
    val authorId: Long,
    @ColumnInfo(name = "stars")
    val stars: Int,
    @ColumnInfo(name = "comment")
    val comment: String
)

@Entity(tableName = "system_config")
data class SystemConfig(
    @PrimaryKey
    val id: Long = 1L,
    @ColumnInfo(name = "daily_invite_limit")
    val dailyInviteLimit: Int = 10,
    @ColumnInfo(name = "min_study_minutes")
    val minStudyMinutes: Int = 25,
    @ColumnInfo(name = "confirm_hours")
    val confirmHours: Int = 48,
    @ColumnInfo(name = "streak_milestone_1")
    val streakMilestone1: Int = 3,
    @ColumnInfo(name = "streak_milestone_2")
    val streakMilestone2: Int = 7,
    @ColumnInfo(name = "streak_milestone_3")
    val streakMilestone3: Int = 30,
    @ColumnInfo(name = "partner_session_badge_count")
    val partnerSessionBadgeCount: Int = 5,
    @ColumnInfo(name = "report_deadline_hours")
    val reportDeadlineHours: Int = 168
)

@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "actor_id")
    val actorId: Long,
    @ColumnInfo(name = "actor_name")
    val actorName: String,
    @ColumnInfo(name = "action")
    val action: String,
    @ColumnInfo(name = "target_label")
    val targetLabel: String,
    @ColumnInfo(name = "reason")
    val reason: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
