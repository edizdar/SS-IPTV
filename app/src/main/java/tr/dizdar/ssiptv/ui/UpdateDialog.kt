package tr.dizdar.ssiptv.ui

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import tr.dizdar.ssiptv.BuildConfig
import tr.dizdar.ssiptv.R
import tr.dizdar.ssiptv.update.UpdateChecker
import tr.dizdar.ssiptv.update.UpdateResult

/**
 * Clean TV D-pad & touch friendly dialog for checking, downloading,
 * and installing SS IPTV updates directly from GitHub Releases.
 */
object UpdateDialog {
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
        val gap = TvUiTheme.dp(context, 10)

        val root = TvUiTheme.createDialogRoot(context, padDp = 20)
        root.addView(
            TvUiTheme.createHeader(
                context = context,
                title = if (isTr) "Uygulama Güncelleme" else "App Update",
                subtitle = if (isTr) "Mevcut sürüm kontrolü" else "Check for newer releases",
                badge = "${BuildConfig.EDITION_NAME} v${BuildConfig.VERSION_NAME}"
            )
        )

        val statusView = TextView(context).apply {
            text = if (isTr) "Yeni sürüm kontrol ediliyor..." else "Checking for updates..."
            textSize = 14f
            setTextColor(TvUiTheme.TEXT_PRIMARY)
            setPadding(0, TvUiTheme.dp(context, 14), 0, gap)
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
                TvUiTheme.dp(context, 8)
            ).apply { bottomMargin = gap }
        }
        root.addView(progressBar)

        val actionBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "Kontrol ediliyor..." else "Checking...",
            selected = false
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = TvUiTheme.dp(context, 4) }
        }
        root.addView(actionBtn)

        var downloading = false
        var dialogRef: AlertDialog? = null

        fun runCheck() {
            if (downloading) return
            progressBar.visibility = View.GONE
            statusView.text = if (isTr) "Yeni sürüm kontrol ediliyor..." else "Checking for updates..."
            actionBtn.text = if (isTr) "Kontrol ediliyor..." else "Checking..."
            actionBtn.setBackgroundResource(R.drawable.menu_btn_bg)
            actionBtn.setOnClickListener(null)

            scope.launch(Dispatchers.Main) {
                val res = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                if (dialogRef?.isShowing != true) return@launch
                when (res) {
                    is UpdateResult.UpdateAvailable -> {
                        statusView.text = if (isTr) {
                            "Yeni sürüm mevcut: ${res.version}\n\n${res.notes}"
                        } else {
                            "New version available: ${res.version}\n\n${res.notes}"
                        }
                        actionBtn.text = if (isTr) {
                            "İndir ve Kur (${res.version})"
                        } else {
                            "Download & Install (${res.version})"
                        }
                        actionBtn.setBackgroundResource(R.drawable.menu_btn_selected_bg)
                        actionBtn.setOnClickListener {
                            if (downloading) return@setOnClickListener
                            if (res.downloadUrl.endsWith(".apk", ignoreCase = true)) {
                                downloading = true
                                progressBar.progress = 0
                                progressBar.visibility = View.VISIBLE
                                statusView.text = if (isTr) "İndiriliyor... %0" else "Downloading... 0%"
                                scope.launch(Dispatchers.Main) {
                                    val dlRes = UpdateChecker.downloadAndInstallApk(
                                        context = context,
                                        apkUrl = res.downloadUrl,
                                        fileName = "SS-IPTV-${BuildConfig.EDITION_NAME}-${res.version}.apk",
                                        onProgress = { pct ->
                                            if (dialogRef?.isShowing == true) {
                                                progressBar.progress = pct
                                                statusView.text = if (isTr) {
                                                    "İndiriliyor... %$pct"
                                                } else {
                                                    "Downloading... $pct%"
                                                }
                                            }
                                        }
                                    )
                                    downloading = false
                                    if (dialogRef?.isShowing != true) return@launch
                                    dlRes.onSuccess {
                                        progressBar.progress = 100
                                        statusView.text = if (isTr) {
                                            "APK indirildi ve kurulum ekranı açıldı."
                                        } else {
                                            "APK downloaded and installer opened."
                                        }
                                    }.onFailure { err ->
                                        progressBar.visibility = View.GONE
                                        val opened = runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(res.downloadUrl))
                                            )
                                        }.isSuccess
                                        if (!opened) {
                                            statusView.text = if (isTr) {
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
                                    statusView.text = res.downloadUrl
                                }
                            }
                        }
                    }
                    is UpdateResult.UpToDate -> {
                        statusView.text = if (isTr) {
                            "Uygulama güncel (v${res.currentVersion})."
                        } else {
                            "App is up to date (v${res.currentVersion})."
                        }
                        actionBtn.text = if (isTr) "Tekrar Kontrol Et" else "Check Again"
                        actionBtn.setOnClickListener { runCheck() }
                    }
                    UpdateResult.Unavailable -> {
                        statusView.text = if (isTr) {
                            "Güncelleme sunucusuna ulaşılamadı."
                        } else {
                            "Update server unreachable."
                        }
                        actionBtn.text = if (isTr) "Tekrar Dene" else "Retry"
                        actionBtn.setOnClickListener { runCheck() }
                    }
                }
            }
        }

        root.addView(
            TvUiTheme.createFooterRow(
                context = context,
                buttons = listOf((if (isTr) "Kapat" else "Close") to { dialogRef?.dismiss() })
            )
        )

        dialogRef = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(root)
            .create()
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            if (activeDialog === dialogRef) activeDialog = null
        }
        dialogRef.setOnShowListener {
            actionBtn.requestFocus()
        }
        dialogRef.show()
        TvUiTheme.applyDialogWidth(dialogRef, context, wide = false)
        runCheck()
    }
}
