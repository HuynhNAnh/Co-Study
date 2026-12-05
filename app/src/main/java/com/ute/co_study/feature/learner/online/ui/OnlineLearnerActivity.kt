package com.ute.co_study.feature.learner.online.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.ute.co_study.R
import com.ute.co_study.feature.learner.online.viewmodel.UserViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.TimeZone

/** Native XML Views client. Networking and screen data are owned by UserViewModel. */
class OnlineLearnerActivity : AppCompatActivity() {
    private val vm: UserViewModel by viewModels()
    private lateinit var content: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var error: TextView
    private lateinit var title: TextView
    private lateinit var tabs: LinearLayout
    private lateinit var actions: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private var pending = false
    private var renderedRoute = ""
    private var renderedData = ""
    private var uploadKey = ""
    private var data = JSONObject()
    private var lastCall = ""
    private var polling = false
    private val teal by lazy { getColor(R.color.co_study_green) }
    private val ink by lazy { getColor(R.color.co_study_ink) }
    private val muted by lazy { getColor(R.color.co_study_muted) }
    private val mint by lazy { getColor(R.color.co_study_mint) }
    private val blue by lazy { getColor(R.color.co_study_sky) }
    private val lavender by lazy { getColor(R.color.co_study_lavender) }
    private val peach by lazy { getColor(R.color.co_study_peach) }
    private val upload = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val key = uploadKey
            toast("Đang tải tệp lên…")
            background({ vm.api.upload(uri) }) { result ->
                vm.drafts[key + "Id"] = result.getString("id")
                vm.drafts[key + "Name"] = result.getString("name")
                toast("Đã tải lên: " + result.getString("name"))
                render(vm.route, data)
            }
        }
    }
    private val ticker = object : Runnable {
        override fun run() {
            if (!isFinishing && vm.api.token.isNotBlank()) {
                if (vm.route.startsWith("chat:") || vm.route in listOf("calls","notifications","invitations","schedule")) vm.load(silent = true)
                if (!polling) {
                    polling = true
                    vm.mediaWorker.execute {
                        val calls = runCatching { vm.api.request("GET", "/api/calls").getJSONArray("items") }.getOrNull()
                        runOnUiThread {
                            polling = false
                            if (!isFinishing && !isDestroyed) {
                                if (vm.api.token.isBlank() && vm.route !in listOf("login","register","forgot","settings")) vm.load("login")
                                else if (calls != null) incoming(calls)
                            }
                        }
                    }
                }
            }
            handler.postDelayed(this, 5000)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_online)
        content = findViewById(R.id.online_content); scroll = findViewById(R.id.online_scroll)
        error = findViewById(R.id.online_error); title = findViewById(R.id.online_title); tabs = findViewById(R.id.online_tabs)
        actions = findViewById(R.id.online_actions)
        uploadKey = savedInstanceState?.getString("uploadKey").orEmpty()
        val root = findViewById<View>(R.id.online_root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, keyboard.bottom)); insets
        }
        findViewById<Button>(R.id.online_notifications).setOnClickListener { go(if (vm.api.token.isBlank()) "settings" else "notifications") }
        title.setOnClickListener { go(if (vm.api.token.isBlank()) "login" else "home") }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    vm.route.startsWith("chat:") -> go("messages")
                    vm.route.startsWith("session:") || vm.route.startsWith("new-session:") -> go("schedule")
                    vm.route in listOf("edit","progress","reports","evidence","settings") && vm.api.token.isNotBlank() -> go("profile")
                    vm.route != "home" && vm.api.token.isNotBlank() -> go("home")
                    vm.route != "login" && vm.api.token.isBlank() -> go("login")
                    else -> finish()
                }
            }
        })
        vm.state.observe(this) { state ->
            pending = state.loading
            findViewById<ProgressBar>(R.id.online_loading).visibility = if (pending) View.VISIBLE else View.GONE
            error.visibility = if (state.error == null) View.GONE else View.VISIBLE
            error.text = state.error?.plus("\nChạm để thử lại.")
            error.setOnClickListener { vm.load() }
            if (state.error != null && vm.api.token.isBlank() && state.route !in listOf("login","register","forgot","settings")) {
                go("login"); return@observe
            }
            if (state.data != null) {
                val serialized = state.data.toString()
                if (state.route != renderedRoute || serialized != renderedData) {
                    data = state.data; render(state.route, state.data); renderedData = serialized; renderedRoute = state.route
                }
            } else if (content.childCount == 0 || renderedRoute != state.route) {
                content.removeAllViews()
                text(content, "Đang kết nối…", 18)
            }
        }
        vm.load()
    }
    override fun onResume() { super.onResume(); handler.removeCallbacks(ticker); handler.postDelayed(ticker, 1000) }
    override fun onPause() { handler.removeCallbacks(ticker); super.onPause() }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("uploadKey", uploadKey)
        super.onSaveInstanceState(outState)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_LONG).show()
    private fun go(route: String) { if (!pending) { vm.load(route); if (route != renderedRoute) scroll.scrollTo(0,0) } }
    private fun json(vararg pairs: Pair<String, Any?>) = JSONObject().apply { pairs.forEach { put(it.first, it.second ?: JSONObject.NULL) } }
    private fun id(value: JSONObject, key: String) = value.optString(key).takeUnless { it.isBlank() || it == "null" }
    private fun objects(array: JSONArray?) = if (array == null) emptyList() else (0 until array.length()).map { array.getJSONObject(it) }
    private fun stamp(time: Long): String = SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale("vi","VN")).apply { timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh") }.format(Date(time))
    private fun text(parent: LinearLayout, value: String, size: Int = 14, color: Int = ink, bold: Boolean = false): TextView = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        setLineSpacing(dp(3).toFloat(), 1f)
        parent.addView(this, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(8) })
    }
    private fun section(heading: String, color: Int = Color.WHITE, parent: LinearLayout = content, block: (LinearLayout) -> Unit): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(18),dp(18),dp(18),dp(14))
            background = GradientDrawable().apply { setColor(color); cornerRadius = resources.getDimension(R.dimen.co_study_radius_card); if (color == Color.WHITE) setStroke(dp(1),Color.rgb(226,232,240)) }
            elevation = if (color == Color.WHITE) dp(1).toFloat() else 0f
        }
        parent.addView(box, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(14) })
        if (heading.isNotBlank()) text(box, heading, 18, if (color == teal) Color.WHITE else ink, true)
        block(box); return box
    }
    private fun button(parent: LinearLayout, label: String, secondary: Boolean = false, action: () -> Unit): MaterialButton = MaterialButton(this).apply {
        text = label; isAllCaps = false; cornerRadius = dp(14); minHeight = dp(48)
        backgroundTintList = android.content.res.ColorStateList.valueOf(if (secondary) mint else teal)
        setTextColor(if (secondary) teal else Color.WHITE)
        parent.addView(this, LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(4) })
        setOnClickListener { if (!pending) action() }
    }
    private fun field(parent: LinearLayout, label: String, initial: String = "", password: Boolean = false, multiline: Boolean = false, numeric: Boolean = false, draftKey: String = label): EditText {
        text(parent,label,12,muted)
        val key = vm.route + "|" + draftKey
        return EditText(this).apply {
            tag = key
            inputType = when { password -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD; numeric -> InputType.TYPE_CLASS_NUMBER; multiline -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE; else -> InputType.TYPE_CLASS_TEXT }
            setText(vm.drafts[key] ?: initial); textSize = 16f; setTextColor(ink); setPadding(dp(12),dp(12),dp(12),dp(12))
            background = GradientDrawable().apply { setColor(Color.rgb(248,250,252)); cornerRadius = dp(12).toFloat(); setStroke(dp(1),Color.rgb(203,213,225)) }
            if (!multiline) setSingleLine(true) else minLines = 2
            filters = arrayOf(android.text.InputFilter.LengthFilter(if (password) 128 else 5000))
            parent.addView(this,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(12) })
            doAfterTextChanged { vm.drafts[key] = it.toString() }
            contentDescription = label
        }
    }
    private fun attachment(parent: LinearLayout, key: String = vm.route + "|file") {
        button(parent, vm.drafts[key + "Name"]?.let { "Đã chọn: $it · Đổi tệp" } ?: "Đính kèm ảnh/tệp (tối đa 8 MB)", true) {
            uploadKey = key; upload.launch(arrayOf("image/jpeg","image/png","image/webp","application/pdf","text/plain","application/zip","application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
        }
    }
    private fun attachmentId(key: String = vm.route + "|file"): Any = vm.drafts[key + "Id"] ?: JSONObject.NULL
    private fun background(task: () -> JSONObject, success: (JSONObject) -> Unit) {
        vm.mediaWorker.execute { try { val value = task(); runOnUiThread { if (!isDestroyed && !isFinishing) success(value) } } catch (e: Exception) { runOnUiThread { if (!isDestroyed) toast(e.message ?: "Không kết nối được máy chủ.") } } }
    }
    private fun mutate(path: String, body: JSONObject = JSONObject(), destination: String = vm.route, method: String = "POST", notice: String = "Đã cập nhật") {
        vm.action(destination, notice) { vm.api.request(method,path,body) }
    }
    private fun skills(parent: LinearLayout, label: String, initial: JSONArray?, single: Boolean = false): () -> JSONArray {
        val key = vm.route + "|" + label
        fun values() = JSONArray(vm.drafts[key] ?: initial?.toString() ?: "[]")
        val display = text(parent,"$label: ${vm.skillNames(values())}",14,teal,true)
        button(parent,"Chọn $label",true) {
            val options = objects(vm.skills); val selected = options.map { skill -> (0 until values().length()).any { values().getString(it) == skill.getString("id") } }.toBooleanArray()
            if (single) {
                val labels = arrayOf("Tất cả kỹ năng") + options.map { it.getString("name") }.toTypedArray()
                AlertDialog.Builder(this).setTitle(label).setSingleChoiceItems(labels, selected.indexOfFirst { it } + 1) { dialog, index ->
                    vm.drafts[key] = if(index==0) "[]" else JSONArray(listOf(options[index-1].getString("id"))).toString()
                    display.text = "$label: ${vm.skillNames(values())}"
                    dialog.dismiss()
                }.setNegativeButton("Đóng",null).show()
                return@button
            }
            AlertDialog.Builder(this).setTitle(label).setMultiChoiceItems(options.map { it.getString("name") }.toTypedArray(),selected) { _, index, checked -> selected[index] = checked }
                .setNegativeButton("Hủy",null).setPositiveButton("Áp dụng") { _,_ ->
                    vm.drafts[key] = JSONArray(options.filterIndexed { index,_ -> selected[index] }.map { it.getString("id") }).toString()
                    display.text = "$label: ${vm.skillNames(values())}"
                }.show()
        }
        return ::values
    }
    private fun avatar(parent: LinearLayout, person: JSONObject) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        parent.addView(row, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(8) })
        val image = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "Ảnh đại diện " + person.optString("name")
            background = GradientDrawable().apply { setColor(mint); cornerRadius = dp(26).toFloat() }
            clipToOutline = true
        }
        row.addView(image,LinearLayout.LayoutParams(dp(52),dp(52)).apply { marginEnd = dp(12) })
        val copy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; row.addView(copy,LinearLayout.LayoutParams(0,-2,1f))
        text(copy,person.optString("name"),18,ink,true)
        text(copy, "★ " + String.format(Locale.US,"%.1f",person.optDouble("rating",0.0)) + " · ${person.optInt("reviewCount")} đánh giá",12,muted)
        val avatar = id(person,"avatar")
        if (avatar == null) image.setImageResource(R.drawable.ic_person)
        else vm.mediaWorker.execute { val bitmap=runCatching { val bytes=vm.api.download(avatar).first; android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size) }.getOrNull(); runOnUiThread { if (!isDestroyed && bitmap != null) image.setImageBitmap(bitmap) } }
    }
    private fun navigation(route: String) {
        tabs.removeAllViews()
        if (vm.api.token.isBlank()) { tabs.visibility = View.GONE; return }
        tabs.visibility = View.VISIBLE
        val choices=listOf(Triple("⌂\nTrang chủ","home",R.drawable.ic_home),Triple("♧\nGhép cặp","discover",R.drawable.ic_study_partners),Triple("▤\nTin nhắn","messages",R.drawable.ic_message),Triple("▦\nLịch học","schedule",R.drawable.ic_study_calendar),Triple("○\nCá nhân","profile",R.drawable.ic_person))
        for ((label,dest,icon) in choices) {
            val selected = route.substringBefore('?').substringBefore(':') == dest || dest=="profile"&&route in listOf("edit","progress","evidence","reports","settings")
            val tab=TextView(this).apply { text=label.substringAfter('\n'); textSize=10f; gravity=Gravity.CENTER; setTextColor(if(selected)teal else muted); minHeight=dp(56); setPadding(dp(2),dp(8),dp(2),dp(6));
                setCompoundDrawablesWithIntrinsicBounds(0,icon,0,0); compoundDrawablePadding=dp(4)
                if(selected)background=GradientDrawable().apply { setColor(mint);cornerRadius=dp(16).toFloat() }
                setOnClickListener { go(dest) }; contentDescription=label.substringAfter('\n') }
            tabs.addView(tab,LinearLayout.LayoutParams(0,-2,1f))
        }
    }
    private fun render(route: String, value: JSONObject) {
        val previousScroll = scroll.scrollY
        val focused = currentFocus as? EditText
        val focusTag = focused?.tag
        val cursor = focused?.selectionStart ?: -1
        content.removeAllViews(); actions.removeAllViews()
        actions.visibility = if (route.startsWith("chat:")) View.VISIBLE else View.GONE
        navigation(route)
        findViewById<Button>(R.id.online_notifications).text=if(vm.api.token.isBlank())"Kết nối" else "Thông báo"
        title.text = when {route=="home"->"Co-Study";route.startsWith("discover")->"Tìm bạn cùng tiến";route.startsWith("chat:")->value.optJSONObject("peer")?.optString("name")?:"Trò chuyện";route=="schedule"->"Lịch học của tôi";route=="profile"->"Hồ sơ của tôi";else->"Co-Study · " + mapOf("login" to "Đăng nhập","register" to "Đăng ký","forgot" to "Khôi phục mật khẩu","messages" to "Tin nhắn","edit" to "Chỉnh sửa hồ sơ","invitations" to "Lời mời","progress" to "Thành tích","evidence" to "Minh chứng kỹ năng","reports" to "Báo cáo của tôi","notifications" to "Thông báo","settings" to "Kết nối","calls" to "Cuộc gọi")[route].orEmpty()}
        when {
            route in listOf("login","register","forgot") -> authentication(route)
            route=="settings" -> settings()
            route=="home" -> home(value)
            route.startsWith("discover") -> discovery(value)
            route.startsWith("partner:") -> partner(value)
            route=="invitations" -> invitations(value)
            route=="messages" -> threads(value)
            route.startsWith("chat:") -> chat(value,route.substringAfter(':'))
            route=="schedule" -> schedule(value)
            route.startsWith("session:") -> session(value)
            route.startsWith("new-session:") -> newSession(route.substringAfter(':'))
            route=="profile" -> profile(value)
            route=="edit" -> edit(value)
            route=="progress" -> progress(value)
            route=="evidence" -> evidence(value)
            route=="notifications" -> notifications(value)
            route=="reports" -> reports(value)
            route.startsWith("report:") -> report(route.substringAfter(':'))
            route=="calls" -> calls(value)
        }
        if (route==renderedRoute) scroll.post { scroll.scrollTo(0,previousScroll) }
        if (focusTag != null && route == renderedRoute) {
            val editor = content.findViewWithTag<EditText>(focusTag) ?: actions.findViewWithTag<EditText>(focusTag)
            editor?.requestFocus()
            if (editor != null) editor.setSelection(cursor.coerceIn(0, editor.text.length))
        }
    }
    private fun authentication(route: String) {
        section("Học cùng nhau. Tiến xa hơn.",teal) { text(it,"Kết nối đúng bạn học, trao đổi kỹ năng và cùng tiến bộ.",15,Color.WHITE) }
        section(if(route=="register")"Tạo tài khoản" else if(route=="forgot")"Nhận liên kết qua email" else "Chào mừng trở lại") { box ->
            val name = if(route=="register")field(box,"Họ tên") else null
            val email = field(box,"Email"); email.inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            val password = if(route!="forgot")field(box,"Mật khẩu",password=true) else null
            val confirm = if(route=="register")field(box,"Nhập lại mật khẩu",password=true) else null
            button(box,if(route=="register")"Đăng ký" else if(route=="forgot")"Gửi email khôi phục" else "Đăng nhập") {
                if(confirm!=null&&confirm.text.toString()!=password!!.text.toString()){confirm.error="Mật khẩu không khớp";return@button}
                val body=json("email" to email.text.toString(),"password" to password?.text?.toString(),"name" to name?.text?.toString())
                if(route=="forgot")vm.action("forgot","Nếu email tồn tại, liên kết khôi phục đã được gửi."){vm.api.request("POST","/api/auth/forgot",body)}
                else vm.action("home"){val auth=vm.api.authenticate("/api/auth/"+if(route=="register")"register" else "login",body);if(auth.getJSONObject("user").getString("role")!="learner"){vm.api.clear();throw IllegalArgumentException("Đây là khu vực User. Hãy dùng tài khoản học viên.")};vm.clearSessionData()}
            }
            if(route=="login") {button(box,"Tạo tài khoản",true){go("register")};button(box,"Quên mật khẩu?",true){go("forgot")}}
            else button(box,"Quay lại đăng nhập",true){go("login")}
            button(box,"Kết nối máy chủ",true){go("settings")}
        }
    }
    private fun settings() {
        section("Kết nối backend") { box ->
            text(box,"Trình giả lập dùng http://10.0.2.2:8080. Thiết bị thật dùng địa chỉ HTTPS hoặc IP LAN của máy chạy server. HTTP chỉ dùng ở bản debug.")
            val address=field(box,"Địa chỉ máy chủ",vm.api.baseUrl)
            button(box,"Lưu và kiểm tra kết nối") {
                val url = address.text.toString()
                val changed = url.trim().trimEnd('/') != vm.api.baseUrl
                vm.action(if(changed || vm.api.token.isBlank())"login" else "profile","Kết nối máy chủ thành công") {vm.api.configure(url);if(changed)vm.clearSessionData();vm.api.request("GET","/health")}
            }
            button(box,"Quay lại",true){go(if(vm.api.token.isBlank())"login" else "profile")}
        }
    }
    private fun home(value: JSONObject) {
        text(content,"Chào ${vm.me.optString("name")}!",26,ink,true)
        text(content,"Hôm nay mình cùng học gì?",15,muted)
        section("Trao kỹ năng.\nNhận kiến thức.",teal) { box ->
            text(box,"Bạn chia sẻ ${vm.skillNames(vm.me.optJSONArray("share"))}, học thêm ${vm.skillNames(vm.me.optJSONArray("learn"))}.",15,Color.WHITE)
            button(box,"Tìm bạn học",true){go("discover")}
        }
        val progress=value.optJSONObject("progress")?:JSONObject()
        section("${progress.optInt("current")} ngày học liên tiếp",peach){box->text(box,"Mỗi buổi học, một bước tiến.");button(box,"Xem thành tích",true){go("progress")}}
        text(content,"Bạn học phù hợp",20,ink,true)
        objects(value.optJSONArray("partners")).forEach { person -> partnerCard(person) }
        if(value.optJSONArray("partners")?.length()==0)section("Chưa có bạn học") { text(it,"Cập nhật kỹ năng hoặc mời bạn tạo tài khoản để bắt đầu.") }
        val upcoming=objects(value.optJSONArray("sessions")).filter {it.getLong("start_at")>=System.currentTimeMillis() && it.getString("status") !in listOf("declined","canceled")}.minByOrNull {it.getLong("start_at")}
        section("Buổi học sắp tới",blue) { box -> if(upcoming==null)text(box,"Chưa có lịch học. Kết nối một bạn học để đề xuất lịch.") else {text(box,upcoming.getString("subject"),18,ink,true);text(box,stamp(upcoming.getLong("start_at")));button(box,"Xem chi tiết",true){go("session:"+upcoming.getString("id"))}} }
        button(content,"Lời mời trao đổi",true){go("invitations")}
    }
    private fun partnerCard(person: JSONObject) {
        section("") { box ->
            avatar(box,person);text(box,"Có thể chia sẻ: ${vm.skillNames(person.optJSONArray("share"))}",14,teal,true)
            text(box,"Muốn học: ${vm.skillNames(person.optJSONArray("learn"))}",14,Color.rgb(109,40,217))
            text(box,"Phù hợp ${person.optInt("score")}% · ${person.optString("availability","Chưa cập nhật lịch rảnh")}",12,muted)
            button(box,"Xem hồ sơ",true){go("partner:"+person.getString("id"))}
        }
    }
    private fun discovery(value: JSONObject) {
        section("Kết nối đúng người, học điều bạn thích") { box ->
            val filters=Uri.parse("https://local/"+vm.route)
            val query=field(box,"Tìm kỹ năng hoặc tên bạn học",filters.getQueryParameter("q").orEmpty())
            val initial=filters.getQueryParameter("skill")?.let {JSONArray(listOf(it))}?:JSONArray()
            val filter=skills(box,"Kỹ năng cần tìm",initial,single=true)
            button(box,"Tìm kiếm") {val skill=filter().optString(0,"");go("discover?q="+Uri.encode(query.text.toString())+if(skill.isBlank())"" else "&skill="+Uri.encode(skill))}
            button(box,"Lời mời đã gửi và nhận",true){go("invitations")}
        }
        text(content,"${value.optInt("total")} bạn học",16,muted)
        objects(value.optJSONArray("items")).forEach(::partnerCard)
        if(value.optJSONArray("items")?.length()==0)section("Chưa tìm thấy bạn phù hợp"){text(it,"Thử kỹ năng khác hoặc xóa bộ lọc.")}
        val page=value.optInt("page",1); val size=value.optInt("size",15)
        fun pageRoute(next:Int):String {val uri=Uri.parse("https://local/"+vm.route);return "discover"+uri.buildUpon().clearQuery().apply {uri.queryParameterNames.filter {it!="page"}.forEach {appendQueryParameter(it,uri.getQueryParameter(it))};appendQueryParameter("page",next.toString())}.build().encodedQuery?.let {"?$it"}.orEmpty()}
        if(page>1)button(content,"Trang trước",true){go(pageRoute(page-1))}
        if(page*size<value.optInt("total"))button(content,"Trang tiếp",true){go(pageRoute(page+1))}
    }
    private fun partner(value: JSONObject) {
        val p=value.getJSONObject("user");val peer=p.getString("id")
        section(""){box->avatar(box,p);text(box,p.optString("bio"));text(box,"Mục tiêu: "+p.optString("goal"));text(box,"Có thể chia sẻ: "+vm.skillNames(p.optJSONArray("share")),14,teal,true);text(box,"Muốn học: "+vm.skillNames(p.optJSONArray("learn")),14,Color.rgb(109,40,217));text(box,"Đã xác minh: "+vm.skillNames(p.optJSONArray("verifiedSkills")));text(box,p.optString("availability"))}
        section("Cùng học với ${p.getString("name")}"){box->val note=field(box,"Lời nhắn",multiline=true);button(box,"Gửi lời mời trao đổi"){mutate("/api/invitations",json("recipient" to peer,"note" to note.text.toString()),"invitations")};button(box,"Đề xuất lịch học",true){go("new-session:$peer")};button(box,"Báo cáo người dùng",true){go("report:$peer")}}
        objects(value.optJSONArray("reviews")).forEach {review->section("★ ${review.getInt("stars")} · ${review.optString("authorName")}"){text(it,review.getString("text"))}}
    }
    private fun invitations(value: JSONObject) {
        val items=objects(value.optJSONArray("items"));if(items.isEmpty())section("Chưa có lời mời"){text(it,"Tìm một bạn phù hợp để bắt đầu.")}
        for(item in items)section(if(item.getString("sender")==vm.me.getString("id"))"Đã gửi · "+item.getString("recipientName") else "Nhận từ · "+item.getString("senderName")) {box->
            text(box,status(item.getString("status")),14,teal,true);text(box,item.getString("note"));text(box,stamp(item.getLong("created_at")),12,muted)
            if(item.getString("recipient")==vm.me.getString("id")&&item.getString("status")=="pending") {
                button(box,"Chấp nhận"){mutate("/api/invitations/${item.getString("id")}/accept",destination="messages")}
                button(box,"Từ chối",true){mutate("/api/invitations/${item.getString("id")}/decline")}
            }
        }
    }
    private fun threads(value: JSONObject) {
        button(content,"Lời mời trao đổi",true){go("invitations")};button(content,"Cuộc gọi",true){go("calls")}
        val items=objects(value.optJSONArray("items"));if(items.isEmpty())section("Bắt đầu trò chuyện"){text(it,"Sau khi hai bạn chấp nhận kết nối, hội thoại sẽ xuất hiện tại đây.")}
        for(item in items)section(""){box->avatar(box,item.getJSONObject("peer"));text(box,item.optJSONObject("last")?.optString("text").orEmpty().ifBlank {"Hãy gửi lời chào đầu tiên"});button(box,"Mở trò chuyện",true){go("chat:"+item.getString("id"))}}
    }
    private fun chat(value: JSONObject,thread: String) {
        val peer=value.getJSONObject("peer")
        section("Học cùng ${peer.getString("name")}",blue){box->button(box,"Đề xuất lịch học",true){go("new-session:"+peer.getString("id"))};button(box,"Gọi thoại",true){dial(thread,false)};button(box,"Gọi video",true){dial(thread,true)}}
        val items=objects(value.optJSONArray("items"))
        if(value.optBoolean("hasOlder"))button(content,"Tải tin nhắn cũ hơn",true){vm.load(older=true)}
        items.forEach {item->section(if(item.getString("sender")==vm.me.getString("id"))"Bạn" else peer.getString("name"),if(item.getString("sender")==vm.me.getString("id"))mint else Color.WHITE){box->text(box,item.getString("text"));text(box,stamp(item.getLong("created_at")),11,muted);id(item,"attachment")?.let {file->button(box,"Mở "+item.optString("attachmentName","tệp"),true){openFile(file)}}}}
        val fileKey=vm.route+"|file"
        vm.drafts[fileKey+"Name"]?.let { name ->
            val fileRow=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL }
            actions.addView(fileRow)
            val label=TextView(this).apply {text="Tệp: $name";setTextColor(teal);textSize=12f;maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END}
            fileRow.addView(label,LinearLayout.LayoutParams(0,-2,1f))
            button(fileRow,"Bỏ tệp",true){vm.drafts.remove(fileKey+"Id");vm.drafts.remove(fileKey+"Name");render(vm.route,data)}.layoutParams=LinearLayout.LayoutParams(-2,-2)
        }
        val composer=LinearLayout(this).apply {orientation=LinearLayout.HORIZONTAL;gravity=Gravity.BOTTOM;setPadding(0,dp(6),0,dp(6))}
        actions.addView(composer)
        val attach=ImageButton(this).apply {setImageResource(R.drawable.ic_chat_attach);contentDescription="Đính kèm ảnh hoặc tệp";background=null;setOnClickListener{if(!pending){uploadKey=fileKey;upload.launch(arrayOf("image/*","application/pdf","text/plain","application/zip","application/vnd.openxmlformats-officedocument.wordprocessingml.document"))}}}
        composer.addView(attach,LinearLayout.LayoutParams(dp(48),dp(48)))
        val draftKey=vm.route+"|Nội dung tin nhắn"
        val editor=EditText(this).apply {
            tag=draftKey;hint="Nhắn cho bạn học…";contentDescription="Nội dung tin nhắn"
            setText(vm.drafts[draftKey].orEmpty());textSize=15f;setTextColor(ink);minLines=1;maxLines=3
            inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            filters=arrayOf(android.text.InputFilter.LengthFilter(5000));setPadding(dp(12),dp(10),dp(12),dp(10))
            background=GradientDrawable().apply {setColor(Color.rgb(241,245,249));cornerRadius=dp(18).toFloat()}
            doAfterTextChanged{vm.drafts[draftKey]=it.toString()}
        }
        composer.addView(editor,LinearLayout.LayoutParams(0,-2,1f).apply {bottomMargin=dp(4)})
        button(composer,"Gửi"){
            val payload=editor.text.toString()+"|"+attachmentId().toString()
            val clientKey=vm.route+"|clientId"
            if(vm.drafts[clientKey+"Payload"]!=payload){vm.drafts[clientKey]=UUID.randomUUID().toString();vm.drafts[clientKey+"Payload"]=payload}
            val clientId=vm.drafts.getOrPut(clientKey){UUID.randomUUID().toString()}
            mutate("/api/threads/$thread/messages",json("text" to editor.text.toString(),"attachment" to attachmentId(),"clientId" to clientId))
        }.layoutParams=LinearLayout.LayoutParams(-2,-2).apply {marginStart=dp(6)}
    }
    private fun schedule(value: JSONObject) {
        text(content,stamp(System.currentTimeMillis()),15,muted)
        val all=objects(value.optJSONArray("items"))
        val cal=Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"))
        cal.add(Calendar.DAY_OF_MONTH,-((cal.get(Calendar.DAY_OF_WEEK)+5)%7))
        fun dayKey(time:Long)=SimpleDateFormat("yyyy-MM-dd",Locale.US).apply{timeZone=TimeZone.getTimeZone("Asia/Ho_Chi_Minh")}.format(Date(time))
        section("Tuần này",mint){box->
            val strip=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};box.addView(strip)
            listOf("T2","T3","T4","T5","T6","T7","CN").forEach {day->
                val key=dayKey(cal.timeInMillis);val hasEvent=all.any{dayKey(it.getLong("start_at"))==key}
                val selected=vm.drafts["schedule|day"]==key
                val cell=TextView(this).apply{
                    text="$day\n${cal.get(Calendar.DAY_OF_MONTH)}"+(if(hasEvent)"\n•" else "\n ");textSize=13f;gravity=Gravity.CENTER;minHeight=dp(64)
                    setTextColor(if(selected)Color.WHITE else teal)
                    if(selected)background=GradientDrawable().apply{setColor(teal);cornerRadius=dp(12).toFloat()}
                    setOnClickListener{vm.drafts["schedule|day"]=key;render(vm.route,data)}
                }
                strip.addView(cell,LinearLayout.LayoutParams(0,-2,1f));cal.add(Calendar.DAY_OF_MONTH,1)
            }
            if(vm.drafts.containsKey("schedule|day"))button(box,"Xem tất cả ngày",true){vm.drafts.remove("schedule|day");render(vm.route,data)}
        }
        val filter=vm.drafts["schedule|filter"]?:"upcoming"
        val choices=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};content.addView(choices)
        listOf("Sắp tới" to "upcoming","Hoàn thành" to "completed","Tất cả" to "all").forEach{(label,key)->
            button(choices,label,filter!=key){vm.drafts["schedule|filter"]=key;render(vm.route,data)}.layoutParams=LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=dp(4)}
        }
        button(content,"Tìm bạn để đề xuất lịch",true){go("discover")}
        val items=all.filter{s->(vm.drafts["schedule|day"]?.let{dayKey(s.getLong("start_at"))==it}?:true)&&when(filter){"upcoming"->s.getString("status") in listOf("pending","confirmed","rescheduling","in_progress","awaiting_attendance");"completed"->s.getString("status")=="completed";else->true}}.let{if(filter=="upcoming")it.sortedBy{s->s.getLong("start_at")}else it}
        if(items.isEmpty())section("Chưa có lịch học phù hợp"){text(it,"Thử ngày hoặc bộ lọc khác, hoặc kết nối với bạn học để đề xuất buổi học mới.")}
        for(s in items)section(s.getString("subject"),when(s.getString("status")){"completed"->mint;"pending","rescheduling"->lavender;else->blue}){box->text(box,status(s.getString("status")),14,teal,true);text(box,stamp(s.getLong("start_at"))+" · ${s.getInt("minutes")} phút");text(box,if(s.getString("proposer")==vm.me.getString("id"))s.getString("partnerName") else s.getString("proposerName"));button(box,"Xem chi tiết",true){go("session:"+s.getString("id"))}}
    }
    private fun slot(parent: LinearLayout,initial:Long=System.currentTimeMillis()+3600000):()->Long {
        val key=vm.route+"|startAt";if(!vm.drafts.containsKey(key))vm.drafts[key]=initial.toString()
        val display=text(parent,stamp(vm.drafts.getValue(key).toLong()),18,teal,true)
        button(parent,"Chọn ngày và giờ",true){val cal=Calendar.getInstance().apply {timeInMillis=vm.drafts.getValue(key).toLong()};DatePickerDialog(this,{_,y,m,d->cal.set(y,m,d);TimePickerDialog(this,{_,h,min->cal.set(Calendar.HOUR_OF_DAY,h);cal.set(Calendar.MINUTE,min);cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);vm.drafts[key]=cal.timeInMillis.toString();display.text=stamp(cal.timeInMillis)},cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),true).show()},cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH)).show()}
        return {vm.drafts.getValue(key).toLong()}
    }
    private fun newSession(peer:String) {
        section("Đề xuất buổi học"){box->val subject=field(box,"Chủ đề");val start=slot(box);val minutes=field(box,"Thời lượng (phút)","60",numeric=true);val mode=field(box,"Địa điểm / hình thức","Trực tuyến");button(box,"Gửi đề xuất"){mutate("/api/sessions",json("partner" to peer,"subject" to subject.text.toString(),"startAt" to start(),"minutes" to (minutes.text.toString().toIntOrNull()?:0),"mode" to mode.text.toString()),"schedule")}}
    }
    private fun session(s:JSONObject) {
        val sid=s.getString("id");val version=s.getInt("version");val current=s.getString("status");val myId=vm.me.getString("id")
        fun action(name:String,body:JSONObject=JSONObject()){body.put("version",version);mutate("/api/sessions/$sid/$name",body)}
        section(s.getString("subject"),blue){box->text(box,status(current),18,teal,true);text(box,stamp(s.getLong("start_at"))+" · ${s.getInt("minutes")} phút");text(box,s.getString("mode"));text(box,"${s.getString("proposerName")} ↔ ${s.getString("partnerName")}");
            s.optJSONObject("proposal")?.let {text(box,"Đề xuất mới: "+stamp(it.getLong("startAt"))+" · ${it.getInt("minutes")} phút")}
            val changeBy=if(current=="rescheduling")s.optString("change_by") else s.getString("proposer")
            if(current in listOf("pending","rescheduling")&&changeBy!=myId){button(box,"Đồng ý"){action("accept")};button(box,"Từ chối",true){action("decline")}}
            if(current=="confirmed")button(box,"Bắt đầu buổi học"){action("start")}
            if(current=="in_progress")button(box,"Hoàn thành và xác nhận tham gia"){action("complete")}
            if(current=="awaiting_attendance") {
                text(box,"Đã xác nhận: ${s.getJSONArray("attendance").length()}/2. Cần đủ thời lượng và hai người xác nhận để ghi nhận.")
                if(objects(s.getJSONArray("attendance")).none {it.getString("user_id")==myId})button(box,"Xác nhận tôi đã tham gia"){action("attendance")}
            }
        }
        if(current=="confirmed")section("Đề nghị đổi lịch",lavender){box->val start=slot(box,s.getLong("start_at"));val minutes=field(box,"Thời lượng mới",s.getInt("minutes").toString(),numeric=true);val reason=field(box,"Lý do đổi lịch",multiline=true);button(box,"Gửi đề nghị"){action("reschedule",json("startAt" to start(),"minutes" to (minutes.text.toString().toIntOrNull()?:0),"reason" to reason.text.toString()))}}
        if(current in listOf("pending","confirmed","rescheduling"))section("Hủy lịch"){box->val reason=field(box,"Lý do hủy",multiline=true);button(box,"Hủy buổi học",true){AlertDialog.Builder(this).setTitle("Hủy buổi học?").setMessage("Bạn học sẽ nhận thông báo kèm lý do.").setNegativeButton("Quay lại",null).setPositiveButton("Hủy lịch"){_,_->action("cancel",json("reason" to reason.text.toString()))}.show()}}
        if(current=="completed")section("Đánh giá bạn học"){box->if(objects(s.getJSONArray("reviews")).any{it.getString("author")==myId})text(box,"Bạn đã gửi đánh giá cho buổi học này.") else {val stars=field(box,"Số sao (1–5)","5",numeric=true);val review=field(box,"Nhận xét",multiline=true);button(box,"Gửi đánh giá"){action("review",json("stars" to (stars.text.toString().toIntOrNull()?:0),"text" to review.text.toString()))}}}
        section("Lịch sử buổi học"){box->objects(s.optJSONArray("events")).forEach {text(box,stamp(it.getLong("at"))+" · "+status(it.getString("action"))+"\n"+it.getString("detail"),12,muted)}}
    }
    private fun profile(value:JSONObject) {
        val p=value.getJSONObject("user")
        section(""){box->avatar(box,p);text(box,p.optString("bio"));text(box,"Chia sẻ: "+vm.skillNames(p.optJSONArray("share")));text(box,"Muốn học: "+vm.skillNames(p.optJSONArray("learn")));text(box,"Đã xác minh: "+vm.skillNames(p.optJSONArray("verifiedSkills")));text(box,p.optString("availability"));id(p,"featuredBadge")?.let {text(box,"Huy hiệu nổi bật: $it",14,teal,true)}}
        section("Tài khoản"){box->listOf("Chỉnh sửa hồ sơ" to "edit","Minh chứng kỹ năng" to "evidence","Streak và huy hiệu" to "progress","Thông báo" to "notifications","Báo cáo của tôi" to "reports","Kết nối máy chủ" to "settings").forEach {(label,route)->button(box,label,true){go(route)}};button(box,"Đăng xuất",true){vm.action("login"){try{vm.api.request("POST","/api/logout",JSONObject())}finally{vm.api.clear();vm.clearSessionData()}}}}
    }
    private fun edit(value:JSONObject) {
        val p=value.getJSONObject("user")
        section("Thông tin cá nhân"){box->val name=field(box,"Họ tên",p.getString("name"));val bio=field(box,"Giới thiệu",p.optString("bio"),multiline=true);val goal=field(box,"Mục tiêu",p.optString("goal"),multiline=true);val availability=field(box,"Thời gian rảnh",p.optString("availability"));val share=skills(box,"Kỹ năng chia sẻ",p.optJSONArray("share"));val learn=skills(box,"Kỹ năng muốn học",p.optJSONArray("learn"));text(box,"Ảnh đại diện",14,teal,true);attachment(box,vm.route+"|avatar");button(box,"Lưu hồ sơ"){mutate("/api/me",json("name" to name.text.toString(),"bio" to bio.text.toString(),"goal" to goal.text.toString(),"availability" to availability.text.toString(),"share" to share(),"learn" to learn(),"avatar" to (vm.drafts[vm.route+"|avatarId"]?:id(p,"avatar")),"featuredBadge" to id(p,"featuredBadge")),"profile","PUT")}}
    }
    private fun progress(value:JSONObject) {
        section("${value.optInt("current")} ngày liên tiếp",peach){box->text(box,"Dài nhất: ${value.optInt("longest")} ngày · ${value.optInt("sessions")} buổi học hợp lệ");text(box,"Tính theo ngày Việt Nam; mỗi ngày được ghi nhận tối đa một lần.")}
        section("Ngày đã ghi nhận"){box->val days=value.optJSONArray("days")?:JSONArray();if(days.length()==0)text(box,"Hoàn thành một buổi học đủ điều kiện và được bạn học xác nhận để bắt đầu.");for(i in 0 until days.length())text(box,stamp(days.getLong(i)*86400000-7*3600000).substringBefore(" ·"))}
        val badges=objects(value.optJSONArray("badges"));if(badges.isEmpty())section("Bộ sưu tập huy hiệu",lavender){text(it,"Các mốc mặc định: streak 3/7/30 ngày, hoặc 5 buổi học hợp lệ cùng một bạn.")}
        badges.forEach {badge->section(badge.getString("title"),lavender){box->text(box,"Đạt ngày "+stamp(badge.getLong("earned_at")));button(box,"Hiển thị trên hồ sơ",true){val p=JSONObject(vm.me.toString());p.put("featuredBadge",badge.getString("key"));mutate("/api/me",p,"profile","PUT")}}}
    }
    private fun evidence(value:JSONObject) {
        section("Gửi minh chứng mới"){box->val selected=skills(box,"Kỹ năng cần xác minh",JSONArray());val detail=field(box,"Mô tả minh chứng",multiline=true);attachment(box);button(box,"Gửi duyệt"){mutate("/api/evidence",json("skills" to selected(),"detail" to detail.text.toString(),"attachment" to attachmentId()))}}
        objects(value.optJSONArray("items")).forEach {e->section(vm.skillNames(e.optJSONArray("skills"))){box->text(box,status(e.getString("status")),14,teal,true);text(box,e.getString("detail"));text(box,"Phản hồi: "+e.optString("note"));id(e,"attachment")?.let {file->button(box,"Mở minh chứng",true){openFile(file)}}}}
    }
    private fun report(peer:String) {
        section("Báo cáo vi phạm"){box->val detail=field(box,"Nội dung phản ánh",multiline=true);attachment(box);button(box,"Gửi báo cáo"){mutate("/api/reports",json("subject" to peer,"detail" to detail.text.toString(),"attachment" to attachmentId()),"reports")}}
    }
    private fun reports(value:JSONObject) {
        val items=objects(value.optJSONArray("items"));if(items.isEmpty())section("Chưa có báo cáo"){text(it,"Bạn có thể gửi phản ánh từ hồ sơ của bạn học.")}
        for(r in items)section("Báo cáo · "+r.getString("subjectName")){box->text(box,status(r.getString("status")),14,teal,true);text(box,r.getString("detail"));id(r,"attachment")?.let {file->button(box,"Mở bằng chứng",true){openFile(file)}};objects(r.optJSONArray("events")).forEach {event->text(box,stamp(event.getLong("at"))+" · "+status(event.getString("action"))+"\n"+event.getString("detail"),12,muted);id(event,"attachment")?.let {file->button(box,"Mở bổ sung",true){openFile(file)}}};if(r.getString("status")=="NEEDS_INFO"){val detail=field(box,"Nội dung bổ sung",multiline=true,draftKey=r.getString("id"));val key=vm.route+"|"+r.getString("id");attachment(box,key);button(box,"Gửi bổ sung"){mutate("/api/reports/${r.getString("id")}/supplement",json("detail" to detail.text.toString(),"attachment" to attachmentId(key)))}}}
    }
    private fun notifications(value:JSONObject) {
        val items=objects(value.optJSONArray("items"));if(items.isEmpty())section("Chưa có thông báo"){text(it,"Hoạt động mới sẽ xuất hiện tại đây.")}
        items.forEach {n->section(if(n.getInt("read")==0)"Mới" else "Đã đọc",if(n.getInt("read")==0)mint else Color.WHITE){box->text(box,n.getString("title"));text(box,stamp(n.getLong("created_at")),12,muted);button(box,"Xem nội dung",true){val route=when(n.getString("kind")){"invitation"->"invitations";"message"->"chat:"+n.getString("target");"session"->"session:"+n.getString("target");"evidence"->"evidence";"report"->"reports";"call"->"calls";else->"progress"};mutate("/api/notifications/${n.getInt("id")}/read",destination=route,notice="Đã đọc")}}}
    }
    private fun calls(value:JSONObject) {
        val items=objects(value.optJSONArray("items"));if(items.isEmpty())section("Không có cuộc gọi đang chờ"){text(it,"Mở một hội thoại để gọi bạn học.")}
        items.forEach {c->section(if(c.getString("caller")==vm.me.getString("id"))c.getString("recipientName") else c.getString("callerName")){box->text(box,if(c.getInt("video")==1)"Cuộc gọi video" else "Cuộc gọi thoại");text(box,status(c.getString("status")));button(box,if(c.getString("status")=="ringing"&&c.getString("recipient")==vm.me.getString("id"))"Nhận cuộc gọi" else "Mở cuộc gọi"){openCall(c.getString("id"))};button(box,"Từ chối / kết thúc",true){mutate("/api/calls/${c.getString("id")}/end",destination="calls")}}}
    }
    private fun dial(thread:String,video:Boolean) {background({vm.api.request("POST","/api/calls",json("thread" to thread,"video" to video))}){openCall(it.getString("id"))}}
    private fun openCall(id:String){startActivity(Intent(this,StudyCallActivity::class.java).putExtra("callId",id))}
    private fun incoming(items:JSONArray){objects(items).firstOrNull {it.getString("recipient")==vm.me.optString("id")&&it.getString("status")=="ringing"&&System.currentTimeMillis()-it.getLong("created_at")<60000&&it.getString("id")!=lastCall}?.let {c->lastCall=c.getString("id");AlertDialog.Builder(this).setTitle("${c.getString("callerName")} đang gọi").setMessage(if(c.getInt("video")==1)"Cuộc gọi video" else "Cuộc gọi thoại").setPositiveButton("Nhận"){_,_->openCall(c.getString("id"))}.setNegativeButton("Từ chối"){_,_->background({vm.api.request("POST","/api/calls/${c.getString("id")}/decline",JSONObject())}){}}.show()}}
    private fun openFile(id:String){background({val(bytes,mime)=vm.api.download(id);val dir=File(cacheDir,"online-downloads").apply{mkdirs()};val extension=android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime.substringBefore(';'))?:"bin";val file=File(dir,"$id.$extension");file.writeBytes(bytes);json("path" to file.absolutePath,"mime" to mime)}){result->val uri=FileProvider.getUriForFile(this,packageName+".online.files",File(result.getString("path")));try{startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,result.getString("mime")).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(_:android.content.ActivityNotFoundException){toast("Đã tải tệp, thiết bị chưa có ứng dụng phù hợp để mở.")}}}
    private fun status(value:String)=mapOf("pending" to "Đang chờ","accepted" to "Đã chấp nhận","approved" to "Đã duyệt","rejected" to "Từ chối duyệt","declined" to "Đã từ chối","confirmed" to "Đã xác nhận","rescheduling" to "Đang đề nghị đổi lịch","canceled" to "Đã hủy","in_progress" to "Đang học","awaiting_attendance" to "Chờ bạn học xác nhận","completed" to "Hoàn thành hợp lệ","NEW" to "Mới tiếp nhận","IN_REVIEW" to "Đang xử lý","NEEDS_INFO" to "Cần bổ sung","ESCALATED" to "Đã chuyển Admin","RETURNED" to "Chờ kiểm duyệt bổ sung","RESOLVED" to "Đã xử lý","DISMISSED" to "Đã đóng","SUPPLY_INFO" to "Đã bổ sung","ringing" to "Đang đổ chuông","active" to "Đang gọi","ended" to "Đã kết thúc","propose" to "Đề xuất lịch","accept" to "Đồng ý lịch","decline" to "Từ chối đề xuất","reschedule" to "Đề nghị đổi lịch","cancel" to "Hủy lịch","start" to "Bắt đầu học","complete" to "Hoàn thành và xác nhận","attendance" to "Bạn học xác nhận","review" to "Gửi đánh giá")[value]?:value
}
