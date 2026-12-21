package com.ute.co_study.model

object Role {
    const val LEARNER = "LEARNER"
    const val MODERATOR = "MODERATOR"
    const val ADMIN = "ADMIN"
}

object ConnectionStatus {
    const val PENDING = "PENDING"
    const val ACCEPTED = "ACCEPTED"
    const val DECLINED = "DECLINED"
}

object SessionStatus {
    const val PENDING = "PENDING"
    const val CONFIRMED = "CONFIRMED"
    const val COMPLETED = "COMPLETED"
    const val CANCELED = "CANCELED"
}

object ReportStatus {
    const val NEW = "NEW"
    const val IN_REVIEW = "IN_REVIEW"
    const val NEED_INFO = "NEED_INFO"
    const val ESCALATED = "ESCALATED"
    const val ADMIN_NEED_INFO = "ADMIN_NEED_INFO"
    const val RESOLVED = "RESOLVED"
    const val DISMISSED = "DISMISSED"
}

object ReportCategory {
    const val LOCK_APPEAL = "Giải trình mở khóa"
}

object ModerationAction {
    const val NONE = "NONE"
    const val WARNING = "WARNING"
    const val HIDE_CONTENT = "HIDE_CONTENT"
    const val WARNING_AND_HIDE = "WARNING_AND_HIDE"
}

object SkillProofStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

object NotificationTargetType {
    const val REPORT = "REPORT"
    const val SKILL_PROOF = "SKILL_PROOF"
    const val PROGRESS = "PROGRESS"
}
