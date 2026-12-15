package tr.dizdar.ssiptv

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import android.view.SurfaceView
import android.view.TextureView
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.ui.SubtitleView
import kotlinx.coroutines.launch
import tr.dizdar.ssiptv.bridge.ApplicationBridge
import tr.dizdar.ssiptv.bridge.web.WebInterface
import tr.dizdar.ssiptv.tools.LocalHttpServer
import tr.dizdar.ssiptv.ui.AppLanguage
import tr.dizdar.ssiptv.ui.AppMenuDialog
import tr.dizdar.ssiptv.update.UpdateChecker
import tr.dizdar.ssiptv.update.UpdateResult

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var videoHolder: FrameLayout
    private lateinit var surfaceView: SurfaceView
    private lateinit var textureView: TextureView
    private lateinit var subtitleView: SubtitleView
    private lateinit var menuFab: ImageButton

    private val bridge: ApplicationBridge
        get() = ApplicationBridge.getInstance()

    private var httpServer: LocalHttpServer? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        hideSystemUI()

        videoHolder = findViewById(R.id.video_holder)
        surfaceView = findViewById(R.id.video_surface)
        textureView = findViewById(R.id.video_texture)
        subtitleView = findViewById(R.id.subtitle_view)
        webView = findViewById(R.id.web_view)
        menuFab = findViewById(R.id.menu_fab)

        configureWebView()
        bridge.init(this, webView, surfaceView, textureView, subtitleView, videoHolder)
        webView.loadUrl("file:///android_asset/index.html")

        menuFab.setOnClickListener { openAppMenu() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!bridge.sendBackKey()) {
                    moveTaskToBack(true)
                }
            }
        })

        checkStartupUpdates()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.setBackgroundColor(Color.TRANSPARENT)
        webView.setLayerType(WebView.LAYER_TYPE_HARDWARE, null)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            allowFileAccess = false
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {}
        webView.addJavascriptInterface(WebInterface(applicationContext), "_ssiptv_androidTV")
    }

    private fun openAppMenu() {
        AppMenuDialog.show(
            context = this,
            scope = lifecycleScope,
            onReloadUi = { bridge.restart() },
            onClearCache = { bridge.clearCache() }
        )
    }

    private fun checkStartupUpdates() {
        lifecycleScope.launch {
            val res = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
            if (res is UpdateResult.UpdateAvailable) {
                val isTr = AppLanguage.current(this@MainActivity) == AppLanguage.TR
                val msg = if (isTr) {
                    "SS IPTV güncellemesi mevcut: ${res.version}"
                } else {
                    "SS IPTV update available: ${res.version}"
                }
                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU ||
            keyCode == KeyEvent.KEYCODE_INFO ||
            keyCode == KeyEvent.KEYCODE_SETTINGS ||
            keyCode == KeyEvent.KEYCODE_GUIDE ||
            keyCode == KeyEvent.KEYCODE_BOOKMARK
        ) {
            openAppMenu()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onStart() {
        super.onStart()
        if (httpServer == null) {
            httpServer = LocalHttpServer(8977) { payload ->
                bridge.onServiceMessage(payload)
            }.also { it.start() }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemUI()
        bridge.suspend(false)
    }

    override fun onPause() {
        bridge.suspend(true)
        super.onPause()
    }

    override fun onStop() {
        httpServer?.stop()
        httpServer = null
        super.onStop()
    }

    override fun onDestroy() {
        httpServer?.stop()
        httpServer = null
        bridge.destroy()
        webView.destroy()
        super.onDestroy()
    }
}
