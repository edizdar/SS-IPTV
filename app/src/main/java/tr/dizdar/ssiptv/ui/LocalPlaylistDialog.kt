package tr.dizdar.ssiptv.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tr.dizdar.ssiptv.R
import tr.dizdar.ssiptv.playlist.LocalPlaylistStore
import tr.dizdar.ssiptv.playlist.M3uChannel

/**
 * TV D-pad & touch friendly dialog using recycled ListView rows with
 * high-contrast selector highlight for local M3U/M3U8 IPTV playlists.
 */
object LocalPlaylistDialog {
    private var activeDialog: AlertDialog? = null

    fun dismissIfShowing() {
        runCatching { activeDialog?.dismiss() }
        activeDialog = null
    }

    fun show(
        context: Context,
        scope: CoroutineScope,
        store: LocalPlaylistStore,
        selectedIndex: Int = 0,
        onPlayChannel: (List<M3uChannel>, Int) -> Unit,
        onChangePlaylist: () -> Unit,
        onClearPlaylist: () -> Unit
    ) {
        dismissIfShowing()
        val isTr = AppLanguage.current(context) == AppLanguage.TR
        val pad = (18 * context.resources.displayMetrics.density).toInt()
        val gap = (8 * context.resources.displayMetrics.density).toInt()
        val rowPadV = (10 * context.resources.displayMetrics.density).toInt()
        val rowPadH = (14 * context.resources.displayMetrics.density).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        val titleView = TextView(context).apply {
            text = "${store.getPlaylistName()} (${store.getChannelCount()})"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F8FAFC"))
        }
        root.addView(titleView)

        root.addView(TextView(context).apply {
            text = if (isTr) {
                "Yerel Adres (SS IPTV Harici Liste): http://127.0.0.1:8977/local.m3u"
            } else {
                "Local URL (SS IPTV External Playlist): http://127.0.0.1:8977/local.m3u"
            }
            textSize = 12f
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(0, gap / 2, 0, gap)
        })

        val statusView = TextView(context).apply {
            text = if (isTr) "Yükleniyor..." else "Loading..."
            textSize = 14f
            setTextColor(Color.parseColor("#CBD5E1"))
        }
        root.addView(statusView)

        val listHeight = (context.resources.displayMetrics.heightPixels * 0.50).toInt().coerceAtLeast(220)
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

        var dialogRef: AlertDialog? = null
        dialogRef = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(root)
            .setPositiveButton(if (isTr) "Başka Liste Seç" else "Change List") { _, _ ->
                onChangePlaylist()
            }
            .setNeutralButton(if (isTr) "Listeyi Sil" else "Clear List") { _, _ ->
                scope.launch(Dispatchers.IO) {
                    store.clearPlaylist()
                    withContext(Dispatchers.Main) {
                        onClearPlaylist()
                    }
                }
            }
            .setNegativeButton(if (isTr) "Kapat" else "Close", null)
            .create()
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            if (activeDialog === dialogRef) activeDialog = null
        }
        dialogRef.show()

        scope.launch {
            val channels = withContext(Dispatchers.IO) { store.getChannels() }
            if (dialogRef.isShowing.not()) return@launch
            if (channels.isEmpty()) {
                statusView.text = if (isTr) "Liste boş veya kanal bulunamadı." else "Playlist is empty or no channels found."
            } else {
                statusView.visibility = View.GONE
                listView.visibility = View.VISIBLE
                val labels = channels.mapIndexed { idx, ch ->
                    val prefix = "${idx + 1}."
                    if (ch.group.isNotBlank()) "$prefix [${ch.group}]  ${ch.name}" else "$prefix ${ch.name}"
                }
                listView.adapter = object : ArrayAdapter<String>(context, android.R.layout.simple_list_item_1, labels) {
                    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                        val tv = super.getView(position, convertView, parent) as TextView
                        tv.setTextColor(Color.WHITE)
                        tv.setBackgroundColor(Color.TRANSPARENT)
                        tv.setPadding(rowPadH, rowPadV, rowPadH, rowPadV)
                        tv.textSize = 14f
                        return tv
                    }
                }
                listView.setOnItemClickListener { _, _, position, _ ->
                    if (position in channels.indices) {
                        dialogRef.dismiss()
                        onPlayChannel(channels, position)
                    }
                }
                val safeIndex = selectedIndex.coerceIn(0, channels.lastIndex)
                listView.post {
                    listView.setSelection(safeIndex)
                    listView.setItemChecked(safeIndex, true)
                    listView.requestFocus()
                }
            }
        }
    }
}
