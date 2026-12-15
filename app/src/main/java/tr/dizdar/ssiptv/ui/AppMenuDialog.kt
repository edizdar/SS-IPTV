package tr.dizdar.ssiptv.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import tr.dizdar.ssiptv.BuildConfig
import tr.dizdar.ssiptv.R
import tr.dizdar.ssiptv.player.EngineMode
import tr.dizdar.ssiptv.player.MediaController
import tr.dizdar.ssiptv.playlist.LocalPlaylistStore
import tr.dizdar.ssiptv.update.UpdateChecker
import tr.dizdar.ssiptv.update.UpdateResult

/**
 * Responsive, TV D-pad + touch friendly settings & about dialog.
 * Does not alter SS IPTV's own multi-language web interface.
 */
object AppMenuDialog {
    private var activeDialog: AlertDialog? = null

    fun dismissIfShowing() {
        runCatching { activeDialog?.dismiss() }
        activeDialog = null
    }

    fun show(
        context: Context,
        scope: CoroutineScope,
        playlistStore: LocalPlaylistStore,
        onOpenLiveTv: () -> Unit = {},
        onPickLocalPlaylist: () -> Unit,
        onOpenLocalPlaylist: () -> Unit,
        onReloadUi: () -> Unit,
        onClearCache: () -> Unit,
        focusKey: String? = null
    ) {
        dismissIfShowing()
        val currentLang = AppLanguage.current(context)
        val isTr = currentLang == AppLanguage.TR
        val pad = (18 * context.resources.displayMetrics.density).toInt()
        val gap = (10 * context.resources.displayMetrics.density).toInt()
        val focusTargets = HashMap<String, View>()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        // Header with Logo + Title + Version
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val iconSize = (48 * context.resources.displayMetrics.density).toInt()
        val logo = ImageView(context).apply {
            setImageResource(R.mipmap.ic_launcher)
            layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                marginEnd = gap
            }
        }
        val titleCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        titleCol.addView(TextView(context).apply {
            text = "SS IPTV ${BuildConfig.EDITION_NAME}  v${BuildConfig.VERSION_NAME}"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F8FAFC"))
        })
        titleCol.addView(TextView(context).apply {
            text = if (isTr) {
                "Geliştirici: Erol Dizdar • https://www.eroldizdar.tr"
            } else {
                "Developer: Erol Dizdar • https://www.eroldizdar.tr"
            }
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
        })
        header.addView(logo)
        header.addView(titleCol)
        root.addView(header)

