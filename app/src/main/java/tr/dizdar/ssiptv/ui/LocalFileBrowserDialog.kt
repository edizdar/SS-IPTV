package tr.dizdar.ssiptv.ui

import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tr.dizdar.ssiptv.R
import tr.dizdar.ssiptv.playlist.LocalPlaylistStore
import java.io.File

/**
 * Built-in TV D-pad & touch friendly .m3u/.m3u8 file scanner, folder browser, and URL loader.
 * Zero dependency on external DocumentsUI/file-manager apps.
 */
object LocalFileBrowserDialog {
    private var activeDialog: AlertDialog? = null
    private var activeUrlDialog: AlertDialog? = null

    private sealed class BrowserEntry(val title: String, val subtitle: String?, val badge: String?) {
        class Parent(val dir: File?, title: String) : BrowserEntry(title, null, null)
        class Folder(val dir: File, title: String, subtitle: String?, badge: String) : BrowserEntry(title, subtitle, badge)
        class PlaylistFile(val file: File, title: String, subtitle: String?, badge: String) : BrowserEntry(title, subtitle, badge)
    }

    fun dismissIfShowing() {
        runCatching { activeUrlDialog?.dismiss() }
        activeUrlDialog = null
        runCatching { activeDialog?.dismiss() }
        activeDialog = null
    }

