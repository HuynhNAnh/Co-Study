package com.ute.co_study.feature.learner.online.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.ute.co_study.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class ApiFailure(val status: Int, message: String) : Exception(message)

/** Only the transport configuration is local; all learning data belongs to the server. */
class UserApi(context: Context) {
    private val app = context.applicationContext
    private val preferences = app.getSharedPreferences("costudy_online", Context.MODE_PRIVATE)
    var baseUrl: String
        get() = preferences.getString("url", if (BuildConfig.DEBUG) "http://10.0.2.2:8080" else "").orEmpty()
        private set(value) { preferences.edit().putString("url", value).apply() }
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("costudy_session", null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder("costudy_session", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    var token: String
        get() = try {
            val parts = preferences.getString("session", null)?.split(":")
            if (parts == null || parts.size != 2) "" else Cipher.getInstance("AES/GCM/NoPadding").run {
                init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
                String(doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
            }
        } catch (_: Exception) { "" }
        private set(value) {
            if (value.isEmpty()) { preferences.edit().remove("session").apply(); return }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
            val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            preferences.edit().putString("session", Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
        }
    fun configure(value: String) {
        val uri = Uri.parse(value.trim().trimEnd('/'))
        require(uri.host != null && uri.userInfo == null && uri.query == null && uri.fragment == null && (uri.path.isNullOrBlank() || uri.path == "/")) { "Nhập địa chỉ gốc, ví dụ https://api.example.com" }
        require(uri.scheme == "https" || BuildConfig.DEBUG && uri.scheme == "http") { "Bản phát hành yêu cầu HTTPS." }
        val normalized = value.trim().trimEnd('/')
        if (normalized != baseUrl) { token = ""; baseUrl = normalized }
    }
    fun clear() { token = "" }
    fun authenticate(path: String, body: JSONObject): JSONObject = request("POST", path, body).also { token = it.getString("token") }
    private fun connection(path: String, method: String, credential: String = token): HttpURLConnection {
        if (baseUrl.isBlank()) throw ApiFailure(0, "Hãy cấu hình địa chỉ máy chủ trong Kết nối.")
        require(path.startsWith("/api/") || path == "/health")
        return (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method; connectTimeout = 10000; readTimeout = 15000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            if (credential.isNotEmpty()) setRequestProperty("Authorization", "Bearer $credential")
        }
    }
    fun request(method: String, path: String, body: JSONObject? = null): JSONObject {
        val credential = token
        val connection = connection(path, method, credential)
        try {
            if (body != null) {
                connection.doOutput = true; connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val text = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val data = try { JSONObject(text) } catch (_: Exception) { JSONObject() }
            if (code !in 200..299) {
                if ((code == 401 && !path.startsWith("/api/auth/") || code == 403 && path == "/api/me") && token == credential) clear()
                throw ApiFailure(code, data.optString("error", "Máy chủ trả lỗi $code."))
            }
            return data
        } finally { connection.disconnect() }
    }
    fun upload(uri: Uri): JSONObject {
        var name = "attachment"
        app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst()) {
                name = it.getString(0) ?: name
                if (!it.isNull(1) && it.getLong(1) > 8 * 1024 * 1024) throw ApiFailure(413, "Tệp tối đa 8 MB.")
            }
        }
        val bytes = app.contentResolver.openInputStream(uri)?.use { stream ->
            val out = java.io.ByteArrayOutputStream(); val buffer = ByteArray(8192); var count: Int
            while (stream.read(buffer).also { count = it } != -1) {
                if (out.size() + count > 8 * 1024 * 1024) throw ApiFailure(413, "Tệp tối đa 8 MB.")
                out.write(buffer, 0, count)
            }
            out.toByteArray()
        } ?: throw ApiFailure(400, "Không đọc được tệp.")
        val connection = connection("/api/uploads?name=" + Uri.encode(name), "POST")
        try {
            connection.doOutput = true; connection.setRequestProperty("Content-Type", app.contentResolver.getType(uri) ?: "application/octet-stream")
            connection.setFixedLengthStreamingMode(bytes.size); connection.outputStream.use { it.write(bytes) }
            val code = connection.responseCode
            val data = JSONObject((if (code in 200..299) connection.inputStream else connection.errorStream).bufferedReader(Charsets.UTF_8).use { it.readText() })
            if (code !in 200..299) throw ApiFailure(code, data.optString("error", "Không tải tệp lên được."))
            return data
        } finally { connection.disconnect() }
    }
    fun download(id: String): Pair<ByteArray, String> {
        val connection = connection("/api/uploads/" + Uri.encode(id), "GET")
        try {
            if (connection.responseCode != 200) throw ApiFailure(connection.responseCode, "Không tải được tệp hoặc bạn không có quyền truy cập.")
            return connection.inputStream.use { it.readBytes() } to connection.contentType.orEmpty()
        } finally { connection.disconnect() }
    }
}
