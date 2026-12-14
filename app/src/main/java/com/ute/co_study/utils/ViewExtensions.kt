package com.ute.co_study.utils

import android.content.Context
import android.net.Uri
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.ute.co_study.R
import com.ute.co_study.model.Account
import com.ute.co_study.model.ConnectionStatus
import com.ute.co_study.model.ModerationAction
import com.ute.co_study.model.ReportStatus
import com.ute.co_study.model.Role
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.SkillProofStatus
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

fun formatTimeOnly(timestamp: Long): String {
    val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    return formatter.format(Date(timestamp))
}

fun formatShortDate(timestamp: Long): String {
    val formatter = SimpleDateFormat("dd/MM", Locale.getDefault())
    return formatter.format(Date(timestamp))
}

fun parseSkillTokens(raw: String): List<String> {
    return raw.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase(Locale.getDefault()) }
}

/** Tính % phù hợp dựa trên giao thoa kỹ năng chia sẻ & muốn học giữa 2 học viên (chỉ phục vụ hiển thị UI). */
fun computeSkillMatchPercent(me: Account?, partner: Account): Int? {
    if (me == null) return null
    val myShare = parseSkillTokens(me.shareSkills).map { it.lowercase(Locale.getDefault()) }.toSet()
    val myLearn = parseSkillTokens(me.learnSkills).map { it.lowercase(Locale.getDefault()) }.toSet()
    val peerShare = parseSkillTokens(partner.shareSkills).map { it.lowercase(Locale.getDefault()) }.toSet()
    val peerLearn = parseSkillTokens(partner.learnSkills).map { it.lowercase(Locale.getDefault()) }.toSet()

    val totalWanted = myLearn.size + peerLearn.size
    if (totalWanted == 0) return null

    val matchedLearn = myLearn.count { want -> peerShare.any { it.contains(want) || want.contains(it) } }
    val matchedTeach = peerLearn.count { want -> myShare.any { it.contains(want) || want.contains(it) } }
    val matched = matchedLearn + matchedTeach
    if (matched == 0) return null

    return ((matched * 100) / totalWanted).coerceIn(50, 99)
}

/** Hiển thị ảnh đại diện thật từ Internal Storage nếu có, ngược lại hiển thị chữ cái đầu trên nền tròn. */
fun bindAvatar(
    imageView: ImageView,
    initialView: TextView,
    fullName: String,
    avatarPath: String,
    bgColorRes: Int = R.color.primary_green
) {
    val file = avatarPath.takeIf { it.isNotBlank() }?.let(::File)
    if (file != null && file.exists()) {
        imageView.setImageURI(null)
        imageView.setImageURI(Uri.fromFile(file))
        imageView.show()
        initialView.gone()
    } else {
        imageView.gone()
        initialView.show()
        initialView.text = fullName.trim().take(1).uppercase(Locale.getDefault()).ifEmpty { "?" }
        initialView.background?.mutate()?.setTint(
            ContextCompat.getColor(initialView.context, bgColorRes)
        )
    }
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
    ReportStatus.NEED_INFO -> "Chờ User bổ sung"
    ReportStatus.ESCALATED -> "Chuyển Quản trị"
    ReportStatus.ADMIN_NEED_INFO -> "Admin yêu cầu bổ sung"
    ReportStatus.RESOLVED -> "Đã xử lý"
    ReportStatus.DISMISSED -> "Đã bác bỏ"
    else -> this
}

fun String.toModerationActionLabel(): String = when (this) {
    ModerationAction.WARNING -> "Cảnh báo tài khoản"
    ModerationAction.HIDE_CONTENT -> "Ẩn nội dung vi phạm"
    ModerationAction.WARNING_AND_HIDE -> "Cảnh báo & Ẩn nội dung"
    else -> "Không áp dụng"
}

fun String.toProofStatusLabel(): String = when (this) {
    SkillProofStatus.APPROVED -> "Đã duyệt"
    SkillProofStatus.REJECTED -> "Đã từ chối"
    else -> "Chờ duyệt"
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

/**
 * Lưu bản sao ảnh minh chứng kỹ năng vào Bộ nhớ trong (Internal Storage - filesDir)
 * để cả Học viên và Kiểm duyệt viên xem được bền vững sau khi khởi động lại app.
 */
fun Context.saveSkillProofImageToInternalStorage(userId: Long, sourceUri: Uri): String? {
    return try {
        val outputFile = File(filesDir, "skill_proof_${userId}_${System.currentTimeMillis()}.jpg")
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

/** Hiển thị ảnh minh chứng từ Internal Storage nếu tệp tồn tại, trả về true nếu hiển thị thành công. */
fun bindProofImage(imageView: ImageView, imagePath: String): Boolean {
    val file = imagePath.takeIf { it.isNotBlank() }?.let(::File)
    return if (file != null && file.exists()) {
        imageView.setImageURI(null)
        imageView.setImageURI(Uri.fromFile(file))
        imageView.show()
        true
    } else {
        imageView.setImageDrawable(null)
        imageView.gone()
        false
    }
}

/** Mở hộp thoại phóng to xem ảnh minh chứng lưu trong Internal Storage. */
fun Context.showFullImageDialog(title: String, imagePath: String) {
    val file = imagePath.takeIf { it.isNotBlank() }?.let(::File) ?: return
    if (!file.exists()) return
    val pad = (16 * resources.displayMetrics.density).toInt()
    val preview = ImageView(this).apply {
        setPadding(pad, pad, pad, pad)
        adjustViewBounds = true
        scaleType = ImageView.ScaleType.FIT_CENTER
        setImageURI(Uri.fromFile(file))
    }
    AlertDialog.Builder(this)
        .setTitle(title)
        .setView(preview)
        .setPositiveButton(R.string.action_close, null)
        .show()
}
