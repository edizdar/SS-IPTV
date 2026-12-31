package tr.dizdar.ssiptv.ui

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import tr.dizdar.ssiptv.R
import tr.dizdar.ssiptv.livetv.LiveTvChannel
import tr.dizdar.ssiptv.livetv.LiveTvCountry
import tr.dizdar.ssiptv.playlist.M3uChannel

/**
 * Compact translucent left side-drawer channel list shown over live playback.
 * Supports single-line dense rows, safe Back dismissal, and multi-source switching.
 */
object LiveTvSideDrawer {
    private var activeDialog: Dialog? = null
    private var activeSourceDialog: AlertDialog? = null

    fun dismissIfShowing() {
        runCatching { activeSourceDialog?.dismiss() }
        activeSourceDialog = null
        runCatching { activeDialog?.dismiss() }
        activeDialog = null
    }

    fun show(
        context: Context,
        country: LiveTvCountry,
        channels: List<LiveTvChannel>,
        currentIndex: Int,
        currentSourceIndex: Int = 0,
        onSelectChannel: (channelIndex: Int, sourceIndex: Int) -> Unit,
        onOpenCountries: () -> Unit,
        onDismiss: () -> Unit = {}
    ) {
        dismissIfShowing()
        val isTr = AppLanguage.current(context) == AppLanguage.TR
        val padH = TvUiTheme.dp(context, 10)
        val padV = TvUiTheme.dp(context, 12)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.side_drawer_bg)
            setPadding(padH, padV, padH, padV)
        }

        // Compact header row
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(TvUiTheme.dp(context, 4), 0, 0, TvUiTheme.dp(context, 8))
        }

        val titleCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(context).apply {
            text = country.name
            textSize = 15.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TvUiTheme.TEXT_PRIMARY)
            maxLines = 1
        })
        titleCol.addView(TextView(context).apply {
            text = if (isTr) "${channels.size} kanal" else "${channels.size} ch"
            textSize = 11f
            setTextColor(TvUiTheme.TEXT_SECONDARY)
            maxLines = 1
        })

        var dialogRef: Dialog? = null

        val countriesBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "Ülkeler" else "Countries",
            selected = false,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                TvUiTheme.dp(context, 32)
            ).apply { marginStart = TvUiTheme.dp(context, 8) }
            setOnClickListener {
                dialogRef?.dismiss()
                onOpenCountries()
            }
        }

        headerRow.addView(titleCol)
        headerRow.addView(countriesBtn)
        root.addView(headerRow)

        root.addView(View(context).apply {
            setBackgroundColor(Color.parseColor("#26FFFFFF"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                TvUiTheme.dp(context, 1)
            ).apply { bottomMargin = TvUiTheme.dp(context, 6) }
        })

        val listView = ListView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            divider = null
            dividerHeight = TvUiTheme.dp(context, 1)
            isFocusable = true
            choiceMode = ListView.CHOICE_MODE_SINGLE
            isDrawSelectorOnTop = false
            selector = ContextCompat.getDrawable(context, R.drawable.list_item_selector)
            cacheColorHint = Color.TRANSPARENT
            isVerticalScrollBarEnabled = false
        }

        listView.adapter = object : BaseAdapter() {
            override fun getCount(): Int = channels.size
            override fun getItem(position: Int): LiveTvChannel = channels[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val ch = channels[position]
                val isActive = position == currentIndex
                val sourceBadge = if (ch.streamUrls.size > 1) {
                    if (isActive) {
                        "${currentSourceIndex + 1}/${ch.streamUrls.size}"
                    } else {
                        if (isTr) "${ch.streamUrls.size} kayn." else "${ch.streamUrls.size} src"
                    }
                } else {
                    null
                }
                return bindCompactRow(
                    context = context,
                    convertView = convertView,
                    number = "${position + 1}",
                    title = ch.name,
                    badge = sourceBadge,
                    isActive = isActive
                )
            }
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            if (position !in channels.indices) return@setOnItemClickListener
            val ch = channels[position]
            val nextSource = if (position == currentIndex && ch.streamUrls.size > 1) {
                (currentSourceIndex + 1) % ch.streamUrls.size
            } else {
                0
            }
            dialogRef?.dismiss()
            onSelectChannel(position, nextSource)
        }

        listView.setOnItemLongClickListener { _, _, position, _ ->
            val ch = channels.getOrNull(position) ?: return@setOnItemLongClickListener false
            if (ch.streamUrls.size <= 1) return@setOnItemLongClickListener false
            showSourcePicker(
                context = context,
                channel = ch,
                activeSource = if (position == currentIndex) currentSourceIndex else 0,
                isTr = isTr
            ) { chosenSource ->
                dialogRef?.dismiss()
                onSelectChannel(position, chosenSource)
            }
            true
        }

        listView.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                dialogRef?.dismiss()
                true
            } else {
                false
            }
        }

        root.addView(listView)

        root.addView(TextView(context).apply {
            text = if (isTr) {
                "OK: Aç / Kaynak  •  Uzun OK: Seç  •  Geri: Gizle"
            } else {
                "OK: Play / Src  •  Hold: Pick  •  Back: Hide"
            }
            textSize = 10.5f
            setTextColor(TvUiTheme.TEXT_MUTED)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(TvUiTheme.dp(context, 4), TvUiTheme.dp(context, 6), 0, 0)
        })

        dialogRef = Dialog(context, R.style.Theme_SSIPTV_Dialog).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(root)
            setCanceledOnTouchOutside(true)
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    if (event.action == KeyEvent.ACTION_UP) {
                        dismiss()
                    }
                    true
                } else {
                    false
                }
            }
            window?.let { win ->
                win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                win.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
                win.setBackgroundDrawableResource(android.R.color.transparent)
                win.decorView.setPadding(0, 0, 0, 0)
                val dm = context.resources.displayMetrics
                val drawerWidth = (dm.widthPixels * 0.34f).toInt()
                    .coerceIn(TvUiTheme.dp(context, 280), TvUiTheme.dp(context, 400))
                val lp = win.attributes
                lp.gravity = Gravity.START or Gravity.TOP
                lp.width = drawerWidth
                lp.height = WindowManager.LayoutParams.MATCH_PARENT
                lp.x = 0
                lp.y = 0
                win.attributes = lp
            }
        }
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            if (activeDialog === dialogRef) activeDialog = null
            onDismiss()
        }
        dialogRef.show()

        val safeIdx = currentIndex.coerceIn(0, (channels.size - 1).coerceAtLeast(0))
        listView.post {
            listView.setSelection(safeIdx)
            listView.setItemChecked(safeIdx, true)
            listView.requestFocus()
        }
    }

    fun showLocal(
        context: Context,
        playlistName: String,
        channels: List<M3uChannel>,
        currentIndex: Int,
        onSelectChannel: (Int) -> Unit,
        onOpenFullGrid: () -> Unit,
        onDismiss: () -> Unit = {}
    ) {
        dismissIfShowing()
        val isTr = AppLanguage.current(context) == AppLanguage.TR
        val padH = TvUiTheme.dp(context, 10)
        val padV = TvUiTheme.dp(context, 12)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.side_drawer_bg)
            setPadding(padH, padV, padH, padV)
        }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(TvUiTheme.dp(context, 4), 0, 0, TvUiTheme.dp(context, 8))
        }

        val titleCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(context).apply {
            text = playlistName
            textSize = 15.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TvUiTheme.TEXT_PRIMARY)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        titleCol.addView(TextView(context).apply {
            text = if (isTr) "${channels.size} kanal" else "${channels.size} ch"
            textSize = 11f
            setTextColor(TvUiTheme.TEXT_SECONDARY)
            maxLines = 1
        })

        var dialogRef: Dialog? = null

        val gridBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "Izgara" else "Grid",
            selected = false,
            compact = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                TvUiTheme.dp(context, 32)
            ).apply { marginStart = TvUiTheme.dp(context, 8) }
            setOnClickListener {
                dialogRef?.dismiss()
                onOpenFullGrid()
            }
        }

        headerRow.addView(titleCol)
        headerRow.addView(gridBtn)
        root.addView(headerRow)

        root.addView(View(context).apply {
            setBackgroundColor(Color.parseColor("#26FFFFFF"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                TvUiTheme.dp(context, 1)
            ).apply { bottomMargin = TvUiTheme.dp(context, 6) }
        })

        val listView = ListView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            divider = null
            dividerHeight = TvUiTheme.dp(context, 1)
            isFocusable = true
            choiceMode = ListView.CHOICE_MODE_SINGLE
            isDrawSelectorOnTop = false
            selector = ContextCompat.getDrawable(context, R.drawable.list_item_selector)
            cacheColorHint = Color.TRANSPARENT
            isVerticalScrollBarEnabled = false
        }

        listView.adapter = object : BaseAdapter() {
            override fun getCount(): Int = channels.size
            override fun getItem(position: Int): M3uChannel = channels[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val ch = channels[position]
                return bindCompactRow(
                    context = context,
                    convertView = convertView,
                    number = "${position + 1}",
                    title = ch.name,
                    badge = ch.group.ifBlank { null },
                    isActive = position == currentIndex
                )
            }
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            if (position !in channels.indices) return@setOnItemClickListener
            dialogRef?.dismiss()
            onSelectChannel(position)
        }

        listView.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                dialogRef?.dismiss()
                true
            } else {
                false
            }
        }

        root.addView(listView)

        root.addView(TextView(context).apply {
            text = if (isTr) {
                "OK: Aç  •  Sağ / Geri: Gizle"
            } else {
                "OK: Play  •  Right / Back: Hide"
            }
            textSize = 10.5f
            setTextColor(TvUiTheme.TEXT_MUTED)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(TvUiTheme.dp(context, 4), TvUiTheme.dp(context, 6), 0, 0)
        })

        dialogRef = Dialog(context, R.style.Theme_SSIPTV_Dialog).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(root)
            setCanceledOnTouchOutside(true)
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    if (event.action == KeyEvent.ACTION_UP) {
                        dismiss()
                    }
                    true
                } else {
                    false
                }
            }
            window?.let { win ->
                win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                win.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
                win.setBackgroundDrawableResource(android.R.color.transparent)
                win.decorView.setPadding(0, 0, 0, 0)
                val dm = context.resources.displayMetrics
                val drawerWidth = (dm.widthPixels * 0.34f).toInt()
                    .coerceIn(TvUiTheme.dp(context, 280), TvUiTheme.dp(context, 400))
                val lp = win.attributes
                lp.gravity = Gravity.START or Gravity.TOP
                lp.width = drawerWidth
                lp.height = WindowManager.LayoutParams.MATCH_PARENT
                lp.x = 0
                lp.y = 0
                win.attributes = lp
            }
        }
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            if (activeDialog === dialogRef) activeDialog = null
            onDismiss()
        }
        dialogRef.show()

        val safeIdx = currentIndex.coerceIn(0, (channels.size - 1).coerceAtLeast(0))
        listView.post {
            listView.setSelection(safeIdx)
            listView.setItemChecked(safeIdx, true)
            listView.requestFocus()
        }
    }

    fun showSourcePicker(
        context: Context,
        channel: LiveTvChannel,
        activeSource: Int,
        isTr: Boolean,
        onPick: (Int) -> Unit
    ) {
        runCatching { activeSourceDialog?.dismiss() }
        val root = TvUiTheme.createDialogRoot(context, padDp = 16)
        root.addView(
            TvUiTheme.createHeader(
                context = context,
                title = channel.name,
                subtitle = if (isTr) "Yayın kaynağı seçin" else "Select stream source",
                badge = "${channel.streamUrls.size}"
            )
        )

        var srcDialog: AlertDialog? = null
        val gap = TvUiTheme.dp(context, 8)
        channel.streamUrls.forEachIndexed { idx, _ ->
            val label = if (isTr) "Kaynak ${idx + 1}" else "Source ${idx + 1}"
            val btn = TvUiTheme.createActionButton(
                context = context,
                label = if (idx == activeSource) "$label  •" else label,
                selected = idx == activeSource,
                compact = true
            ).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    TvUiTheme.dp(context, 38)
                ).apply { topMargin = gap }
                setOnClickListener {
                    srcDialog?.dismiss()
                    onPick(idx)
                }
            }
            root.addView(btn)
        }

        root.addView(
            TvUiTheme.createFooterRow(
                context = context,
                buttons = listOf((if (isTr) "Vazgeç" else "Cancel") to { srcDialog?.dismiss() })
            )
        )

        srcDialog = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(root)
            .create()
        activeSourceDialog = srcDialog
        srcDialog.setOnDismissListener {
            if (activeSourceDialog === srcDialog) activeSourceDialog = null
        }
        srcDialog.show()
        TvUiTheme.applyDialogWidth(srcDialog, context, wide = false)
    }

    private fun bindCompactRow(
        context: Context,
        convertView: View?,
        number: String,
        title: String,
        badge: String?,
        isActive: Boolean
    ): View {
        val holder: CompactRowHolder
        val view: LinearLayout
        if (convertView is LinearLayout && convertView.tag is CompactRowHolder) {
            view = convertView
            holder = convertView.tag as CompactRowHolder
        } else {
            view = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(
                    TvUiTheme.dp(context, 10),
                    TvUiTheme.dp(context, 6),
                    TvUiTheme.dp(context, 10),
                    TvUiTheme.dp(context, 6)
                )
            }
            val dot = TvUiTheme.createDot(context, TvUiTheme.ACCENT_TEAL, sizeDp = 6).apply {
                layoutParams = LinearLayout.LayoutParams(
                    TvUiTheme.dp(context, 6),
                    TvUiTheme.dp(context, 6)
                ).apply { marginEnd = TvUiTheme.dp(context, 6) }
            }
            val numView = TextView(context).apply {
                textSize = 11.5f
                setTextColor(TvUiTheme.TEXT_MUTED)
                minWidth = TvUiTheme.dp(context, 26)
                maxLines = 1
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = TvUiTheme.dp(context, 6) }
            }
            val titleView = TextView(context).apply {
                textSize = 13.5f
                setTextColor(TvUiTheme.TEXT_PRIMARY)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val badgeView = TvUiTheme.createBadge(context, "", active = false).apply {
                textSize = 10f
                setPadding(TvUiTheme.dp(context, 6), TvUiTheme.dp(context, 2), TvUiTheme.dp(context, 6), TvUiTheme.dp(context, 2))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = TvUiTheme.dp(context, 6) }
            }
            view.addView(dot)
            view.addView(numView)
            view.addView(titleView)
            view.addView(badgeView)
            holder = CompactRowHolder(dot, numView, titleView, badgeView)
            view.tag = holder
        }

        holder.dot.visibility = if (isActive) View.VISIBLE else View.GONE
        holder.number.text = number
        holder.number.setTextColor(if (isActive) TvUiTheme.ACCENT_TEAL else TvUiTheme.TEXT_MUTED)
        holder.title.text = title
        holder.title.setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)

        if (!badge.isNullOrBlank()) {
            holder.badge.text = badge
            holder.badge.visibility = View.VISIBLE
            holder.badge.setTextColor(if (isActive) TvUiTheme.ACCENT_TEAL else TvUiTheme.TEXT_SECONDARY)
            (holder.badge.background as? GradientDrawable)?.setColor(
                if (isActive) TvUiTheme.BADGE_ACTIVE_BG else TvUiTheme.BADGE_BG
            )
        } else {
            holder.badge.visibility = View.GONE
        }

        return view
    }

    private class CompactRowHolder(
        val dot: View,
        val number: TextView,
        val title: TextView,
        val badge: TextView
    )
}
