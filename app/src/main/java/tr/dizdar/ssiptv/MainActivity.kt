package tr.dizdar.ssiptv

import android.Manifest
import android.annotation.SuppressLint
import android.app.UiModeManager
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.ui.SubtitleView
import kotlinx.coroutines.launch
import org.json.JSONObject
import tr.dizdar.ssiptv.bridge.ApplicationBridge
import tr.dizdar.ssiptv.bridge.web.WebInterface
import tr.dizdar.ssiptv.livetv.FamelackRepository
import tr.dizdar.ssiptv.livetv.LiveTvChannel
import tr.dizdar.ssiptv.livetv.LiveTvCountry
import tr.dizdar.ssiptv.player.MediaState
import tr.dizdar.ssiptv.playlist.LocalPlaylistStore
import tr.dizdar.ssiptv.playlist.M3uChannel
import tr.dizdar.ssiptv.tools.LocalHttpServer
import tr.dizdar.ssiptv.ui.AppLanguage
import tr.dizdar.ssiptv.ui.AppMenuDialog
import tr.dizdar.ssiptv.ui.EdAppsDialog
import tr.dizdar.ssiptv.ui.LiveTvDialog
import tr.dizdar.ssiptv.ui.LocalFileBrowserDialog
import tr.dizdar.ssiptv.ui.LocalPlaylistDialog
import tr.dizdar.ssiptv.ui.UpdateDialog
import tr.dizdar.ssiptv.update.UpdateChecker
import tr.dizdar.ssiptv.update.UpdateResult

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var videoHolder: FrameLayout
    private lateinit var surfaceView: SurfaceView
    private lateinit var textureView: TextureView
    private lateinit var subtitleView: SubtitleView
    private lateinit var menuFab: ImageButton
    private lateinit var playlistStore: LocalPlaylistStore

    // Local Player OSD views
    private lateinit var localOsd: LinearLayout
    private lateinit var osdChannelTitle: TextView
    private lateinit var osdChannelGroup: TextView
    private lateinit var osdPlayerState: TextView
    private lateinit var osdBtnPrev: Button
    private lateinit var osdBtnPause: Button
    private lateinit var osdBtnList: Button
    private lateinit var osdBtnNext: Button
    private lateinit var osdBtnClose: Button

    private val bridge: ApplicationBridge
        get() = ApplicationBridge.getInstance()

    private enum class NativePlayMode { NONE, LOCAL_M3U, LIVE_TV }

    private var httpServer: LocalHttpServer? = null
    private var nativePlayMode: NativePlayMode = NativePlayMode.NONE
    private val playingLocalChannel: Boolean
        get() = nativePlayMode != NativePlayMode.NONE

    private var localChannels: List<M3uChannel> = emptyList()
    private var currentLocalIndex: Int = 0
    private var liveTvCountry: LiveTvCountry? = null
    private var liveTvChannels: List<LiveTvChannel> = emptyList()
    private var currentLiveTvIndex: Int = 0
    private var currentLiveStreamAttempt: Int = 0
    private var localPaused: Boolean = false
    private var localError: Boolean = false

    private val osdHandler = Handler(Looper.getMainLooper())
    private val hideOsdRunnable = Runnable {
        if (playingLocalChannel && !localPaused && !localError) {
            localOsd.visibility = View.GONE
        }
    }

    private val requestStoragePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            showLocalFileBrowser()
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        hideSystemUI()

        playlistStore = LocalPlaylistStore(applicationContext)
        videoHolder = findViewById(R.id.video_holder)
        surfaceView = findViewById(R.id.video_surface)
        textureView = findViewById(R.id.video_texture)
        subtitleView = findViewById(R.id.subtitle_view)
        webView = findViewById(R.id.web_view)
        menuFab = findViewById(R.id.menu_fab)

        localOsd = findViewById(R.id.local_player_osd)
        osdChannelTitle = findViewById(R.id.osd_channel_title)
        osdChannelGroup = findViewById(R.id.osd_channel_group)
        osdPlayerState = findViewById(R.id.osd_player_state)
        osdBtnPrev = findViewById(R.id.osd_btn_prev)
        osdBtnPause = findViewById(R.id.osd_btn_pause)
        osdBtnList = findViewById(R.id.osd_btn_list)
        osdBtnNext = findViewById(R.id.osd_btn_next)
        osdBtnClose = findViewById(R.id.osd_btn_close)

        setupLocalOsdControls()
        configureWebView()
        bridge.init(
            activity = this,
            webView = webView,
            surfaceView = surfaceView,
            textureView = textureView,
            subtitleView = subtitleView,
            videoHolder = videoHolder,
            onOpenLiveTv = { openLiveTv() },
            onOpenLocalPlaylist = {
                if (playlistStore.hasPlaylist()) {
                    openLocalPlaylist()
                } else {
                    launchLocalPlaylistPicker()
                }
            },
            onOpenAppMenu = { openAppMenu() },
            onOpenUpdateDialog = { UpdateDialog.show(this, lifecycleScope) },
            onOpenEdApps = { EdAppsDialog.show(this, lifecycleScope) },
            appVersionInfoProvider = {
                JSONObject().apply {
                    put("version", BuildConfig.VERSION_NAME)
                    put("edition", BuildConfig.EDITION_NAME)
                    put("hasVlc", BuildConfig.HAS_VLC)
                    put("localCount", playlistStore.getChannelCount())
                    put("lang", AppLanguage.current(this@MainActivity).code)
                }.toString()
            },
            onLocalMediaState = { playerId, state, _ ->
                if (playingLocalChannel) {
                    updateOsdState(playerId, state)
                }
            }
        )
        webView.loadUrl("file:///android_asset/index.html")
        webView.requestFocus()

        menuFab.setOnClickListener { openAppMenu() }
        val uiModeManager = getSystemService(UI_MODE_SERVICE) as? UiModeManager
        if (uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) {
            menuFab.visibility = View.GONE
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (playingLocalChannel) {
                    val wasLiveTv = nativePlayMode == NativePlayMode.LIVE_TV
                    stopLocalChannel()
                    if (wasLiveTv) openLiveTv() else openLocalPlaylist()
                    return
                }
                if (!bridge.sendBackKey()) {
                    moveTaskToBack(true)
                }
            }
        })

        checkStartupUpdates()
    }

    private fun setupLocalOsdControls() {
        osdBtnPrev.setOnClickListener { switchLocalChannel(-1) }
        osdBtnPause.setOnClickListener { toggleLocalPause() }
        osdBtnList.setOnClickListener {
            osdHandler.removeCallbacks(hideOsdRunnable)
            if (nativePlayMode == NativePlayMode.LIVE_TV) {
                openLiveTv()
            } else {
                openLocalPlaylist()
            }
        }
        osdBtnNext.setOnClickListener { switchLocalChannel(1) }
        osdBtnClose.setOnClickListener { stopLocalChannel() }

        videoHolder.setOnClickListener {
            if (playingLocalChannel) {
                if (localOsd.visibility == View.VISIBLE) {
                    localOsd.visibility = View.GONE
                } else {
                    showLocalOsd(focusNext = true)
                }
            }
        }
        videoHolder.isFocusable = false
        videoHolder.isFocusableInTouchMode = false
    }

    private fun refreshOsdLabels() {
        val isTr = AppLanguage.current(this) == AppLanguage.TR
        osdBtnPrev.text = if (isTr) "◀ Önceki" else "◀ Prev"
        osdBtnPause.text = if (localPaused) {
            if (isTr) "▶ Devam" else "▶ Resume"
        } else {
            if (isTr) "⏸ Duraklat" else "⏸ Pause"
        }
        osdBtnList.text = if (nativePlayMode == NativePlayMode.LIVE_TV) {
            if (isTr) "☰ Ülke / Kanal" else "☰ Country / Ch"
        } else {
            if (isTr) "☰ Liste" else "☰ List"
        }
        osdBtnNext.text = if (isTr) "Sonraki ▶" else "Next ▶"
        osdBtnClose.text = if (isTr) "✕ Kapat" else "✕ Close"
    }

    private fun showLocalOsd(focusNext: Boolean = false) {
        refreshOsdLabels()
        localOsd.visibility = View.VISIBLE
        if (focusNext) {
            osdBtnNext.requestFocus()
        }
        osdHandler.removeCallbacks(hideOsdRunnable)
        if (!localPaused && !localError) {
            osdHandler.postDelayed(hideOsdRunnable, 6_000L)
        }
    }

    private fun updateOsdState(playerId: String, state: Int) {
        val isTr = AppLanguage.current(this) == AppLanguage.TR
        val engineTag = if (playerId == "vlc") "LibVLC" else "ExoPlayer"
        osdPlayerState.text = when (state) {
            MediaState.STATE_CONNECTING -> {
                localError = false
                if (isTr) "Bağlanıyor... ($engineTag)" else "Connecting... ($engineTag)"
            }
            MediaState.STATE_BUFFERING -> {
                localError = false
                if (isTr) "Önbellekleniyor... ($engineTag)" else "Buffering... ($engineTag)"
            }
            MediaState.STATE_PLAYING -> {
                localPaused = false
                localError = false
                refreshOsdLabels()
                osdHandler.removeCallbacks(hideOsdRunnable)
                osdHandler.postDelayed(hideOsdRunnable, 6_000L)
                if (isTr) "Oynatılıyor ($engineTag)" else "Playing ($engineTag)"
            }
            MediaState.STATE_PAUSED -> {
                localPaused = true
                refreshOsdLabels()
                if (isTr) "Duraklatıldı" else "Paused"
            }
            MediaState.STATE_ERROR -> {
                if (nativePlayMode == NativePlayMode.LIVE_TV) {
                    val country = liveTvCountry
                    val ch = liveTvChannels.getOrNull(currentLiveTvIndex)
                    if (country != null && ch != null && currentLiveStreamAttempt + 1 < ch.streamUrls.size) {
                        playLiveTvChannel(country, liveTvChannels, currentLiveTvIndex, currentLiveStreamAttempt + 1)
                        return
                    }
                }
                localError = true
                showLocalOsd(focusNext = true)
                if (isTr) "Yayın hatası — Sonraki kanala geçin" else "Stream error — Try next channel"
            }
            MediaState.STATE_FINISHED -> if (isTr) "Yayın bitti" else "Playback ended"
            else -> ""
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun configureWebView() {
        webView.setBackgroundColor(Color.TRANSPARENT)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            allowFileAccess = true
            allowFileAccessFromFileURLs = true
            allowUniversalAccessFromFileURLs = true
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {}
        webView.addJavascriptInterface(WebInterface(applicationContext), "_ssiptv_androidTV")
    }

    private fun launchLocalPlaylistPicker() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            requestStoragePermission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        } else {
            showLocalFileBrowser()
        }
    }

    private fun showLocalFileBrowser() {
        LocalFileBrowserDialog.show(
            context = this,
            scope = lifecycleScope,
            store = playlistStore,
            onPlaylistLoaded = { count -> handlePlaylistLoaded(count) }
        )
    }

    private fun handlePlaylistLoaded(count: Int) {
        val isTr = AppLanguage.current(this) == AppLanguage.TR
        if (count > 0) {
            val msg = if (isTr) {
                "$count kanal yüklendi (${playlistStore.getPlaylistName()})"
            } else {
                "Loaded $count channels (${playlistStore.getPlaylistName()})"
            }
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            webView.evaluateJavascript("window._dizdarRefreshInfo && window._dizdarRefreshInfo();", null)
            openLocalPlaylist()
        } else {
            val msg = if (isTr) "Geçerli M3U kanalı bulunamadı." else "No valid M3U channels found."
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }
    }

    private fun openAppMenu() {
        AppMenuDialog.show(
            context = this,
            scope = lifecycleScope,
            playlistStore = playlistStore,
            onOpenLiveTv = { openLiveTv() },
            onPickLocalPlaylist = { launchLocalPlaylistPicker() },
            onOpenLocalPlaylist = { openLocalPlaylist() },
            onReloadUi = {
                if (playingLocalChannel) stopLocalChannel()
                bridge.restart()
            },
            onClearCache = { bridge.clearCache() }
        )
    }

    private fun openLocalPlaylist() {
        LocalPlaylistDialog.show(
            context = this,
            scope = lifecycleScope,
            store = playlistStore,
            selectedIndex = currentLocalIndex,
            onPlayChannel = { channels, index -> playLocalChannel(channels, index) },
            onChangePlaylist = { launchLocalPlaylistPicker() },
            onClearPlaylist = {
                if (playingLocalChannel) stopLocalChannel()
                localChannels = emptyList()
                currentLocalIndex = 0
                webView.evaluateJavascript("window._dizdarRefreshInfo && window._dizdarRefreshInfo();", null)
                val isTr = AppLanguage.current(this) == AppLanguage.TR
                Toast.makeText(
                    this,
                    if (isTr) "Yerel liste temizlendi." else "Local playlist cleared.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    private fun openLiveTv() {
        val initialCode = liveTvCountry?.code ?: FamelackRepository.getLastCountryCode(this)
        LiveTvDialog.show(
            context = this,
            scope = lifecycleScope,
            initialCountryCode = initialCode,
            selectedChannelIndex = currentLiveTvIndex,
            onPlayChannel = { country, channels, index ->
                playLiveTvChannel(country, channels, index, streamAttempt = 0)
            }
        )
    }

    private fun playLiveTvChannel(
        country: LiveTvCountry,
        channels: List<LiveTvChannel>,
        index: Int,
        streamAttempt: Int = 0
    ) {
        if (channels.isEmpty()) return
        val safeIdx = index.coerceIn(0, channels.lastIndex)
        val channel = channels[safeIdx]
        val url = channel.streamUrls.getOrNull(streamAttempt) ?: return

        liveTvCountry = country
        liveTvChannels = channels
        currentLiveTvIndex = safeIdx
        currentLiveStreamAttempt = streamAttempt
        nativePlayMode = NativePlayMode.LIVE_TV
        localPaused = false
        localError = false

        webView.visibility = View.GONE
        bridge.mediaController?.setSurfaceSize(0, 0, 0, 0)
        val localOpts = JSONObject().apply {
            put("playerSettings", JSONObject().put("target", "texture"))
        }
        bridge.mediaController?.play(url, localOpts)

        osdChannelTitle.text = "${safeIdx + 1}/${channels.size} • ${channel.name}"
        val sourceSuffix = if (streamAttempt > 0) " (${streamAttempt + 1}/${channel.streamUrls.size})" else ""
        osdChannelGroup.text = "${country.code} • ${country.name}$sourceSuffix"
        osdPlayerState.text = if (AppLanguage.current(this) == AppLanguage.TR) "Bağlanıyor..." else "Connecting..."
        showLocalOsd(focusNext = true)
    }

    private fun playLocalChannel(channels: List<M3uChannel>, index: Int) {
        if (channels.isEmpty()) return
        val safeIdx = index.coerceIn(0, channels.lastIndex)
        val channel = channels[safeIdx]
        localChannels = channels
        currentLocalIndex = safeIdx
        nativePlayMode = NativePlayMode.LOCAL_M3U
        localPaused = false
        localError = false

        webView.visibility = View.GONE
        bridge.mediaController?.setSurfaceSize(0, 0, 0, 0)
        val localOpts = JSONObject().apply {
            put("playerSettings", JSONObject().put("target", "texture"))
        }
        bridge.mediaController?.play(channel.url, localOpts)

        osdChannelTitle.text = "${safeIdx + 1}/${channels.size} • ${channel.name}"
        osdChannelGroup.text = channel.group.ifBlank { playlistStore.getPlaylistName() }
        osdPlayerState.text = if (AppLanguage.current(this) == AppLanguage.TR) "Bağlanıyor..." else "Connecting..."
        showLocalOsd(focusNext = true)
    }

    private fun switchLocalChannel(delta: Int) {
        if (nativePlayMode == NativePlayMode.LIVE_TV) {
            val country = liveTvCountry ?: return
            if (liveTvChannels.isEmpty()) return
            val size = liveTvChannels.size
            val nextIdx = ((currentLiveTvIndex + delta) % size + size) % size
            playLiveTvChannel(country, liveTvChannels, nextIdx, streamAttempt = 0)
            return
        }
        if (localChannels.isEmpty()) return
        val size = localChannels.size
        val nextIdx = ((currentLocalIndex + delta) % size + size) % size
        playLocalChannel(localChannels, nextIdx)
    }

    private fun toggleLocalPause() {
        if (!playingLocalChannel) return
        if (localPaused) {
            bridge.mediaController?.resume()
            localPaused = false
        } else {
            bridge.mediaController?.pause()
            localPaused = true
        }
        showLocalOsd(focusNext = false)
    }

    private fun stopLocalChannel() {
        osdHandler.removeCallbacks(hideOsdRunnable)
        nativePlayMode = NativePlayMode.NONE
        localPaused = false
        localError = false
        localOsd.visibility = View.GONE
        bridge.mediaController?.stop()
        webView.visibility = View.VISIBLE
        webView.requestFocus()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (playingLocalChannel &&
            event.action == KeyEvent.ACTION_DOWN &&
            localOsd.visibility == View.VISIBLE &&
            !localPaused &&
            !localError
        ) {
            osdHandler.removeCallbacks(hideOsdRunnable)
            osdHandler.postDelayed(hideOsdRunnable, 6_000L)
        }
        return super.dispatchKeyEvent(event)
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
        if (playingLocalChannel) {
            when (keyCode) {
                KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_PAGE_UP -> {
                    switchLocalChannel(1)
                    return true
                }
                KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> {
                    switchLocalChannel(-1)
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    toggleLocalPause()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (localOsd.visibility != View.VISIBLE) {
                        switchLocalChannel(1)
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (localOsd.visibility != View.VISIBLE) {
                        switchLocalChannel(-1)
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    if (localOsd.visibility != View.VISIBLE) {
                        showLocalOsd(focusNext = true)
                        return true
                    }
                }
            }
        }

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
            httpServer = LocalHttpServer(
                port = 8977,
                localM3uProvider = { playlistStore.readPlaylistText().ifBlank { null } },
                onMessage = { payload -> bridge.onServiceMessage(payload) }
            ).also { it.start() }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemUI()
        bridge.suspend(false)
        if (!playingLocalChannel) {
            webView.requestFocus()
        }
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
        osdHandler.removeCallbacks(hideOsdRunnable)
        AppMenuDialog.dismissIfShowing()
        UpdateDialog.dismissIfShowing()
        EdAppsDialog.dismissIfShowing()
        LiveTvDialog.dismissIfShowing()
        LocalPlaylistDialog.dismissIfShowing()
        LocalFileBrowserDialog.dismissIfShowing()
        httpServer?.stop()
        httpServer = null
        bridge.destroy()
        webView.destroy()
        super.onDestroy()
    }
}
