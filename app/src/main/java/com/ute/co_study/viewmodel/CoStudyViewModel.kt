package com.ute.co_study.viewmodel

import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.ute.co_study.data.remote.SyncState
import com.ute.co_study.model.Account
import com.ute.co_study.model.AuditLog
import com.ute.co_study.model.ChatMessage
import com.ute.co_study.model.Connection
import com.ute.co_study.model.ModerationAction
import com.ute.co_study.model.ModerationNotification
import com.ute.co_study.model.Report
import com.ute.co_study.model.ReportHistory
import com.ute.co_study.model.Review
import com.ute.co_study.model.Skill
import com.ute.co_study.model.SkillProof
import com.ute.co_study.model.StudySession
import com.ute.co_study.model.SystemConfig
import com.ute.co_study.repository.CoStudyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CoStudyViewModel(private val repository: CoStudyRepository) : ViewModel() {

    // Dữ liệu quan sát LiveData chuyển đổi từ Flow của Room (Single Source of Truth)
    val allAccounts: LiveData<List<Account>> = repository.allAccounts.asLiveData(Dispatchers.IO)
    val allSkills: LiveData<List<Skill>> = repository.allSkills.asLiveData(Dispatchers.IO)
    val allConnections: LiveData<List<Connection>> = repository.allConnections.asLiveData(Dispatchers.IO)
    val allSessions: LiveData<List<StudySession>> = repository.allSessions.asLiveData(Dispatchers.IO)
    val allMessages: LiveData<List<ChatMessage>> = repository.allMessages.asLiveData(Dispatchers.IO)
    val allReports: LiveData<List<Report>> = repository.allReports.asLiveData(Dispatchers.IO)
    val allSkillProofs: LiveData<List<SkillProof>> = repository.allSkillProofs.asLiveData(Dispatchers.IO)
    val allModerationNotifications: LiveData<List<ModerationNotification>> =
        repository.allModerationNotifications.asLiveData(Dispatchers.IO)
    val allReviews: LiveData<List<Review>> = repository.allReviews.asLiveData(Dispatchers.IO)
    val systemConfig: LiveData<SystemConfig?> = repository.systemConfig.asLiveData(Dispatchers.IO)
    val allAuditLogs: LiveData<List<AuditLog>> = repository.allAuditLogs.asLiveData(Dispatchers.IO)
    val syncState: LiveData<SyncState> = repository.syncState.asLiveData(Dispatchers.IO)
    val isRemoteEnabled: Boolean get() = repository.isRemoteEnabled

    fun syncNow(forceReset: Boolean = false) = viewModelScope.launch(Dispatchers.IO) {
        val result = repository.syncFromRemote(forceReset)
        if (result.isFailure) {
            _notice.postValue(result.exceptionOrNull()?.message ?: "Không thể đồng bộ dữ liệu")
        }
    }

    // Trạng thái tài khoản đang đăng nhập trong Host Activity
    private val _currentUserId = MutableLiveData<Long>(0L)
    val currentUserId: LiveData<Long> get() = _currentUserId

    // Sự kiện đăng nhập & đăng ký thành công
    private val _loggedInAccount = MutableLiveData<Account?>()
    val loggedInAccount: LiveData<Account?> get() = _loggedInAccount

    private val _registeredEmail = MutableLiveData<String?>()
    val registeredEmail: LiveData<String?> get() = _registeredEmail

    // Thông báo phản hồi cho UI
    private val _notice = MutableLiveData<String?>()
    val notice: LiveData<String?> get() = _notice

    private val _moderatorLoadError = MutableLiveData<String?>()
    val moderatorLoadError: LiveData<String?> get() = _moderatorLoadError

    fun setCurrentUserId(userId: Long) {
        _currentUserId.value = userId
    }

    fun clearNotice() {
        _notice.value = null
    }

    fun clearModeratorLoadError() {
        _moderatorLoadError.value = null
    }

    fun clearLoginResult() {
        _loggedInAccount.value = null
    }

    fun seedDefaultData() = viewModelScope.launch(Dispatchers.IO) {
        try {
            repository.seedDefaultDataIfEmpty()
        } catch (e: Exception) {
            _notice.postValue("Không khởi tạo được dữ liệu: ${e.message}")
        }
    }

    fun ensureSampleCatalogData() = viewModelScope.launch(Dispatchers.IO) {
        try {
            repository.ensureSampleCatalogData()
        } catch (e: Exception) {
            _notice.postValue("Không khởi tạo được kho dữ liệu mẫu: ${e.message}")
        }
    }

    fun ensureModeratorDemoData() = viewModelScope.launch(Dispatchers.IO) {
        try {
            repository.ensureModeratorDemoData()
            _moderatorLoadError.postValue(null)
        } catch (e: Exception) {
            val msg = "Không tải được dữ liệu kiểm duyệt: ${e.message}"
            _moderatorLoadError.postValue(msg)
            _notice.postValue(msg)
        }
    }

    fun login(email: String, password: String) = viewModelScope.launch(Dispatchers.IO) {
        try {
            val account = repository.login(email, password)
            _loggedInAccount.postValue(account)
        } catch (e: Exception) {
            _notice.postValue(e.message ?: "Đăng nhập thất bại")
        }
    }

    fun registerLearner(fullName: String, email: String, password: String) =
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val created = repository.registerLearner(fullName, email, password)
                _registeredEmail.postValue(created.email)
            } catch (e: Exception) {
                _notice.postValue(formatError(e))
            }
        }

    fun getMessagesBetween(partnerId: Long): LiveData<List<ChatMessage>> {
        val meId = _currentUserId.value ?: 0L
        return repository.getMessagesBetween(meId, partnerId).asLiveData(Dispatchers.IO)
    }

    fun getReportHistory(reportId: Long): LiveData<List<ReportHistory>> {
        return repository.getReportHistory(reportId).asLiveData(Dispatchers.IO)
    }

    fun updateProfile(
        fullName: String,
        bio: String,
        shareSkills: String,
        learnSkills: String,
        avatarPath: String
    ) = runAction("Đã cập nhật hồ sơ") {
        repository.updateProfile(requireUserId(), fullName, bio, shareSkills, learnSkills, avatarPath)
    }

    fun sendConnectionRequest(partnerId: Long) = runAction("Đã gửi lời mời kết nối") {
        repository.sendConnectionRequest(requireUserId(), partnerId)
    }

    fun respondConnection(partnerId: Long, accept: Boolean) =
        runAction(if (accept) "Đã chấp nhận kết nối" else "Đã từ chối lời mời") {
            repository.respondConnection(requireUserId(), partnerId, accept)
        }

    fun sendMessage(partnerId: Long, content: String) = runAction("") {
        repository.sendMessage(requireUserId(), partnerId, content)
    }

    fun proposeSession(partnerId: Long, subject: String, startAt: Long, minutes: Int, place: String) =
        runAction("Đã gửi đề xuất lịch học") {
            repository.proposeSession(requireUserId(), partnerId, subject, startAt, minutes, place)
        }

    fun updateSessionStatus(sessionId: Long, action: String) = runAction("Đã cập nhật buổi học") {
        repository.updateSessionStatus(requireUserId(), sessionId, action)
    }

    fun submitReview(sessionId: Long, stars: Int, comment: String) = runAction("Đã gửi đánh giá") {
        repository.submitReview(requireUserId(), sessionId, stars, comment)
    }

    fun createReport(targetId: Long, reason: String) = runAction("Đã gửi báo cáo vi phạm") {
        repository.createReport(requireUserId(), targetId, reason)
    }

    fun submitLockAppeal(appealContent: String) =
        runAction("Đã gửi giải trình mở khóa — vui lòng chờ Quản trị viên xem xét") {
            repository.submitLockAppeal(requireUserId(), appealContent)
        }

    fun resolveAppealAndUnlock(reportId: Long, decision: String) =
        runAction("Đã chấp nhận giải trình và mở khóa tài khoản") {
            repository.resolveAppealAndUnlock(requireUserId(), reportId, decision)
        }

    fun handleReport(
        reportId: Long,
        nextStatus: String,
        decision: String,
        actionTaken: String = ModerationAction.NONE
    ) = runAction("Đã cập nhật báo cáo") {
        repository.handleReport(requireUserId(), reportId, nextStatus, decision, actionTaken)
    }

    fun submitSkillProof(
        skillName: String,
        title: String,
        evidenceDetail: String,
        attachmentPath: String = ""
    ) = runAction("Đã gửi minh chứng kỹ năng — đang chờ Kiểm duyệt viên xác nhận") {
        repository.submitSkillProof(requireUserId(), skillName, title, evidenceDetail, attachmentPath)
    }

    fun reviewSkillProof(proofId: Long, approve: Boolean, note: String) =
        runAction(if (approve) "Đã duyệt minh chứng kỹ năng" else "Đã từ chối minh chứng kỹ năng") {
            repository.reviewSkillProof(requireUserId(), proofId, approve, note)
        }

    fun markNotificationRead(notificationId: Long) = runAction("") {
        repository.markNotificationRead(notificationId)
    }

    fun markAllNotificationsRead() = runAction("Đã đánh dấu tất cả thông báo là đã đọc") {
        repository.markAllNotificationsRead()
    }

    fun returnReportToModerator(reportId: Long, reason: String) =
        runAction("Đã trả báo cáo để Kiểm duyệt bổ sung") {
            repository.returnReportToModerator(requireUserId(), reportId, reason)
        }

    fun resolveReportAndLock(reportId: Long, decision: String, lockReason: String) =
        runAction("Đã xử lý báo cáo và khóa tài khoản vi phạm") {
            repository.resolveReportAndLock(requireUserId(), reportId, decision, lockReason)
        }

    fun toggleBlockAccount(targetId: Long, reason: String = "") = runAction("Đã cập nhật trạng thái tài khoản") {
        repository.toggleBlockAccount(requireUserId(), targetId, reason)
    }

    fun updateSystemConfig(config: SystemConfig, reason: String) = runAction("Đã lưu cấu hình hệ thống") {
        repository.updateSystemConfig(requireUserId(), config, reason)
    }

    fun changeAccountRole(targetId: Long, newRole: String) = runAction("Đã cập nhật vai trò tài khoản") {
        repository.changeAccountRole(requireUserId(), targetId, newRole)
    }

    fun addSkill(skillName: String) = runAction("Đã thêm kỹ năng") {
        repository.addSkill(requireUserId(), skillName)
    }

    fun updateSkill(skill: Skill, newName: String) = runAction("Đã cập nhật kỹ năng") {
        repository.updateSkill(requireUserId(), skill, newName)
    }

    fun deleteSkill(skill: Skill) = runAction("Đã xóa kỹ năng") {
        repository.deleteSkill(requireUserId(), skill)
    }

    private fun requireUserId(): Long = _currentUserId.value ?: 0L

    private fun runAction(successMessage: String, block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                block()
                if (successMessage.isNotEmpty()) {
                    _notice.postValue(successMessage)
                }
            } catch (e: Exception) {
                _notice.postValue(formatError(e))
            }
        }
    }

    private fun formatError(e: Exception): String {
        return if (e is SQLiteConstraintException) {
            "Dữ liệu đã tồn tại hoặc đang được sử dụng"
        } else {
            e.message ?: "Không thể thực hiện thao tác"
        }
    }
}
