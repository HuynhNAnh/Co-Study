package com.ute.co_study.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import coil.load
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

/** Hiển thị ảnh đại diện từ Supabase Storage URL hoặc Internal Storage; fallback chữ cái đầu nếu không có. */
fun bindAvatar(
    imageView: ImageView,
    initialView: TextView,
    fullName: String,
    avatarPath: String,
    bgColorRes: Int = R.color.primary_green
) {
    val trimmed = avatarPath.trim()
    val isRemoteUrl = trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    val localFile = if (!isRemoteUrl && trimmed.isNotEmpty()) File(trimmed) else null

    fun showInitialFallback() {
        imageView.gone()
        initialView.show()
        initialView.text = fullName.trim().take(1).uppercase(Locale.getDefault()).ifEmpty { "?" }
        initialView.background?.mutate()?.setTint(
            ContextCompat.getColor(initialView.context, bgColorRes)
        )
    }

    when {
        isRemoteUrl -> {
            imageView.show()
            initialView.gone()
            imageView.load(trimmed) {
                crossfade(true)
                listener(
                    onError = { _, _ -> showInitialFallback() }
                )
            }
        }
        localFile != null && localFile.exists() -> {
            imageView.show()
            initialView.gone()
            imageView.load(localFile) {
                crossfade(false)
                listener(
                    onError = { _, _ -> showInitialFallback() }
                )
            }
        }
        else -> showInitialFallback()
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

private fun Context.saveCompressedImageToFile(
    sourceUri: Uri,
    outputFile: File,
    maxDimension: Int = 1080,
    jpegQuality: Int = 82
): String? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimension * 2 ||
                bounds.outHeight / sampleSize > maxDimension * 2
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            }
            if (decoded != null) {
                val maxSide = maxOf(decoded.width, decoded.height)
                val finalBitmap = if (maxSide > maxDimension) {
                    val ratio = maxDimension.toFloat() / maxSide.toFloat()
                    val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }
                outputFile.outputStream().use { out ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
                }
                finalBitmap.recycle()
                return outputFile.absolutePath
            }
        }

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
 * Lưu bản sao ảnh đại diện đã nén vào Bộ nhớ trong (filesDir) trước khi tải lên Supabase Storage.
 */
fun Context.saveAvatarToInternalStorage(userId: Long, sourceUri: Uri): String? {
    val outputFile = File(filesDir, "avatar_user_${userId}_${System.currentTimeMillis()}.jpg")
    return saveCompressedImageToFile(sourceUri, outputFile, maxDimension = 720, jpegQuality = 82)
}

/**
 * Lưu bản sao ảnh minh chứng kỹ năng đã nén vào Bộ nhớ trong (filesDir) trước khi tải lên Supabase Storage.
 */
fun Context.saveSkillProofImageToInternalStorage(userId: Long, sourceUri: Uri): String? {
    val outputFile = File(filesDir, "skill_proof_${userId}_${System.currentTimeMillis()}.jpg")
    return saveCompressedImageToFile(sourceUri, outputFile, maxDimension = 1280, jpegQuality = 82)
}

/** Hiển thị ảnh minh chứng từ Supabase Storage URL hoặc Internal Storage. */
fun bindProofImage(imageView: ImageView, imagePath: String): Boolean {
    val trimmed = imagePath.trim()
    val isRemoteUrl = trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    val localFile = if (!isRemoteUrl && trimmed.isNotEmpty()) File(trimmed) else null

    return when {
        isRemoteUrl -> {
            imageView.show()
            imageView.load(trimmed) {
                crossfade(true)
            }
            true
        }
        localFile != null && localFile.exists() -> {
            imageView.show()
            imageView.load(localFile)
            true
        }
        else -> {
            imageView.setImageDrawable(null)
            imageView.gone()
            false
        }
    }
}

/** Mở hộp thoại phóng to xem ảnh minh chứng (hỗ trợ cả Supabase Storage URL lẫn tệp cục bộ). */
fun Context.showFullImageDialog(title: String, imagePath: String) {
    val trimmed = imagePath.trim()
    val isRemoteUrl = trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    val model: Any = if (isRemoteUrl) {
        trimmed
    } else {
        val file = trimmed.takeIf { it.isNotEmpty() }?.let(::File) ?: return
        if (!file.exists()) return
        file
    }
    val pad = (16 * resources.displayMetrics.density).toInt()
    val preview = ImageView(this).apply {
        setPadding(pad, pad, pad, pad)
        adjustViewBounds = true
        scaleType = ImageView.ScaleType.FIT_CENTER
        load(model) {
            crossfade(true)
        }
    }
    AlertDialog.Builder(this)
        .setTitle(title)
        .setView(preview)
        .setPositiveButton(R.string.action_close, null)
        .show()
}