    fun show(
        context: Context,
        scope: CoroutineScope,
        store: LocalPlaylistStore,
        onPlaylistLoaded: (Int) -> Unit,
        onOpenCurrentPlaylist: (() -> Unit)? = null
    ) {
        dismissIfShowing()
        val isTr = AppLanguage.current(context) == AppLanguage.TR
        val gap = TvUiTheme.dp(context, 8)
        val panelPad = TvUiTheme.dp(context, 8)

        val root = TvUiTheme.createDialogRoot(context, padDp = 18)
        root.addView(
            TvUiTheme.createHeader(
                context = context,
                title = if (isTr) "M3U Listesi Ekle" else "Add M3U Playlist",
                subtitle = if (isTr) "Aktif listeyi açın, cihazdan seçin veya URL girin" else "Open active list, pick a file, or enter a URL"
            )
        )

        var dialogRef: AlertDialog? = null

        val hasActive = store.hasPlaylist()
        val activeBtn = if (hasActive && onOpenCurrentPlaylist != null) {
            val activeCount = store.getChannelCount()
            TvUiTheme.createActionButton(
                context,
                if (isTr) "▶ Aktif Liste: ${store.getPlaylistName()} ($activeCount kanal)"
                else "▶ Active List: ${store.getPlaylistName()} ($activeCount ch)",
                selected = true,
                compact = false
            ).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    TvUiTheme.dp(context, 42)
                ).apply { topMargin = TvUiTheme.dp(context, 12) }
                setOnClickListener {
                    dialogRef?.dismiss()
                    onOpenCurrentPlaylist()
                }
            }.also { root.addView(it) }
        } else {
            null
        }

        // Top mode bar
        val modeRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = TvUiTheme.dp(context, 12)
                bottomMargin = TvUiTheme.dp(context, 8)
            }
        }
        val scanBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "Otomatik Tara" else "Auto Scan",
            selected = true,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 38), 1f).apply { marginEnd = gap }
        }
        val folderBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "Klasörler" else "Folders",
            selected = false,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 38), 1f).apply { marginEnd = gap }
        }
        val urlBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "URL Ekle" else "Add URL",
            selected = false,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, TvUiTheme.dp(context, 38), 1f)
        }
        modeRow.addView(scanBtn)
        modeRow.addView(folderBtn)
        modeRow.addView(urlBtn)
        root.addView(modeRow)

        fun setModeSelected(scanActive: Boolean) {
            scanBtn.setBackgroundResource(if (scanActive) R.drawable.menu_btn_selected_bg else R.drawable.menu_btn_bg)
            folderBtn.setBackgroundResource(if (!scanActive) R.drawable.menu_btn_selected_bg else R.drawable.menu_btn_bg)
        }

        val statusView = TextView(context).apply {
            text = if (isTr) "Depolama ve USB taranıyor..." else "Scanning storage and USB drives..."
            textSize = 12.5f
            setTextColor(TvUiTheme.TEXT_SECONDARY)
            setPadding(TvUiTheme.dp(context, 2), 0, TvUiTheme.dp(context, 2), TvUiTheme.dp(context, 8))
        }
        root.addView(statusView)

        val listHeight = (context.resources.displayMetrics.heightPixels * 0.44)
            .toInt()
            .coerceAtLeast(TvUiTheme.dp(context, 190))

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
        val emptyView = TextView(context).apply {
            text = ""
            textSize = 13f
            setTextColor(TvUiTheme.TEXT_MUTED)
            setPadding(TvUiTheme.dp(context, 10), TvUiTheme.dp(context, 12), TvUiTheme.dp(context, 10), 0)
            visibility = View.GONE
        }
        listPanel.addView(emptyView)
        listPanel.addView(listView)
        root.addView(listPanel)

        var currentEntries: List<BrowserEntry> = emptyList()
        lateinit var openDirectory: (File?) -> Unit

        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = currentEntries.size
            override fun getItem(position: Int): BrowserEntry = currentEntries[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val entry = currentEntries[position]
                return TvUiTheme.createOrBindRowView(
                    context = context,
                    convertView = convertView,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    badge = entry.badge,
                    isActive = false
                )
            }
        }
        listView.adapter = adapter

        fun bindEntries(entries: List<BrowserEntry>, emptyMsg: String = "", autoFocusList: Boolean = true) {
            currentEntries = entries
            adapter.notifyDataSetChanged()
            if (entries.isEmpty()) {
                listView.visibility = View.GONE
                emptyView.text = emptyMsg
                emptyView.visibility = if (emptyMsg.isNotEmpty()) View.VISIBLE else View.GONE
                return
            }
            emptyView.visibility = View.GONE
            listView.visibility = View.VISIBLE
            listView.post {
                listView.setSelection(0)
                listView.setItemChecked(0, true)
                if (autoFocusList) listView.requestFocus()
            }
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            when (val entry = currentEntries.getOrNull(position)) {
                is BrowserEntry.Parent -> openDirectory(entry.dir)
                is BrowserEntry.Folder -> openDirectory(entry.dir)
                is BrowserEntry.PlaylistFile -> {
                    scope.launch {
                        val count = withContext(Dispatchers.IO) { store.saveFromFile(entry.file) }
                        if (dialogRef?.isShowing != true) return@launch
                        if (count > 0) {
                            dialogRef?.dismiss()
                            onPlaylistLoaded(count)
                        } else {
                            Toast.makeText(
                                context,
                                if (isTr) "Geçerli kanal bulunamadı." else "No valid channels found.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                null -> Unit
            }
        }

        fun runAutoScan(autoFocus: Boolean) {
            setModeSelected(scanActive = true)
            statusView.text = if (isTr) "Depolama ve USB taranıyor..." else "Scanning storage and USB drives..."
            scope.launch {
                val files = withContext(Dispatchers.IO) { scanM3uFiles() }
                if (dialogRef?.isShowing != true) return@launch
                if (files.isEmpty()) {
                    statusView.text = if (isTr) {
                        "Otomatik taramada M3U bulunamadı."
                    } else {
                        "No M3U files found automatically."
                    }
                    bindEntries(
                        emptyList(),
                        if (isTr) "Yukarıdan Klasörler veya URL Ekle seçeneğini kullanın."
                        else "Use Folders or Add URL above to load a playlist.",
                        autoFocusList = autoFocus
                    )
                    if (autoFocus) folderBtn.requestFocus()
                } else {
                    statusView.text = if (isTr) {
                        "${files.size} M3U dosyası bulundu"
                    } else {
                        "${files.size} M3U file(s) found"
                    }
                    bindEntries(files.map { f ->
                        BrowserEntry.PlaylistFile(
                            file = f,
                            title = f.name,
                            subtitle = f.parent,
                            badge = "M3U"
                        )
                    }, autoFocusList = autoFocus)
                }
            }
        }

        openDirectory = { dir ->
            setModeSelected(scanActive = false)
            scope.launch {
                val entries = withContext(Dispatchers.IO) { listDirectoryEntries(dir, isTr) }
                if (dialogRef?.isShowing != true) return@launch
                if (entries.isEmpty()) {
                    statusView.text = if (isTr) {
                        "Depolama veya klasöre erişilemedi."
                    } else {
                        "Storage or folder is not accessible."
                    }
                    bindEntries(emptyList(), statusView.text.toString())
                    urlBtn.requestFocus()
                } else {
                    statusView.text = dir?.absolutePath ?: if (isTr) "Depolama kökleri" else "Storage roots"
                    bindEntries(entries)
                }
            }
        }

        scanBtn.setOnClickListener { runAutoScan(autoFocus = true) }
        folderBtn.setOnClickListener { openDirectory(null) }
        urlBtn.setOnClickListener {
            showUrlInputDialog(context, scope, store, isTr) { count ->
                dialogRef?.dismiss()
                onPlaylistLoaded(count)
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
        dialogRef.show()
        TvUiTheme.applyDialogWidth(dialogRef, context, wide = true)
        if (activeBtn != null) {
            activeBtn.requestFocus()
            runAutoScan(autoFocus = false)
        } else {
            runAutoScan(autoFocus = true)
        }
    }

    private fun listDirectoryEntries(dir: File?, isTr: Boolean): List<BrowserEntry> {
        val roots = storageRoots()
        val out = ArrayList<BrowserEntry>()
        if (dir == null) {
            for (r in roots) {
                out.add(
                    BrowserEntry.Folder(
                        dir = r,
                        title = r.name.ifBlank { r.absolutePath },
                        subtitle = r.absolutePath,
                        badge = if (isTr) "Depolama" else "Storage"
                    )
                )
            }
            return out
        }

        val isRoot = roots.any { it.absolutePath == dir.absolutePath }
        val parent = if (isRoot) null else dir.parentFile?.takeIf { it.canRead() }
        out.add(
            BrowserEntry.Parent(
                dir = parent,
                title = if (parent == null) {
                    if (isTr) "← Depolama kökleri" else "← Storage roots"
                } else {
                    if (isTr) "← Üst klasör" else "← Parent folder"
                }
            )
        )

        val children = dir.listFiles()?.filter { !it.name.startsWith(".") } ?: emptyList()
        children.filter { it.isDirectory && it.canRead() }
            .sortedBy { it.name.lowercase() }
            .forEach { d ->
                out.add(
                    BrowserEntry.Folder(
                        dir = d,
                        title = d.name,
                        subtitle = null,
                        badge = if (isTr) "Klasör" else "Folder"
                    )
                )
            }

        children.filter {
            it.isFile && it.canRead() &&
                (it.name.endsWith(".m3u", true) || it.name.endsWith(".m3u8", true))
        }
            .sortedBy { it.name.lowercase() }
            .forEach { f ->
                out.add(
                    BrowserEntry.PlaylistFile(
                        file = f,
                        title = f.name,
                        subtitle = null,
                        badge = "M3U"
                    )
                )
            }
        return out
    }

    private fun storageRoots(): List<File> {
        val roots = LinkedHashSet<File>()
        @Suppress("DEPRECATION")
        Environment.getExternalStorageDirectory()?.let { if (it.exists() && it.canRead()) roots.add(it) }
        File("/storage").listFiles()?.forEach { child ->
            if (child.isDirectory && child.canRead() && child.name != "self" && child.name != "emulated") {
                roots.add(child)
            }
        }
        return roots.toList()
    }

    private fun showUrlInputDialog(
        context: Context,
        scope: CoroutineScope,
        store: LocalPlaylistStore,
        isTr: Boolean,
        onLoaded: (Int) -> Unit
    ) {
        val root = TvUiTheme.createDialogRoot(context, padDp = 18)
        root.addView(
            TvUiTheme.createHeader(
                context = context,
                title = if (isTr) "M3U URL Adresi" else "M3U Playlist URL",
                subtitle = if (isTr) "http:// veya https:// ile başlayan bağlantı girin" else "Enter an http:// or https:// link"
            )
        )

        val (searchRow, pair) = TvUiTheme.createSearchRow(
            context = context,
            hintText = "https://.../playlist.m3u",
            clearLabel = "✕"
        )
        val (input, _) = pair
        root.addView(searchRow)

        val statusText = TextView(context).apply {
            textSize = 12f
            setTextColor(TvUiTheme.STATUS_RED)
            visibility = View.GONE
        }
        root.addView(statusText)

        var urlDialog: AlertDialog? = null
        var loading = false

        val loadAction = {
            if (!loading) {
                val url = input.text?.toString()?.trim().orEmpty()
                val parsed = runCatching { Uri.parse(url) }.getOrNull()
                val scheme = parsed?.scheme?.lowercase()
                val host = parsed?.host
                if ((scheme != "http" && scheme != "https") || host.isNullOrBlank()) {
                    statusText.text = if (isTr) "Geçerli http:// veya https:// adresi girin." else "Enter a valid http:// or https:// URL."
                    statusText.visibility = View.VISIBLE
                } else {
                    loading = true
                    statusText.setTextColor(TvUiTheme.TEXT_SECONDARY)
                    statusText.text = if (isTr) "Liste indiriliyor..." else "Downloading playlist..."
                    statusText.visibility = View.VISIBLE
                    scope.launch {
                        val count = withContext(Dispatchers.IO) {
                            runCatching { store.saveFromUrl(url) }.getOrDefault(0)
                        }
                        loading = false
                        if (urlDialog?.isShowing != true) return@launch
                        if (count > 0) {
                            urlDialog?.dismiss()
                            onLoaded(count)
                        } else {
                            statusText.setTextColor(TvUiTheme.STATUS_RED)
                            statusText.text = if (isTr) "Liste indirilemedi veya boş." else "Failed to load playlist or empty."
                        }
                    }
                }
            }
        }

        root.addView(
            TvUiTheme.createFooterRow(
                context = context,
                buttons = listOf(
                    (if (isTr) "İptal" else "Cancel") to { urlDialog?.dismiss() },
                    (if (isTr) "Yükle" else "Load") to loadAction
                )
            )
        )

        urlDialog = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(root)
            .create()
        activeUrlDialog = urlDialog
        urlDialog.setOnDismissListener {
            if (activeUrlDialog === urlDialog) activeUrlDialog = null
        }
        urlDialog.show()
        TvUiTheme.applyDialogWidth(urlDialog, context, wide = false)
        input.requestFocus()
    }

    private fun scanM3uFiles(): List<File> {
        val results = ArrayList<File>()
        val visited = HashSet<String>()

        fun walk(dir: File, depth: Int) {
            if (depth > 3 || results.size >= 100) return
            val path = dir.absolutePath
            if (!visited.add(path)) return
            val children = dir.listFiles() ?: return
            for (f in children) {
                if (f.name.startsWith(".")) continue
                if (f.isDirectory) {
                    if (f.name != "Android") walk(f, depth + 1)
                } else if (f.isFile) {
                    val lower = f.name.lowercase()
                    if (lower.endsWith(".m3u") || lower.endsWith(".m3u8")) {
                        results.add(f)
                    }
                }
            }
        }

        for (r in storageRoots()) {
            if (r.exists() && r.isDirectory) walk(r, 0)
        }
        return results.sortedBy { it.name.lowercase() }
    }
}
