package com.ute.co_study.utils

import android.content.Context
import android.net.Uri
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.Role
import com.ute.co_study.model.SessionStatus
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Extension Functions chuẩn Bài 2: Toast, ẩn/hiện View, lấy text EditText, Confirm Dialog
fun Context.toast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

fun View.show() {
    visibility = View.VISIBLE
}

fun View.gone() {
    visibility = View.GONE
}

fun View.visibleIf(condition: Boolean) {
    visibility = if (condition) View.VISIBLE else View.GONE
}

fun EditText.trimmedText(): String = text?.toString()?.trim().orEmpty()

fun Context.showConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit
) {
    AlertDialog.Builder(this).apply {
        setTitle(title)
        setMessage(message)
        setPositiveButton("Xác nhận") { _, _ -> onConfirm() }
        setNegativeButton("Hủy", null)
    }.show()
}

fun formatDateTime(timestamp: Long): String {
    val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return formatter.format(Date(timestamp))
}

fun String.toRoleLabel(): String = when (this) {
    Role.ADMIN -> "Quản trị viên"
    Role.MODERATOR -> "Kiểm duyệt viên"
    else -> "Học viên"
}

fun String.toStatusLabel(): String = when (this) {
    ConnectionStatus.PENDING -> "Đang chờ xác nhận"
    ConnectionStatus.ACCEPTED -> "Đã kết nối"
    ConnectionStatus.DECLINED -> "Đã từ chối"
    SessionStatus.CONFIRMED -> "Đã xác nhận"
    SessionStatus.COMPLETED -> "Đã hoàn thành"
    SessionStatus.CANCELED -> "Đã hủy"
    ReportStatus.NEW -> "Mới tiếp nhận"
    ReportStatus.IN_REVIEW -> "Đang xử lý"
    ReportStatus.ESCALATED -> "Chuyển Quản trị"
    ReportStatus.RESOLVED -> "Đã xử lý"
    ReportStatus.DISMISSED -> "Đã bác bỏ"
    else -> this
}

/**
 * Lưu bản sao ảnh đại diện vào Bộ nhớ trong (Internal Storage - filesDir)
 * để ảnh vẫn hiển thị bền vững sau khi tắt/mở lại ứng dụng.
 */
fun Context.saveAvatarToInternalStorage(userId: Long, sourceUri: Uri): String? {
    return try {
        val outputFile = File(filesDir, "avatar_user_$userId.jpg")
        contentResolver.openInputStream(sourceUri)?.use { input ->
            outputFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        outputFile.absolutePath
    } catch (_: Exception) {
        null
    }
}
