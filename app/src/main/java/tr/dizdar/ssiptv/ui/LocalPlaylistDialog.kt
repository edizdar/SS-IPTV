package tr.dizdar.ssiptv.ui

import android.content.Context
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.LinearLayout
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
import java.util.Locale

/**
 * Full-grid SS IPTV-style channel browser for local M3U/M3U8 IPTV playlists.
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
        onClearPlaylist: () -> Unit,
        onDismiss: () -> Unit = {}
    ) {
        dismissIfShowing()
        val isTr = AppLanguage.current(context) == AppLanguage.TR
        val screenWidthDp = context.resources.displayMetrics.widthPixels / context.resources.displayMetrics.density
        val numColumns = if (screenWidthDp >= 720f) 4 else 2
        val gap = TvUiTheme.dp(context, 10)
        val panelPad = TvUiTheme.dp(context, 10)
        val count = store.getChannelCount()

        val root = TvUiTheme.createDialogRoot(context, padDp = 18)

        var dialogRef: AlertDialog? = null

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(context).apply {
            text = store.getPlaylistName()
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(TvUiTheme.TEXT_PRIMARY)
            maxLines = 1
        })
        titleCol.addView(TextView(context).apply {
            text = if (isTr) {
                "Yerel liste adresi: http://127.0.0.1:8977/local.m3u"
            } else {
                "Local URL: http://127.0.0.1:8977/local.m3u"
            }
            textSize = 11.5f
            setTextColor(TvUiTheme.TEXT_SECONDARY)
            maxLines = 1
        })
        val pickerBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "M3U Ekle / Değiştir" else "Add / Change M3U",
            selected = false,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                TvUiTheme.dp(context, 36)
            ).apply { marginEnd = TvUiTheme.dp(context, 8) }
            setOnClickListener {
                dialogRef?.dismiss()
                onChangePlaylist()
            }
        }
        headerRow.addView(titleCol)
        headerRow.addView(pickerBtn)
        headerRow.addView(
            TvUiTheme.createBadge(context, if (isTr) "$count kanal" else "$count ch", active = true)
        )
        root.addView(headerRow)

        root.addView(View(context).apply {
            setBackgroundColor(TvUiTheme.DIVIDER)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                TvUiTheme.dp(context, 1)
            ).apply { topMargin = TvUiTheme.dp(context, 10) }
        })

        val (searchRow, searchPair) = TvUiTheme.createSearchRow(
            context = context,
            hintText = if (isTr) "Kanal veya grup ara..." else "Search channel or group...",
            clearLabel = "✕"
        )
        val (searchBox, clearBtn) = searchPair
        root.addView(searchRow)

        val gridHeight = (context.resources.displayMetrics.heightPixels * 0.54)
            .toInt()
            .coerceAtLeast(TvUiTheme.dp(context, 240))

        val gridPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.panel_inset_bg)
            setPadding(panelPad, panelPad, panelPad, panelPad)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                gridHeight
            )
        }

        val statusView = TextView(context).apply {
            text = if (isTr) "Kanallar yükleniyor..." else "Loading channels..."
            textSize = 13.5f
            setTextColor(TvUiTheme.TEXT_SECONDARY)
            setPadding(TvUiTheme.dp(context, 8), TvUiTheme.dp(context, 12), TvUiTheme.dp(context, 8), 0)
        }

        val gridView = GridView(context).apply {
            this.numColumns = numColumns
            horizontalSpacing = gap
            verticalSpacing = gap
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            visibility = View.GONE
            isFocusable = true
            isDrawSelectorOnTop = true
            selector = ContextCompat.getDrawable(context, R.drawable.grid_focus_overlay)
            cacheColorHint = Color.TRANSPARENT
            clipToPadding = false
        }
        gridPanel.addView(statusView)
        gridPanel.addView(gridView)
        root.addView(gridPanel)

        var allChannels: List<Pair<Int, M3uChannel>> = emptyList()
        var visibleChannels: List<Pair<Int, M3uChannel>> = emptyList()

        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = visibleChannels.size
            override fun getItem(position: Int): Pair<Int, M3uChannel> = visibleChannels[position]
            override fun getItemId(position: Int): Long = visibleChannels[position].first.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val (origIndex, ch) = visibleChannels[position]
                return TvUiTheme.createOrBindGridCard(
                    context = context,
                    convertView = convertView,
                    topLeftBadge = "#${origIndex + 1}",
                    topRightBadge = null,
                    title = ch.name,
                    subtitle = ch.group.ifBlank { null },
                    isActive = origIndex == selectedIndex,
                    minHeightDp = 82
                )
            }
        }
        gridView.adapter = adapter

        fun applyFilter(query: String, focusGrid: Boolean) {
            val q = query.trim().lowercase(Locale.US)
            visibleChannels = if (q.isEmpty()) {
                allChannels
            } else {
                allChannels.filter { (_, ch) ->
                    ch.name.lowercase(Locale.US).contains(q) ||
                        ch.group.lowercase(Locale.US).contains(q)
                }
            }
            if (visibleChannels.isEmpty()) {
                gridView.visibility = View.GONE
                statusView.visibility = View.VISIBLE
                statusView.text = if (allChannels.isEmpty()) {
                    if (isTr) "Liste boş veya kanal bulunamadı." else "Playlist is empty or no channels found."
                } else {
                    if (isTr) "Aramayla eşleşen kanal yok." else "No channels match your filter."
                }
                return
            }
            statusView.visibility = View.GONE
            gridView.visibility = View.VISIBLE
            adapter.notifyDataSetChanged()
            if (focusGrid) {
                val targetPos = visibleChannels.indexOfFirst { it.first == selectedIndex }.coerceAtLeast(0)
                gridView.post {
                    gridView.setSelection(targetPos)
                    gridView.requestFocus()
                }
            }
        }

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString().orEmpty()
                clearBtn.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                if (allChannels.isNotEmpty()) applyFilter(q, focusGrid = false)
            }
        })

        gridView.setOnItemClickListener { _, _, position, _ ->
            val picked = visibleChannels.getOrNull(position) ?: return@setOnItemClickListener
            val fullList = allChannels.map { it.second }
            dialogRef?.dismiss()
            onPlayChannel(fullList, picked.first)
        }

        val footer = TvUiTheme.createFooterRow(
            context = context,
            hint = if (isTr) "OK: Oynat" else "OK: Play",
            buttons = listOf(
                (if (isTr) "Temizle" else "Clear") to {
                    scope.launch(Dispatchers.IO) {
                        store.clearPlaylist()
                        withContext(Dispatchers.Main) {
                            dialogRef?.dismiss()
                            onClearPlaylist()
                        }
                    }
                },
                (if (isTr) "Kapat" else "Close") to { dialogRef?.dismiss() }
            )
        )
        root.addView(footer)

        dialogRef = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(root)
            .create()
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            if (activeDialog === dialogRef) activeDialog = null
            onDismiss()
        }
        dialogRef.show()
        TvUiTheme.applyDialogWidth(dialogRef, context, wide = true, fullGrid = true)
        searchBox.clearFocus()

        scope.launch {
            val loaded = withContext(Dispatchers.IO) { store.getChannels() }
            if (dialogRef.isShowing.not()) return@launch
            allChannels = loaded.mapIndexed { idx, ch -> idx to ch }
            applyFilter(searchBox.text?.toString().orEmpty(), focusGrid = true)
        }
    }
}
