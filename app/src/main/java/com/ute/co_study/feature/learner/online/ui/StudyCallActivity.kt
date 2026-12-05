package com.ute.co_study.feature.learner.online.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.ute.co_study.feature.learner.online.data.UserApi
import org.json.JSONObject
import java.util.concurrent.Executors

/** WebRTC media lives only in a bundled, intercepted HTTPS origin. No external page receives the JS bridge. */
class StudyCallActivity : AppCompatActivity() {
    private lateinit var web: WebView
    private lateinit var status: TextView
    private lateinit var api: UserApi
    private val worker = Executors.newSingleThreadExecutor()
    private var callId = ""
    private var config = JSONObject()
    private var ending = false
    private var mediaReady = false
    private var oldAudioMode = android.media.AudioManager.MODE_NORMAL
    private var oldSpeaker = false
    private val origin = "https://appassets.costudy.local"
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.all { it }) join() else { status.text = "Cần quyền micro và camera cho cuộc gọi này. Hãy cấp quyền trong cài đặt rồi gọi lại."; end() }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        api = UserApi(this); callId = intent.getStringExtra("callId").orEmpty()
        val audio=getSystemService(AUDIO_SERVICE) as android.media.AudioManager
        oldAudioMode=audio.mode;oldSpeaker=audio.isSpeakerphoneOn
        if (callId.isBlank()) { finish(); return }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(android.graphics.Color.rgb(15,23,42)) }
        status = TextView(this).apply { text = "Đang chuẩn bị cuộc gọi…"; textSize = 18f; setPadding(24,24,24,24); setTextColor(android.graphics.Color.WHITE) }
        root.addView(status); web = WebView(this); root.addView(web,LinearLayout.LayoutParams(-1,0,1f)); setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view,insets->val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars());view.setPadding(bars.left,bars.top,bars.right,bars.bottom);insets }
        onBackPressedDispatcher.addCallback(this,object:OnBackPressedCallback(true){override fun handleOnBackPressed(){end()}})
        worker.execute {
            try {
                val call = api.request("GET","/api/calls/$callId")
                val me = api.request("GET","/api/me").getJSONObject("user")
                if(call.getString("status") !in listOf("ringing","active")) throw IllegalStateException("Cuộc gọi đã kết thúc.")
                config=JSONObject().put("caller",call.getString("caller")==me.getString("id")).put("video",call.getInt("video")==1).put("iceServers",call.getJSONArray("iceServers"))
                runOnUiThread {
                    if (isDestroyed || isFinishing) return@runOnUiThread
                    val required=if(config.getBoolean("video"))arrayOf(Manifest.permission.RECORD_AUDIO,Manifest.permission.CAMERA) else arrayOf(Manifest.permission.RECORD_AUDIO)
                    if(required.all {ContextCompat.checkSelfPermission(this,it)==PackageManager.PERMISSION_GRANTED})join() else permissions.launch(required)
                }
            } catch(e:Exception){runOnUiThread{status.text=e.message?:"Không thể mở cuộc gọi."}}
        }
    }
    private fun join() {
        worker.execute {
            try {
                if(!config.getBoolean("caller")) {
                    val call=api.request("GET","/api/calls/$callId")
                    if(call.getString("status")=="ringing")api.request("POST","/api/calls/$callId/accept",JSONObject())
                }
                runOnUiThread { if(!isDestroyed&&!isFinishing)loadPage() }
            }catch(e:Exception){runOnUiThread{status.text=e.message?:"Không thể nhận cuộc gọi."}}
        }
    }
    @Suppress("SetJavaScriptEnabled")
    private fun loadPage() {
        mediaReady=true
        (getSystemService(AUDIO_SERVICE) as android.media.AudioManager).apply {
            mode=android.media.AudioManager.MODE_IN_COMMUNICATION
            isSpeakerphoneOn=config.optBoolean("video")
        }
        web.settings.javaScriptEnabled=true; web.settings.domStorageEnabled=false
        web.settings.allowFileAccess=false; web.settings.allowContentAccess=false
        web.settings.mediaPlaybackRequiresUserGesture=false
        web.addJavascriptInterface(CallBridge(),"CoStudyCall")
        web.webViewClient=object:WebViewClient(){
            override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest)=true
            override fun shouldInterceptRequest(view:WebView,request:WebResourceRequest):WebResourceResponse {
                val uri=request.url
                return if(uri.scheme=="https"&&uri.host=="appassets.costudy.local"&&uri.path=="/call")
                    WebResourceResponse("text/html","UTF-8",200,"OK",mapOf("Content-Security-Policy" to "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; media-src blob:; connect-src 'none'; frame-ancestors 'none'"),assets.open("study-call.html"))
                else WebResourceResponse("text/plain","UTF-8",403,"Forbidden",emptyMap(),"Blocked".byteInputStream())
            }
        }
        web.webChromeClient=object:WebChromeClient(){
            override fun onPermissionRequest(request:PermissionRequest){runOnUiThread{
                val trusted=request.origin.scheme=="https"&&request.origin.host=="appassets.costudy.local"
                val allowed=request.resources.filter {
                    trusted&&((it==PermissionRequest.RESOURCE_AUDIO_CAPTURE&&ContextCompat.checkSelfPermission(this@StudyCallActivity,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)||
                        (config.optBoolean("video")&&it==PermissionRequest.RESOURCE_VIDEO_CAPTURE&&ContextCompat.checkSelfPermission(this@StudyCallActivity,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED))
                }
                if(allowed.isNotEmpty())request.grant(allowed.toTypedArray()) else request.deny()
            }}
        }
        status.text=if(config.getBoolean("video"))"Cuộc gọi video" else "Cuộc gọi thoại"
        web.loadUrl("$origin/call")
    }
    inner class CallBridge {
        @JavascriptInterface fun configuration():String=config.toString()
        @JavascriptInterface fun signal(payload:String):String=try {
            require(payload.length<64000);api.request("POST","/api/calls/$callId/signals",JSONObject().put("payload",JSONObject(payload))).toString()
        }catch(e:Exception){JSONObject().put("error",e.message).toString()}
        @JavascriptInterface fun poll(after:String):String=try {api.request("GET","/api/calls/$callId/signals?after="+(after.toLongOrNull()?:0)).toString()}catch(e:Exception){JSONObject().put("error",e.message).toString()}
        @JavascriptInterface fun state(message:String){runOnUiThread{if(!isDestroyed)status.text=message.take(300)}}
        @JavascriptInterface fun hangup(){runOnUiThread{end()}}
    }
    private fun end() {
        if(ending)return;ending=true
        if(::web.isInitialized)web.evaluateJavascript("window.stopMedia && window.stopMedia()",null)
        worker.execute {
            runCatching {api.request("POST","/api/calls/$callId/end",JSONObject())}
        }
        finish()
    }
    override fun onStop(){if(mediaReady&&!ending&&!isChangingConfigurations)end();super.onStop()}
    override fun onDestroy(){
        if(::web.isInitialized){web.removeJavascriptInterface("CoStudyCall");web.destroy()}
        (getSystemService(AUDIO_SERVICE) as android.media.AudioManager).apply{mode=oldAudioMode;isSpeakerphoneOn=oldSpeaker}
        worker.shutdown();super.onDestroy()
    }
}
