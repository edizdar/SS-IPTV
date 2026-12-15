package tr.dizdar.ssiptv.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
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
 * Dedicated TV D-pad & touch friendly dialog for checking, downloading,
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
        val density = context.resources.displayMetrics.density
        val pad = (20 * density).toInt()
        val gap = (10 * density).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        headerRow.addView(TextView(context).apply {
            text = if (isTr) "Uygulama Güncelleme" else "App Update"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F8FAFC"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        headerRow.addView(TextView(context).apply {
            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.EDITION_NAME})"
            textSize = 12f
            setTextColor(Color.parseColor("#38BDF8"))
        })
        root.addView(headerRow)

        val statusView = TextView(context).apply {
            text = if (isTr) "Yeni sürüm kontrol ediliyor..." else "Checking for updates..."
            textSize = 14f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, gap, 0, gap)
        }
        root.addView(statusView)

        val actionBtn = Button(context).apply {
            text = if (isTr) "Kontrol ediliyor..." else "Checking..."
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.menu_btn_bg)
            isFocusable = true
            isFocusableInTouchMode = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = gap / 2 }
        }
        root.addView(actionBtn)

        var downloading = false
        var dialogRef: AlertDialog? = null

        fun runCheck() {
            if (downloading) return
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
                                statusView.text = if (isTr) "İndiriliyor... %0" else "Downloading... 0%"
                                scope.launch(Dispatchers.Main) {
                                    val dlRes = UpdateChecker.downloadAndInstallApk(
                                        context = context,
                                        apkUrl = res.downloadUrl,
                                        fileName = "SS-IPTV-${BuildConfig.EDITION_NAME}-${res.version}.apk",
                                        onProgress = { pct ->
                                            if (dialogRef?.isShowing == true) {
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
                                        statusView.text = if (isTr) {
                                            "APK indirildi ve kurulum ekranı açıldı."
                                        } else {
                                            "APK downloaded and installer opened."
                                        }
                                    }.onFailure { err ->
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

        dialogRef = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(root)
            .setNegativeButton(if (isTr) "Kapat" else "Close", null)
            .create()
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            if (activeDialog === dialogRef) activeDialog = null
        }
        dialogRef.setOnShowListener {
            actionBtn.requestFocus()
        }
        dialogRef.show()
        runCheck()
    }
}
