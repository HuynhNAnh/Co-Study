package com.ute.co_study.feature.learner.online.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.ute.co_study.feature.learner.online.data.ApiFailure
import com.ute.co_study.feature.learner.online.data.UserApi
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

data class UserScreen(val route: String, val data: JSONObject? = null, val loading: Boolean = false, val error: String? = null, val notice: String? = null)

class UserViewModel(app: Application) : AndroidViewModel(app) {
    val api = UserApi(app)
    private val worker = Executors.newSingleThreadExecutor()
    val mediaWorker = Executors.newFixedThreadPool(2)
    private val revision = AtomicInteger()
    private val loads = AtomicInteger()
    private val mutable = MutableLiveData<UserScreen>()
    val state: LiveData<UserScreen> = mutable
    var me = JSONObject()
    var skills = JSONArray()
    var route = if (api.token.isEmpty()) "login" else "home"
        private set
    val drafts = java.util.concurrent.ConcurrentHashMap<String, String>()
    @Volatile private var busy = false
    private val history = mutableMapOf<String, LinkedHashMap<Int, JSONObject>>()
    private val hasOlder = mutableMapOf<String, Boolean>()
    fun load(target: String = route, silent: Boolean = false, older: Boolean = false) {
        if (silent && (busy || loads.get() > 0)) return
        route = target
        val request = revision.incrementAndGet()
        loads.incrementAndGet()
        if (!silent) mutable.value = UserScreen(target, loading = true)
        worker.execute {
            try {
                val data = when {
                    target in listOf("login", "register", "forgot", "settings") -> JSONObject()
                    else -> {
                        if (skills.length() == 0) skills = api.request("GET", "/api/skills").getJSONArray("items")
                        val fresh = api.request("GET", "/api/me"); me = fresh.getJSONObject("user")
                        when {
                            target == "home" -> fresh.put("partners", api.request("GET", "/api/partners?size=3").getJSONArray("items"))
                                .put("sessions", api.request("GET", "/api/sessions").getJSONArray("items"))
                            target.startsWith("discover") -> api.request("GET", "/api/partners" + target.removePrefix("discover"))
                            target.startsWith("partner:") -> api.request("GET", "/api/partners/" + target.substringAfter(':'))
                            target == "invitations" -> api.request("GET", "/api/invitations")
                            target == "messages" -> api.request("GET", "/api/threads")
                            target.startsWith("chat:") -> {
                                val thread = target.substringAfter(':')
                                val cached = history.getOrPut(thread) { linkedMapOf() }
                                val before = if (older) cached.keys.minOrNull()?.let { "?before=$it" }.orEmpty() else ""
                                val response = api.request("GET", "/api/threads/$thread/messages$before")
                                val rows = response.getJSONArray("items")
                                for (i in 0 until rows.length()) {
                                    val message = rows.getJSONObject(i)
                                    cached[message.getInt("id")] = message
                                }
                                if (older || !hasOlder.containsKey(thread)) hasOlder[thread] = rows.length() == 50
                                response.put("items", JSONArray(cached.toSortedMap().values.toList()))
                                    .put("hasOlder", hasOlder[thread] == true)
                            }
                            target == "schedule" -> api.request("GET", "/api/sessions")
                            target.startsWith("session:") -> {
                                val all = api.request("GET", "/api/sessions").getJSONArray("items")
                                (0 until all.length()).map { all.getJSONObject(it) }.find { it.getString("id") == target.substringAfter(':') }
                                    ?: throw ApiFailure(404, "Không tìm thấy buổi học.")
                            }
                            target == "profile" || target == "edit" -> fresh
                            target == "progress" -> api.request("GET", "/api/progress")
                            target == "notifications" -> api.request("GET", "/api/notifications")
                            target == "reports" -> api.request("GET", "/api/reports")
                            target == "evidence" -> api.request("GET", "/api/evidence")
                            target == "calls" -> api.request("GET", "/api/calls")
                            else -> JSONObject()
                        }
                    }
                }
                if (revision.get() == request) mutable.postValue(UserScreen(target, data))
            } catch (e: Exception) {
                if (api.token.isEmpty() && target !in listOf("login","register","forgot","settings")) clearSessionData()
                if (revision.get() == request) mutable.postValue(UserScreen(target, error = describe(e)))
            } finally {
                loads.decrementAndGet()
            }
        }
    }
    fun action(destination: String = route, notice: String? = null, operation: () -> Unit) {
        if (busy) return
        busy = true
        val request = revision.incrementAndGet()
        mutable.value = UserScreen(route, loading = true)
        worker.execute {
            try {
                operation()
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    busy = false
                    if (revision.get() == request) {
                        drafts.clear()
                        if (notice != null) android.widget.Toast.makeText(getApplication<Application>(), notice, android.widget.Toast.LENGTH_LONG).show()
                        load(destination)
                    }
                }
            } catch (e: Exception) {
                busy = false
                if (revision.get() == request) mutable.postValue(UserScreen(route, error = describe(e)))
            }
        }
    }
    fun skillNames(values: JSONArray?): String = if (values == null) "Chưa khai báo" else (0 until values.length()).map { index ->
        val id = values.getString(index)
        (0 until skills.length()).map { skills.getJSONObject(it) }.find { it.getString("id") == id }?.getString("name") ?: id
    }.joinToString(", ").ifEmpty { "Chưa khai báo" }
    private fun describe(e: Exception) = if (e is ApiFailure || e is IllegalArgumentException) e.message ?: "Dữ liệu không hợp lệ."
        else "Không kết nối được máy chủ. Kiểm tra địa chỉ, mạng và trạng thái backend."
    fun clearSessionData() { me = JSONObject(); skills = JSONArray(); history.clear(); hasOlder.clear(); drafts.clear() }
    override fun onCleared() { worker.shutdownNow(); mediaWorker.shutdownNow() }
}
