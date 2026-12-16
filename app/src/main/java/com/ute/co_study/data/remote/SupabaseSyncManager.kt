package com.ute.co_study.data.remote

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.ute.co_study.data.CoStudyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient

enum class SyncStatus {
    OFFLINE_LOCAL,
    SYNCING,
    CONNECTED,
    ERROR
}

data class SyncState(
    val status: SyncStatus = SyncStatus.OFFLINE_LOCAL,
    val realtimeConnected: Boolean = false,
    val lastSyncedAt: Long = 0L,
    val errorMessage: String? = null
)

/**
 * Bộ điều phối đồng bộ Offline-First (Supabase PostgreSQL <-> Room Database v4):
 * - Kéo toàn bộ 12 bảng song song về Room trong 1 transaction nguyên tử (@Upsert + Prune không cascade).
 * - Lắng nghe Supabase Realtime WebSocket để tự đồng bộ < 1s giữa 3 máy.
 * - Kèm đồng bộ dự phòng mỗi 15 giây khi ứng dụng ở foreground phòng trường hợp mạng chặn WebSocket.
 */
class SupabaseSyncManager(
    context: Context,
    private val database: CoStudyDatabase,
    private val remote: SupabaseRemoteDataSource,
    okHttpClient: OkHttpClient
) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()

    private val _syncState = MutableStateFlow(SyncState(status = SyncStatus.SYNCING))
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private var debounceJob: Job? = null
    private var periodicJob: Job? = null
    private var isLiveSyncActive: Boolean = false

    private val realtimeClient = SupabaseRealtimeClient(
        config = remote.config,
        okHttpClient = okHttpClient,
        scope = scope,
        onDatabaseChanged = { scheduleDebouncedSync() },
        onConnectionChanged = { connected ->
            val current = _syncState.value
            val justConnected = connected && !current.realtimeConnected
            _syncState.value = current.copy(realtimeConnected = connected)
            if (justConnected) {
                scheduleDebouncedSync(delayMs = 100L)
            }
        }
    )

    fun startLiveSync() {
        if (isLiveSyncActive) return
        isLiveSyncActive = true
        realtimeClient.start()
        scope.launch {
            syncAllFromRemote()
        }
        startFallbackPolling()
    }

    fun stopLiveSync() {
        isLiveSyncActive = false
        debounceJob?.cancel()
        debounceJob = null
        periodicJob?.cancel()
        periodicJob = null
        realtimeClient.stop()
    }

    fun requestBackgroundSync() {
        scheduleDebouncedSync(delayMs = 150L)
    }

    private fun scheduleDebouncedSync(delayMs: Long = REALTIME_DEBOUNCE_MS) {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(delayMs)
            syncAllFromRemote()
        }
    }

    private fun startFallbackPolling() {
        periodicJob?.cancel()
        periodicJob = scope.launch {
            while (isActive && isLiveSyncActive) {
                delay(FALLBACK_POLL_INTERVAL_MS)
                syncAllFromRemote()
            }
        }
    }

    suspend fun syncAllFromRemote(forceReset: Boolean = false): Result<Unit> = syncMutex.withLock {
        val previous = _syncState.value
        _syncState.value = previous.copy(status = SyncStatus.SYNCING, errorMessage = null)
        return try {
            val snapshot = remote.fetchFullSnapshot()
            val initializedProject = prefs.getString(KEY_INITIALIZED_PROJECT_URL, "")
            val needsInitialReset = forceReset || initializedProject != remote.config.baseUrl

            applySnapshotToRoom(snapshot, fullReset = needsInitialReset)

            if (needsInitialReset) {
                prefs.edit().putString(KEY_INITIALIZED_PROJECT_URL, remote.config.baseUrl).apply()
            }

            _syncState.value = _syncState.value.copy(
                status = SyncStatus.CONNECTED,
                lastSyncedAt = System.currentTimeMillis(),
                errorMessage = null
            )
            Result.success(Unit)
        } catch (e: Exception) {
            _syncState.value = _syncState.value.copy(
                status = SyncStatus.ERROR,
                errorMessage = e.message ?: SupabaseRemoteDataSource.NETWORK_ERROR_MESSAGE
            )
            Result.failure(e)
        }
    }

    private suspend fun applySnapshotToRoom(snapshot: RemoteDatabaseSnapshot, fullReset: Boolean) {
        val dao = database.coStudyDao()
        database.withTransaction {
            if (fullReset) {
                replaceAllOrdered(snapshot)
                return@withTransaction
            }

            try {
                // 1. Dọn các bản ghi đã bị xóa trên Supabase (theo thứ tự con -> cha để không vi phạm khóa ngoại)
                pruneMissingIds(dao.getAllReviewIds(), snapshot.reviews.map { it.id }, dao::deleteReviewsByIds)
                pruneMissingIds(dao.getAllReportHistoryIds(), snapshot.reportHistories.map { it.id }, dao::deleteReportHistoriesByIds)
                pruneMissingIds(dao.getAllConnectionIds(), snapshot.connections.map { it.id }, dao::deleteConnectionsByIds)
                pruneMissingIds(dao.getAllSessionIds(), snapshot.sessions.map { it.id }, dao::deleteSessionsByIds)
                pruneMissingIds(dao.getAllMessageIds(), snapshot.messages.map { it.id }, dao::deleteMessagesByIds)
                pruneMissingIds(dao.getAllReportIds(), snapshot.reports.map { it.id }, dao::deleteReportsByIds)
                pruneMissingIds(dao.getAllSkillProofIds(), snapshot.skillProofs.map { it.id }, dao::deleteSkillProofsByIds)
                pruneMissingIds(
                    dao.getAllModerationNotificationIds(),
                    snapshot.moderationNotifications.map { it.id },
                    dao::deleteModerationNotificationsByIds
                )
                pruneMissingIds(dao.getAllAuditLogIds(), snapshot.auditLogs.map { it.id }, dao::deleteAuditLogsByIds)
                pruneMissingIds(dao.getAllSkillIds(), snapshot.skills.map { it.id }, dao::deleteSkillsByIds)
                pruneMissingIds(dao.getAllSystemConfigIds(), snapshot.systemConfigs.map { it.id }, dao::deleteSystemConfigsByIds)
                pruneMissingIds(dao.getAllAccountIds(), snapshot.accounts.map { it.id }, dao::deleteAccountsByIds)

                // 2. @Upsert toàn bộ bản ghi từ Supabase theo thứ tự cha -> con (KHÔNG kích hoạt ON DELETE CASCADE)
                upsertAllOrdered(snapshot)
            } catch (_: SQLiteConstraintException) {
                // Fallback an toàn nếu gặp đổi tên chéo khóa UNIQUE (ví dụ hoán đổi tên 2 kỹ năng)
                replaceAllOrdered(snapshot)
            }
        }
    }

    private suspend fun replaceAllOrdered(snapshot: RemoteDatabaseSnapshot) {
        val dao = database.coStudyDao()
        dao.clearReviews()
        dao.clearReportHistory()
        dao.clearConnections()
        dao.clearSessions()
        dao.clearMessages()
        dao.clearReports()
        dao.clearSkillProofs()
        dao.clearModerationNotifications()
        dao.clearAuditLogs()
        dao.clearSkills()
        dao.clearSystemConfig()
        dao.clearAccounts()
        upsertAllOrdered(snapshot)
    }

    private suspend fun upsertAllOrdered(snapshot: RemoteDatabaseSnapshot) {
        val dao = database.coStudyDao()
        // Level 0 (không phụ thuộc khóa ngoại)
        if (snapshot.accounts.isNotEmpty()) dao.upsertAccounts(snapshot.accounts)
        if (snapshot.skills.isNotEmpty()) dao.upsertSkills(snapshot.skills)
        if (snapshot.systemConfigs.isNotEmpty()) dao.upsertSystemConfigs(snapshot.systemConfigs)
        if (snapshot.moderationNotifications.isNotEmpty()) {
            dao.upsertModerationNotifications(snapshot.moderationNotifications)
        }
        if (snapshot.auditLogs.isNotEmpty()) dao.upsertAuditLogs(snapshot.auditLogs)

        // Level 1 (phụ thuộc accounts)
        if (snapshot.connections.isNotEmpty()) dao.upsertConnections(snapshot.connections)
        if (snapshot.sessions.isNotEmpty()) dao.upsertSessions(snapshot.sessions)
        if (snapshot.messages.isNotEmpty()) dao.upsertMessages(snapshot.messages)
        if (snapshot.reports.isNotEmpty()) dao.upsertReports(snapshot.reports)
        if (snapshot.skillProofs.isNotEmpty()) dao.upsertSkillProofs(snapshot.skillProofs)

        // Level 2 (phụ thuộc sessions / reports / accounts)
        if (snapshot.reviews.isNotEmpty()) dao.upsertReviews(snapshot.reviews)
        if (snapshot.reportHistories.isNotEmpty()) dao.upsertReportHistories(snapshot.reportHistories)
    }

    private suspend fun pruneMissingIds(
        localIds: List<Long>,
        remoteIds: List<Long>,
        deleteBatch: suspend (List<Long>) -> Unit
    ) {
        if (localIds.isEmpty()) return
        val remoteSet = remoteIds.toHashSet()
        val toDelete = localIds.filterNot { it in remoteSet }
        if (toDelete.isEmpty()) return
        toDelete.chunked(SQLITE_BIND_CHUNK_SIZE).forEach { chunk ->
            deleteBatch(chunk)
        }
    }

    companion object {
        private const val PREFS_NAME = "costudy_supabase_sync"
        private const val KEY_INITIALIZED_PROJECT_URL = "initialized_project_url"
        private const val REALTIME_DEBOUNCE_MS = 300L
        private const val FALLBACK_POLL_INTERVAL_MS = 15_000L
        private const val SQLITE_BIND_CHUNK_SIZE = 500
    }
}
