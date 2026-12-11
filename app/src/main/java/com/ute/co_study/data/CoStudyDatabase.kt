package com.ute.co_study.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.ute.co_study.model.Account
import com.ute.co_study.model.ChatMessage
import com.ute.co_study.model.Connection
import com.ute.co_study.model.Report
import com.ute.co_study.model.Review
import com.ute.co_study.model.Skill
import com.ute.co_study.model.StudySession

@Database(
    entities = [
        Account::class,
        Skill::class,
        Connection::class,
        StudySession::class,
        ChatMessage::class,
        Report::class,
        Review::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CoStudyDatabase : RoomDatabase() {

    abstract fun coStudyDao(): CoStudyDao

    companion object {
        @Volatile
        private var INSTANCE: CoStudyDatabase? = null

        fun getDatabase(context: Context): CoStudyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CoStudyDatabase::class.java,
                    "costudy_database.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
