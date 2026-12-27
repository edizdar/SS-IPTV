package tr.dizdar.ssiptv.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import tr.dizdar.ssiptv.R
import tr.dizdar.ssiptv.update.GitHubApkApp
import tr.dizdar.ssiptv.update.UpdateChecker
import java.util.Locale

/**
 * TV D-pad & touch friendly dialog listing APK releases from github.com/edizdar
 * with persistent caching, download progress bar, and direct Android installation.
 */
object EdAppsDialog {
    private var activeDialog: AlertDialog? = null

    fun dismissIfShowing() {
        runCatching { activeDialog?.dismiss() }
        activeDialog = null
    }

    fun show(
        context: Context,
        scope: CoroutineScope
    ) {
        dismissIfShowing()
        val isTr = AppLanguage.current(context) == AppLanguage.TR
        val panelPad = TvUiTheme.dp(context, 8)

        val root = TvUiTheme.createDialogRoot(context, padDp = 18)
        root.addView(
            TvUiTheme.createHeader(
                context = context,
                title = if (isTr) "ED Uygulamaları" else "ED Apps",
                subtitle = if (isTr) "github.com/edizdar üzerindeki Android uygulamaları" else "Android releases on github.com/edizdar",
                badge = "GitHub"
            )
        )

        val statusView = TextView(context).apply {
            text = if (isTr) "Uygulamalar yükleniyor..." else "Loading apps..."
            textSize = 12.5f
            setTextColor(TvUiTheme.TEXT_SECONDARY)
            setPadding(0, TvUiTheme.dp(context, 10), 0, TvUiTheme.dp(context, 8))
        }
        root.addView(statusView)

        val progressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            progressTintList = ColorStateList.valueOf(TvUiTheme.ACCENT_TEAL_SOLID)
            progressBackgroundTintList = ColorStateList.valueOf(TvUiTheme.BADGE_BG)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                TvUiTheme.dp(context, 6)
            ).apply { bottomMargin = TvUiTheme.dp(context, 8) }
        }
        root.addView(progressBar)

        val listHeight = (context.resources.displayMetrics.heightPixels * 0.50)
            .toInt()
            .coerceAtLeast(TvUiTheme.dp(context, 220))

        val listPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.panel_inset_bg)
            setPadding(panelPad, panelPad, panelPad, panelPad)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                listHeight
            )
        }

        val listView = ListView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            divider = null
            dividerHeight = TvUiTheme.dp(context, 2)
            visibility = View.GONE
            isFocusable = true
            choiceMode = ListView.CHOICE_MODE_SINGLE
            isDrawSelectorOnTop = false
            selector = ContextCompat.getDrawable(context, R.drawable.list_item_selector)
            cacheColorHint = Color.TRANSPARENT
        }
        listPanel.addView(listView)
        root.addView(listPanel)

        var apps: List<GitHubApkApp> = emptyList()
        var downloading = false
        var dialogRef: AlertDialog? = null

        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = apps.size
            override fun getItem(position: Int): GitHubApkApp = apps[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val app = apps[position]
                val sizeMb = if (app.sizeBytes > 0L) {
                    String.format(Locale.US, " • %.1f MB", app.sizeBytes / (1024.0 * 1024.0))
                } else {
                    ""
                }
                return TvUiTheme.createOrBindRowView(
                    context = context,
                    convertView = convertView,
                    title = app.displayName,
                    subtitle = app.description.ifBlank { null },
                    badge = "${app.versionTag}$sizeMb",
                    isActive = false
                )
            }
        }
        listView.adapter = adapter

        fun loadApps(forceRefresh: Boolean) {
            progressBar.visibility = View.GONE
            listView.visibility = View.GONE
            statusView.text = if (isTr) "Uygulamalar yükleniyor..." else "Loading apps..."
            scope.launch {
                val res = UpdateChecker.fetchDeveloperApkApps(
                    username = "edizdar",
                    isEnglish = !isTr,
                    forceRefresh = forceRefresh,
                    context = context
                )
                if (dialogRef?.isShowing != true) return@launch
                res.onSuccess { list ->
                    apps = list
                    adapter.notifyDataSetChanged()
                    if (list.isEmpty()) {
                        statusView.text = if (isTr) {
                            "GitHub'da indirilebilir APK bulunamadı."
                        } else {
                            "No downloadable APKs found on GitHub."
                        }
                        return@onSuccess
                    }
                    statusView.text = if (isTr) {
                        "${list.size} uygulama bulundu — indirip kurmak için seçin"
                    } else {
                        "${list.size} apps found — select one to download & install"
                    }
                    listView.visibility = View.VISIBLE
                    listView.post {
                        listView.setSelection(0)
                        listView.setItemChecked(0, true)
                        listView.requestFocus()
                    }
                }.onFailure { err ->
                    statusView.text = err.message ?: if (isTr) {
                        "GitHub'a erişilemedi."
                    } else {
                        "Unable to reach GitHub."
                    }
                }
            }
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            if (downloading || position !in apps.indices) return@setOnItemClickListener
            val picked = apps[position]
            downloading = true
            progressBar.progress = 0
            progressBar.visibility = View.VISIBLE
            statusView.text = if (isTr) {
                "${picked.displayName} indiriliyor... %0"
            } else {
                "Downloading ${picked.displayName}... 0%"
            }
            scope.launch {
                val dlRes = UpdateChecker.downloadAndInstallApk(
                    context = context,
                    apkUrl = picked.apkUrl,
                    fileName = picked.apkName,
                    onProgress = { pct ->
                        if (dialogRef?.isShowing == true) {
                            progressBar.progress = pct
                            statusView.text = if (isTr) {
                                "${picked.displayName} indiriliyor... %$pct"
                            } else {
                                "Downloading ${picked.displayName}... $pct%"
                            }
                        }
                    }
                )
                downloading = false
                if (dialogRef?.isShowing != true) return@launch
                dlRes.onSuccess {
                    progressBar.progress = 100
                    statusView.text = if (isTr) {
                        "${picked.displayName} kurulum ekranı açıldı."
                    } else {
                        "Installer opened for ${picked.displayName}."
                    }
                }.onFailure { err ->
                    progressBar.visibility = View.GONE
                    val msg = if (isTr) {
                        "İndirme başarısız (${err.message ?: "hata"})."
                    } else {
                        "Download failed (${err.message ?: "error"})."
                    }
                    statusView.text = msg
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            }
        }

        root.addView(
            TvUiTheme.createFooterRow(
                context = context,
                hint = if (isTr) "OK: İndir ve Kur" else "OK: Download & Install",
                buttons = listOf(
                    (if (isTr) "Yenile" else "Refresh") to { if (!downloading) loadApps(forceRefresh = true) },
                    (if (isTr) "Kapat" else "Close") to { dialogRef?.dismiss() }
                )
            )
        )

        dialogRef = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(root)
            .create()
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            if (activeDialog === dialogRef) activeDialog = null
        }
        dialogRef.show()
        TvUiTheme.applyDialogWidth(dialogRef, context, wide = true)
        loadApps(forceRefresh = false)
    }
}
