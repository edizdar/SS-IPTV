package tr.dizdar.ssiptv.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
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

    private sealed class BrowserEntry(val label: String) {
        data class Parent(val dir: File?, val title: String) : BrowserEntry(title)
        data class Folder(val dir: File, val title: String) : BrowserEntry(title)
        data class PlaylistFile(val file: File, val title: String) : BrowserEntry(title)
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
        onPlaylistLoaded: (Int) -> Unit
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
            text = if (isTr) "Yerel M3U Listesi Seç" else "Select Local M3U Playlist"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F8FAFC"))
        }
        root.addView(titleView)

        val statusView = TextView(context).apply {
            text = if (isTr) "Depolama ve USB taranıyor..." else "Scanning storage and USB drives..."
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, gap / 2, 0, gap)
        }
        root.addView(statusView)

        val listHeight = (context.resources.displayMetrics.heightPixels * 0.42).toInt().coerceAtLeast(180)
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

        val urlBtn = Button(context).apply {
            text = if (isTr) "URL Adresinden Yükle (http/https)" else "Load from URL (http/https)"
            isAllCaps = false
            isFocusable = true
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.menu_btn_bg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = gap }
        }
        root.addView(urlBtn)

        val folderBtn = Button(context).apply {
            text = if (isTr) "Yerel Dosya Seçicisi (Klasör Gezgini)" else "Local File Browser (Folders)"
            isAllCaps = false
            isFocusable = true
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.menu_btn_bg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = gap / 2 }
        }
        root.addView(folderBtn)

        var dialogRef: AlertDialog? = null
        lateinit var openDirectory: (File?) -> Unit

        fun bindEntries(entries: List<BrowserEntry>) {
            if (entries.isEmpty()) {
                listView.visibility = View.GONE
                return
            }
            listView.visibility = View.VISIBLE
            listView.adapter = object : ArrayAdapter<String>(
                context,
                android.R.layout.simple_list_item_1,
                entries.map { it.label }
            ) {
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
                when (val entry = entries.getOrNull(position)) {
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
            listView.post {
                listView.setSelection(0)
                listView.setItemChecked(0, true)
                listView.requestFocus()
            }
        }

        openDirectory = { dir ->
            scope.launch {
                val entries = withContext(Dispatchers.IO) { listDirectoryEntries(dir, isTr) }
                if (dialogRef?.isShowing != true) return@launch
                if (entries.isEmpty()) {
                    statusView.text = if (isTr) {
                        "Depolama veya klasöre erişilemedi."
                    } else {
                        "Storage or folder is not accessible."
                    }
                    listView.visibility = View.GONE
                    urlBtn.requestFocus()
                } else {
                    statusView.text = dir?.absolutePath ?: if (isTr) "Depolama Kökleri" else "Storage Roots"
                    bindEntries(entries)
                }
            }
        }

        folderBtn.setOnClickListener {
            openDirectory(null)
        }

        urlBtn.setOnClickListener {
            showUrlInputDialog(context, scope, store, isTr) { count ->
                dialogRef?.dismiss()
                onPlaylistLoaded(count)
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
        dialogRef.show()

        scope.launch {
            val files = withContext(Dispatchers.IO) { scanM3uFiles() }
            if (dialogRef.isShowing.not()) return@launch
            if (files.isEmpty()) {
                statusView.text = if (isTr) {
                    "Otomatik taramada .m3u bulunamadı. Yerel Dosya Seçicisi veya URL kullanabilirsiniz."
                } else {
                    "No .m3u files auto-detected. Use Local File Browser or URL."
                }
                folderBtn.requestFocus()
            } else {
                statusView.text = if (isTr) {
                    "${files.size} M3U dosyası bulundu:"
                } else {
                    "Found ${files.size} M3U file(s):"
                }
                bindEntries(files.map { BrowserEntry.PlaylistFile(it, "${it.name}\n${it.parent ?: ""}") })
            }
        }
    }

    private fun listDirectoryEntries(dir: File?, isTr: Boolean): List<BrowserEntry> {
        val roots = storageRoots()
        val out = ArrayList<BrowserEntry>()
        if (dir == null) {
            for (r in roots) {
                out.add(BrowserEntry.Folder(r, "[Depolama] ${r.name} (${r.absolutePath})"))
            }
            return out
        }

        val isRoot = roots.any { it.absolutePath == dir.absolutePath }
        val parent = if (isRoot) null else dir.parentFile?.takeIf { it.canRead() }
        out.add(
            BrowserEntry.Parent(
                parent,
                if (parent == null) {
                    if (isTr) ".. (Depolama Kökleri)" else ".. (Storage Roots)"
                } else {
                    if (isTr) ".. (Üst Klasör)" else ".. (Parent Folder)"
                }
            )
        )

        val children = dir.listFiles()?.filter { !it.name.startsWith(".") } ?: emptyList()
        children.filter { it.isDirectory && it.canRead() }
            .sortedBy { it.name.lowercase() }
            .forEach { d ->
                out.add(BrowserEntry.Folder(d, "[Klasör] ${d.name}"))
            }

        children.filter {
            it.isFile && it.canRead() &&
                (it.name.endsWith(".m3u", true) || it.name.endsWith(".m3u8", true))
        }
            .sortedBy { it.name.lowercase() }
            .forEach { f ->
                out.add(BrowserEntry.PlaylistFile(f, f.name))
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
        val input = EditText(context).apply {
            hint = "https://.../playlist.m3u"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
        }
        val urlDialog = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setTitle(if (isTr) "M3U URL Adresi" else "M3U Playlist URL")
            .setView(input)
            .setPositiveButton(if (isTr) "Yükle" else "Load", null)
            .setNegativeButton(if (isTr) "İptal" else "Cancel", null)
            .create()
        activeUrlDialog = urlDialog
        urlDialog.setOnDismissListener {
            if (activeUrlDialog === urlDialog) activeUrlDialog = null
        }
        urlDialog.show()

        val loadBtn = urlDialog.getButton(AlertDialog.BUTTON_POSITIVE)
        loadBtn.setOnClickListener {
            val url = input.text?.toString()?.trim().orEmpty()
            val parsed = runCatching { Uri.parse(url) }.getOrNull()
            val scheme = parsed?.scheme?.lowercase()
            val host = parsed?.host
            if ((scheme != "http" && scheme != "https") || host.isNullOrBlank()) {
                Toast.makeText(
                    context,
                    if (isTr) "Geçerli http:// veya https:// adresi girin." else "Enter a valid http:// or https:// URL.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            loadBtn.isEnabled = false
            scope.launch {
                val count = withContext(Dispatchers.IO) {
                    runCatching { store.saveFromUrl(url) }.getOrDefault(0)
                }
                if (!urlDialog.isShowing) return@launch
                loadBtn.isEnabled = true
                if (count > 0) {
                    urlDialog.dismiss()
                    onLoaded(count)
                } else {
                    Toast.makeText(
                        context,
                        if (isTr) "Liste indirilemedi veya boş." else "Failed to load playlist or empty.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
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
