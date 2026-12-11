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
    const val ESCALATED = "ESCALATED"
    const val RESOLVED = "RESOLVED"
    const val DISMISSED = "DISMISSED"
}
