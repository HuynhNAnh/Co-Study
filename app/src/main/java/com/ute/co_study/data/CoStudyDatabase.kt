package com.ute.co_study.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ute.co_study.model.Account
import com.ute.co_study.model.ChatMessage
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ModerationNotification
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportHistory
import com.ute.co_study.model.Review
import com.ute.co_study.model.Skill
import com.ute.co_study.model.SkillProof
import com.ute.co_study.model.StudySession

@Database(
    entities = [
        Account::class,
        Skill::class,
        Connection::class,
        StudySession::class,
        ChatMessage::class,
        Report::class,
        ReportHistory::class,
        SkillProof::class,
        ModerationNotification::class,
        Review::class
    ],
    version = 2,
    exportSchema = false
)
abstract class CoStudyDatabase : RoomDatabase() {

    abstract fun coStudyDao(): CoStudyDao

    companion object {
        @Volatile
        private var INSTANCE: CoStudyDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reports ADD COLUMN category TEXT NOT NULL DEFAULT 'Khác'")
                db.execSQL("ALTER TABLE reports ADD COLUMN evidence TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE reports ADD COLUMN action_taken TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE reports ADD COLUMN created_at INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `report_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `report_id` INTEGER NOT NULL,
                        `actor_id` INTEGER NOT NULL,
                        `actor_name` TEXT NOT NULL,
                        `actor_role` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `action_taken` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        FOREIGN KEY(`report_id`) REFERENCES `reports`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`actor_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_report_history_report_id` ON `report_history` (`report_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_report_history_actor_id` ON `report_history` (`actor_id`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `skill_proofs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `learner_id` INTEGER NOT NULL,
                        `skill_name` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `evidence_detail` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `review_note` TEXT NOT NULL,
                        `reviewed_by` TEXT NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        FOREIGN KEY(`learner_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_skill_proofs_learner_id` ON `skill_proofs` (`learner_id`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `moderation_notifications` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `target_type` TEXT NOT NULL,
                        `target_id` INTEGER NOT NULL,
                        `is_read` INTEGER NOT NULL,
                        `created_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): CoStudyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CoStudyDatabase::class.java,
                    "costudy_database.db"
                ).addMigrations(MIGRATION_1_2).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