        // Language switcher (strictly TR / EN)
        root.addView(sectionLabel(context, if (isTr) "Menü Dili" else "Menu Language", gap))
        val langRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        var dialogRef: AlertDialog? = null
        for (lang in AppLanguage.entries) {
            val active = lang == currentLang
            val key = "lang_${lang.code}"
            val label = if (active) "✓ ${lang.code}" else lang.code
            val btn = styledButton(context, label, active).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = gap / 2
                }
                setOnClickListener {
                    AppLanguage.save(context, lang)
                    dialogRef?.dismiss()
                    show(
                        context,
                        scope,
                        playlistStore,
                        onOpenLiveTv,
                        onPickLocalPlaylist,
                        onOpenLocalPlaylist,
                        onReloadUi,
                        onClearCache,
                        focusKey = key
                    )
                }
            }
            focusTargets[key] = btn
            langRow.addView(btn)
        }
        root.addView(langRow)

        // Player engine selector
        root.addView(sectionLabel(context, if (isTr) "Oynatıcı Motoru" else "Player Engine", gap))
        if (BuildConfig.HAS_VLC) {
            root.addView(TextView(context).apply {
                text = if (isTr) {
                    "Oto mod en hızlı motoru otomatik seçer; sorunlu yayınlarda LibVLC'ye geçer."
                } else {
                    "Auto mode picks the fastest engine and switches to LibVLC on legacy codecs."
                }
                textSize = 11f
                setTextColor(Color.parseColor("#94A3B8"))
                setPadding(0, 0, 0, gap / 3)
            })
            val currentMode = MediaController.getSavedEngineMode(context)
            val engineLabels = listOf(
                EngineMode.AUTO_HYBRID to if (isTr) "Oto (ExoPlayer → LibVLC)" else "Auto (ExoPlayer → LibVLC)",
                EngineMode.EXO_ONLY to "Media3 ExoPlayer",
                EngineMode.VLC_ONLY to "LibVLC"
            )
            for ((mode, rawLabel) in engineLabels) {
                val active = mode == currentMode
                val key = "engine_${mode.prefValue}"
                val label = if (active) "✓ $rawLabel" else rawLabel
                val btn = styledButton(context, label, active).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = gap / 2 }
                    setOnClickListener {
                        MediaController.saveEngineMode(context, mode)
                        dialogRef?.dismiss()
                        show(
                            context,
                            scope,
                            playlistStore,
                            onOpenLiveTv,
                            onPickLocalPlaylist,
                            onOpenLocalPlaylist,
                            onReloadUi,
                            onClearCache,
                            focusKey = key
                        )
                    }
                }
                focusTargets[key] = btn
                root.addView(btn)
            }
        } else {
            root.addView(TextView(context).apply {
                text = "✓ Media3 ExoPlayer (Lite)"
                textSize = 13f
                setTextColor(Color.parseColor("#CBD5E1"))
                setPadding(0, gap / 4, 0, gap / 2)
            })
        }

        // World Live TV (Famelack)
        root.addView(sectionLabel(context, if (isTr) "Dünya TV Kanalları" else "World Live TV", gap))
        val liveTvBtn = styledButton(
            context,
            if (isTr) "Canlı TV İzle (Ülke & Kanal)" else "Watch Live TV (Country & Channel)",
            false
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = gap / 2 }
            setOnClickListener {
                dialogRef?.dismiss()
                onOpenLiveTv()
            }
        }
        focusTargets["live_tv"] = liveTvBtn
        root.addView(liveTvBtn)

        // Local IPTV Playlist section
        root.addView(sectionLabel(context, if (isTr) "Yerel IPTV Listesi (.m3u)" else "Local IPTV Playlist (.m3u)", gap))
        val pickPlaylistBtn = styledButton(
            context,
            if (isTr) "Yerel M3U Listesi Seç" else "Select Local M3U Playlist",
            false
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = gap / 2 }
            setOnClickListener {
                dialogRef?.dismiss()
                onPickLocalPlaylist()
            }
        }
        focusTargets["pick_m3u"] = pickPlaylistBtn
        root.addView(pickPlaylistBtn)

        if (playlistStore.hasPlaylist()) {
            val count = playlistStore.getChannelCount()
            val openPlaylistBtn = styledButton(
                context,
                if (isTr) "Yerel IPTV Listesini Aç ($count kanal)" else "Open Local IPTV List ($count channels)",
                true
            ).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = gap / 2 }
                setOnClickListener {
                    dialogRef?.dismiss()
                    onOpenLocalPlaylist()
                }
            }
            root.addView(openPlaylistBtn)
        }

        // Actions
        root.addView(sectionLabel(context, if (isTr) "Araçlar" else "Tools", gap))

        val toolsStatusText = TextView(context).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, gap / 4, 0, gap / 4)
        }

        val reloadBtn = styledButton(
            context,
            if (isTr) "Arayüzü Yenile" else "Reload Interface",
            false
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = gap / 2 }
            setOnClickListener {
                dialogRef?.dismiss()
                onReloadUi()
            }
        }
        root.addView(reloadBtn)

        val clearCacheBtn = styledButton(
            context,
            if (isTr) "Önbelleği Temizle" else "Clear Cache",
            false
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = gap / 2 }
            setOnClickListener {
                onClearCache()
                toolsStatusText.text = if (isTr) "Önbellek temizlendi." else "Cache cleared."
            }
        }
        root.addView(clearCacheBtn)
        root.addView(toolsStatusText)

        // Update section (at bottom)
        root.addView(sectionLabel(context, if (isTr) "Güncelleme" else "Update", gap))
        root.addView(TextView(context).apply {
            text = if (isTr) {
                "Mevcut sürüm: v${BuildConfig.VERSION_NAME} (${BuildConfig.EDITION_NAME})"
            } else {
                "Current version: v${BuildConfig.VERSION_NAME} (${BuildConfig.EDITION_NAME})"
            }
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 0, 0, gap / 4)
        })

        val updateStatusText = TextView(context).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, gap / 3, 0, gap / 3)
        }

        val checkUpdateBtn = styledButton(
            context,
            if (isTr) "Güncellemeleri Kontrol Et" else "Check for Updates",
            false
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = gap / 2 }
            var downloadingUpdate = false
            setOnClickListener {
                if (downloadingUpdate) return@setOnClickListener
                updateStatusText.text = if (isTr) "Kontrol ediliyor..." else "Checking..."
                scope.launch(Dispatchers.Main) {
                    val res = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                    if (dialogRef?.isShowing != true) return@launch
                    when (res) {
                        is UpdateResult.UpdateAvailable -> {
                            updateStatusText.text = if (isTr) {
                                "Yeni sürüm mevcut: ${res.version}\n${res.notes}"
                            } else {
                                "New version available: ${res.version}\n${res.notes}"
                            }
                            text = if (isTr) "İndir ve Kur (${res.version})" else "Download & Install (${res.version})"
                            setOnClickListener {
                                if (downloadingUpdate) return@setOnClickListener
                                if (res.downloadUrl.endsWith(".apk", ignoreCase = true)) {
                                    downloadingUpdate = true
                                    updateStatusText.text = if (isTr) "İndiriliyor... %0" else "Downloading... 0%"
                                    scope.launch(Dispatchers.Main) {
                                        val dlRes = UpdateChecker.downloadAndInstallApk(
                                            context = context,
                                            apkUrl = res.downloadUrl,
                                            fileName = "SS-IPTV-${BuildConfig.EDITION_NAME}-${res.version}.apk",
                                            onProgress = { pct ->
                                                if (dialogRef?.isShowing == true) {
                                                    updateStatusText.text = if (isTr) {
                                                        "İndiriliyor... %$pct"
                                                    } else {
                                                        "Downloading... $pct%"
                                                    }
                                                }
                                            }
                                        )
                                        downloadingUpdate = false
                                        if (dialogRef?.isShowing != true) return@launch
                                        dlRes.onSuccess {
                                            updateStatusText.text = if (isTr) {
                                                "Kurulum ekranı açıldı."
                                            } else {
                                                "Installer opened."
                                            }
                                        }.onFailure { err ->
                                            val opened = runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(res.downloadUrl))
                                                )
                                            }.isSuccess
                                            if (!opened) {
                                                updateStatusText.text = if (isTr) {
                                                    "İndirme hatası (${err.message ?: "hata"})."
                                                } else {
                                                    "Download failed (${err.message ?: "error"})."
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    val opened = runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(res.downloadUrl))
                                        )
                                    }.isSuccess
                                    if (!opened) {
                                        updateStatusText.text = res.downloadUrl
                                    }
                                }
                            }
                        }
                        is UpdateResult.UpToDate -> {
                            updateStatusText.text = if (isTr) {
                                "Uygulama güncel (v${res.currentVersion})."
                            } else {
                                "App is up to date (v${res.currentVersion})."
                            }
                        }
                        UpdateResult.Unavailable -> {
                            updateStatusText.text = if (isTr) {
                                "Güncelleme sunucusuna ulaşılamadı."
                            } else {
                                "Update server unreachable."
                            }
                        }
                    }
                }
            }
        }
        root.addView(checkUpdateBtn)
        root.addView(updateStatusText)

        // ED Apps section (below Update)
        root.addView(sectionLabel(context, if (isTr) "ED Uygulamaları" else "ED Apps", gap))
        val edAppsBtn = styledButton(
            context,
            if (isTr) "ED Uygulamaları (GitHub)" else "ED Apps (GitHub)",
            false
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = gap / 2 }
            setOnClickListener {
                dialogRef?.dismiss()
                EdAppsDialog.show(context, scope)
            }
        }
        focusTargets["ed_apps"] = edAppsBtn
        root.addView(edAppsBtn)

        val scroll = ScrollView(context).apply {
            isFocusable = false
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
            addView(root)
        }
        dialogRef = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(scroll)
            .setNegativeButton(if (isTr) "Kapat" else "Close", null)
            .create()
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            if (activeDialog === dialogRef) activeDialog = null
        }
        dialogRef.setOnShowListener {
            val target = focusKey?.let { focusTargets[it] }
                ?: focusTargets["engine_${MediaController.getSavedEngineMode(context).prefValue}"]
                ?: focusTargets["lang_${currentLang.code}"]
            target?.requestFocus()
        }
        dialogRef.show()
    }

    private fun sectionLabel(context: Context, label: String, gap: Int): TextView =
        TextView(context).apply {
            text = label
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(0, gap, 0, gap / 3)
        }

    private fun styledButton(context: Context, label: String, selected: Boolean): Button =
        Button(context).apply {
            text = label
            isAllCaps = false
            isFocusable = true
            isFocusableInTouchMode = false
            setTextColor(Color.WHITE)
            setBackgroundResource(
                if (selected) R.drawable.menu_btn_selected_bg else R.drawable.menu_btn_bg
            )
        }
}
