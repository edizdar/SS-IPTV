package tr.dizdar.ssiptv.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import kotlinx.coroutines.CoroutineScope
import tr.dizdar.ssiptv.BuildConfig
import tr.dizdar.ssiptv.R
import tr.dizdar.ssiptv.player.EngineMode
import tr.dizdar.ssiptv.player.MediaController
import tr.dizdar.ssiptv.playlist.LocalPlaylistStore

/**
 * Decluttered, matte-charcoal TV D-pad + touch friendly menu dialog.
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
        onLanguageChanged: () -> Unit = {},
        focusKey: String? = null
    ) {
        dismissIfShowing()
        val currentLang = AppLanguage.current(context)
        val isTr = currentLang == AppLanguage.TR
        val gap = TvUiTheme.dp(context, 8)
        val focusTargets = HashMap<String, View>()

        val root = TvUiTheme.createDialogRoot(context, padDp = 16)

        // Header with Logo + Title + Version pill
        val logoSize = TvUiTheme.dp(context, 34)
        val logo = ImageView(context).apply {
            setImageResource(R.mipmap.ic_launcher)
            layoutParams = LinearLayout.LayoutParams(logoSize, logoSize).apply {
                marginEnd = TvUiTheme.dp(context, 10)
            }
        }
        root.addView(
            TvUiTheme.createHeader(
                context = context,
                title = "SS IPTV",
                subtitle = "Erol Dizdar • eroldizdar.tr",
                badge = "${BuildConfig.EDITION_NAME} v${BuildConfig.VERSION_NAME}",
                leading = logo
            )
        )

        var dialogRef: AlertDialog? = null

        // Quick Actions (2-column row)
        root.addView(TvUiTheme.createSectionLabel(context, if (isTr) "Hızlı Erişim" else "Quick Access", topMarginDp = 10))
        val quickRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }

        val liveTvBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "Canlı TV" else "Live TV",
            selected = false,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 38), 1f).apply {
                marginEnd = gap
            }
            setOnClickListener {
                dialogRef?.dismiss()
                onOpenLiveTv()
            }
        }
        focusTargets["live_tv"] = liveTvBtn

        val hasLocal = playlistStore.hasPlaylist()
        val localCount = playlistStore.getChannelCount()
        val localLabel = if (hasLocal) {
            if (isTr) "Yerel Liste ($localCount)" else "Local List ($localCount)"
        } else {
            if (isTr) "M3U Liste Ekle" else "Add M3U List"
        }
        val localBtn = TvUiTheme.createActionButton(
            context,
            localLabel,
            selected = hasLocal,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 38), 1f)
            setOnClickListener {
                dialogRef?.dismiss()
                if (hasLocal) onOpenLocalPlaylist() else onPickLocalPlaylist()
            }
        }
        focusTargets["local_list"] = localBtn

        quickRow.addView(liveTvBtn)
        quickRow.addView(localBtn)
        root.addView(quickRow)

        if (hasLocal) {
            val changeLocalBtn = TvUiTheme.createActionButton(
                context,
                if (isTr) "Başka M3U dosyası veya URL seç" else "Select another M3U file or URL",
                selected = false,
                compact = true
            ).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    TvUiTheme.dp(context, 34)
                ).apply { topMargin = TvUiTheme.dp(context, 6) }
                setOnClickListener {
                    dialogRef?.dismiss()
                    onPickLocalPlaylist()
                }
            }
            root.addView(changeLocalBtn)
        }

        // Language switcher (strictly TR / EN)
        root.addView(TvUiTheme.createSectionLabel(context, if (isTr) "Menü Dili" else "Menu Language", topMarginDp = 10))
        val langRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        AppLanguage.entries.forEachIndexed { idx, lang ->
            val active = lang == currentLang
            val key = "lang_${lang.code}"
            val btn = TvUiTheme.createActionButton(context, lang.code, selected = active, compact = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 34), 1f).apply {
                    if (idx < AppLanguage.entries.lastIndex) marginEnd = gap
                }
                setOnClickListener {
                    AppLanguage.save(context, lang)
                    onLanguageChanged()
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
                        onLanguageChanged,
                        focusKey = key
                    )
                }
            }
            focusTargets[key] = btn
            langRow.addView(btn)
        }
        root.addView(langRow)

        // Player Engine selector (compact horizontal segmented bar)
        root.addView(TvUiTheme.createSectionLabel(context, if (isTr) "Oynatıcı Motoru" else "Player Engine", topMarginDp = 10))
        if (BuildConfig.HAS_VLC) {
            val currentMode = MediaController.getSavedEngineMode(context)
            val engineRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            val engineItems = listOf(
                EngineMode.AUTO_HYBRID to (if (isTr) "Oto" else "Auto"),
                EngineMode.EXO_ONLY to "ExoPlayer",
                EngineMode.VLC_ONLY to "LibVLC"
            )
            engineItems.forEachIndexed { idx, (mode, label) ->
                val active = mode == currentMode
                val key = "engine_${mode.prefValue}"
                val btn = TvUiTheme.createActionButton(context, label, selected = active, compact = true).apply {
                    layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 34), 1f).apply {
                        if (idx < engineItems.lastIndex) marginEnd = gap
                    }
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
                            onLanguageChanged,
                            focusKey = key
                        )
                    }
                }
                focusTargets[key] = btn
                engineRow.addView(btn)
            }
            root.addView(engineRow)
            root.addView(TextView(context).apply {
                text = if (isTr) {
                    "Oto mod sorunlu yayınlarda otomatik LibVLC'ye geçer."
                } else {
                    "Auto mode switches to LibVLC automatically on stream errors."
                }
                textSize = 11.5f
                setTextColor(TvUiTheme.TEXT_MUTED)
                setPadding(TvUiTheme.dp(context, 2), TvUiTheme.dp(context, 4), 0, 0)
            })
        } else {
            root.addView(TvUiTheme.createBadge(context, "Media3 ExoPlayer (Lite)", active = true).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            })
        }

        // System & Apps (2 clean rows)
        root.addView(TvUiTheme.createSectionLabel(context, if (isTr) "Sistem" else "System", topMarginDp = 10))
        val toolsStatusText = TextView(context).apply {
            textSize = 11.5f
            setTextColor(TvUiTheme.ACCENT_TEAL)
            visibility = View.GONE
            setPadding(TvUiTheme.dp(context, 2), TvUiTheme.dp(context, 4), 0, 0)
        }

        val row1 = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val updateBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "Güncelleme Kontrolü" else "Check Updates",
            selected = false,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 34), 1f).apply { marginEnd = gap }
            setOnClickListener {
                dialogRef?.dismiss()
                UpdateDialog.show(context, scope)
            }
        }
        val edAppsBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "ED Uygulamaları" else "ED Apps",
            selected = false,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 34), 1f)
            setOnClickListener {
                dialogRef?.dismiss()
                EdAppsDialog.show(context, scope)
            }
        }
        row1.addView(updateBtn)
        row1.addView(edAppsBtn)
        root.addView(row1)

        val row2 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = TvUiTheme.dp(context, 6) }
        }
        val reloadBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "Arayüzü Yenile" else "Reload UI",
            selected = false,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 34), 1f).apply { marginEnd = gap }
            setOnClickListener {
                dialogRef?.dismiss()
                onReloadUi()
            }
        }
        val clearCacheBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "Önbelleği Temizle" else "Clear Cache",
            selected = false,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 34), 1f)
            setOnClickListener {
                onClearCache()
                toolsStatusText.text = if (isTr) "Önbellek temizlendi." else "Cache cleared."
                toolsStatusText.visibility = View.VISIBLE
            }
        }
        row2.addView(reloadBtn)
        row2.addView(clearCacheBtn)
        root.addView(row2)
        root.addView(toolsStatusText)

        root.addView(
            TvUiTheme.createFooterRow(
                context = context,
                hint = "github.com/edizdar/SS-IPTV",
                buttons = listOf((if (isTr) "Kapat" else "Close") to { dialogRef?.dismiss() })
            )
        )

        val scroll = ScrollView(context).apply {
            isFocusable = false
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
            addView(root)
        }
        dialogRef = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(scroll)
            .create()
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            if (activeDialog === dialogRef) activeDialog = null
        }
        dialogRef.setOnShowListener {
            val target = focusKey?.let { focusTargets[it] } ?: focusTargets["live_tv"]
            target?.requestFocus()
        }
        dialogRef.show()
        TvUiTheme.applyDialogWidth(dialogRef, context, wide = false)
    }
}
