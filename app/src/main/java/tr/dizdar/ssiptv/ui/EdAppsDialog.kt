package tr.dizdar.ssiptv.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ListView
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
 * TV D-pad & touch friendly dialog listing all APK releases from github.com/edizdar
 * with direct in-app download and Android package installation.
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
        val density = context.resources.displayMetrics.density
        val pad = (18 * density).toInt()
        val gap = (8 * density).toInt()
        val rowPadV = (10 * density).toInt()
        val rowPadH = (14 * density).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        headerRow.addView(TextView(context).apply {
            text = if (isTr) "ED Uygulamaları" else "ED Apps"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F8FAFC"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        headerRow.addView(TextView(context).apply {
            text = "GitHub • github.com/edizdar"
            textSize = 12f
            setTextColor(Color.parseColor("#38BDF8"))
        })
        root.addView(headerRow)

        val statusView = TextView(context).apply {
            text = if (isTr) {
                "GitHub üzerindeki APK uygulamaları yükleniyor..."
            } else {
                "Loading APK apps from GitHub..."
            }
            textSize = 13f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, gap, 0, gap)
        }
        root.addView(statusView)

        val listHeight = (context.resources.displayMetrics.heightPixels * 0.54).toInt().coerceAtLeast(240)
        val listView = ListView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                listHeight
            )
            divider = null
            dividerHeight = gap / 2
            visibility = View.GONE
            isFocusable = true
            choiceMode = ListView.CHOICE_MODE_SINGLE
            isDrawSelectorOnTop = false
            selector = ContextCompat.getDrawable(context, R.drawable.list_item_selector)
        }
        root.addView(listView)

        var apps: List<GitHubApkApp> = emptyList()
        var downloading = false
        var dialogRef: AlertDialog? = null

        fun loadApps(forceRefresh: Boolean) {
            listView.visibility = View.GONE
            statusView.visibility = View.VISIBLE
            statusView.text = if (isTr) {
                "GitHub üzerindeki APK uygulamaları yükleniyor..."
            } else {
                "Loading APK apps from GitHub..."
            }
            scope.launch {
                val res = UpdateChecker.fetchDeveloperApkApps(
                    username = "edizdar",
                    isEnglish = !isTr,
                    forceRefresh = forceRefresh
                )
                if (dialogRef?.isShowing != true) return@launch
                res.onSuccess { list ->
                    apps = list
                    if (list.isEmpty()) {
                        statusView.text = if (isTr) {
                            "GitHub'da indirilebilir APK bulunamadı."
                        } else {
                            "No downloadable APKs found on GitHub."
                        }
                        return@onSuccess
                    }
                    statusView.text = if (isTr) {
                        "${list.size} uygulama bulundu — indirip kurmak için seçin:"
                    } else {
                        "Found ${list.size} apps — select one to download & install:"
                    }
                    listView.visibility = View.VISIBLE
                    val labels = list.map { app ->
                        val sizeMb = if (app.sizeBytes > 0L) {
                            String.format(Locale.US, " • %.1f MB", app.sizeBytes / (1024.0 * 1024.0))
                        } else {
                            ""
                        }
                        val header = "${app.displayName}  (${app.versionTag}$sizeMb)"
                        if (app.description.isNotBlank()) {
                            "$header\n${app.description}"
                        } else {
                            header
                        }
                    }
                    listView.adapter = object : ArrayAdapter<String>(
                        context,
                        android.R.layout.simple_list_item_1,
                        labels
                    ) {
                        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                            val tv = super.getView(position, convertView, parent) as TextView
                            tv.setTextColor(Color.WHITE)
                            tv.setBackgroundColor(Color.TRANSPARENT)
                            tv.setPadding(rowPadH, rowPadV, rowPadH, rowPadV)
                            tv.textSize = 13.5f
                            return tv
                        }
                    }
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
                    statusView.text = if (isTr) {
                        "${picked.displayName} kurulum ekranı açıldı."
                    } else {
                        "Installer opened for ${picked.displayName}."
                    }
                }.onFailure { err ->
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

        dialogRef = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(root)
            .setNeutralButton(if (isTr) "Yenile" else "Refresh", null)
            .setNegativeButton(if (isTr) "Kapat" else "Close", null)
            .create()
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            if (activeDialog === dialogRef) activeDialog = null
        }
        dialogRef.show()
        dialogRef.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener {
            if (!downloading) loadApps(forceRefresh = true)
        }
        loadApps(forceRefresh = false)
    }
}
