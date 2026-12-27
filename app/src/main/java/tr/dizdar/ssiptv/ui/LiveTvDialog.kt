package tr.dizdar.ssiptv.ui

import android.content.Context
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import tr.dizdar.ssiptv.R
import tr.dizdar.ssiptv.livetv.FamelackRepository
import tr.dizdar.ssiptv.livetv.LiveTvChannel
import tr.dizdar.ssiptv.livetv.LiveTvCountry
import java.util.Locale

/**
 * Full-grid SS IPTV-style Live TV browser:
 * Step 1: Countries Grid (4 columns on TV, 2 on phone)
 * Step 2: Channels Grid for the selected country (4 columns on TV, 2 on phone)
 */
object LiveTvDialog {
    private var activeDialog: AlertDialog? = null

    private enum class ViewMode { COUNTRIES, CHANNELS }

    fun dismissIfShowing() {
        runCatching { activeDialog?.dismiss() }
        activeDialog = null
    }

    fun show(
        context: Context,
        scope: CoroutineScope,
        initialCountryCode: String = FamelackRepository.getLastCountryCode(context),
        selectedChannelIndex: Int = 0,
        startInChannels: Boolean = false,
        onPlayChannel: (LiveTvCountry, List<LiveTvChannel>, Int) -> Unit,
        onDismiss: () -> Unit = {}
    ) {
        dismissIfShowing()
        val isTr = AppLanguage.current(context) == AppLanguage.TR
        val screenWidthDp = context.resources.displayMetrics.widthPixels / context.resources.displayMetrics.density
        val numColumns = if (screenWidthDp >= 720f) 4 else 2
        val gap = TvUiTheme.dp(context, 10)
        val panelPad = TvUiTheme.dp(context, 10)

        val root = TvUiTheme.createDialogRoot(context, padDp = 18)

        // Header row (dynamic title/badge + back button in Channels step)
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val backToCountriesBtn = TvUiTheme.createActionButton(
            context,
            if (isTr) "← Ülkeler" else "← Countries",
            selected = false,
            compact = true
        ).apply {
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                TvUiTheme.dp(context, 36)
            ).apply { marginEnd = TvUiTheme.dp(context, 10) }
        }
        val titleCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val titleView = TextView(context).apply {
            text = if (isTr) "Canlı TV — Ülkeler" else "Live TV — Countries"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(TvUiTheme.TEXT_PRIMARY)
        }
        val subtitleView = TextView(context).apply {
            text = if (isTr) "Ülke seçip kanalları ızgarada görün" else "Select a country to browse channels"
            textSize = 12f
            setTextColor(TvUiTheme.TEXT_SECONDARY)
        }
        titleCol.addView(titleView)
        titleCol.addView(subtitleView)

        val quickLastBtn = TvUiTheme.createActionButton(
            context,
            initialCountryCode.uppercase(Locale.US),
            selected = true,
            compact = true
        ).apply {
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                TvUiTheme.dp(context, 34)
            ).apply { marginEnd = TvUiTheme.dp(context, 8) }
        }
        val countBadge = TvUiTheme.createBadge(context, "...", active = true)

        headerRow.addView(backToCountriesBtn)
        headerRow.addView(titleCol)
        headerRow.addView(quickLastBtn)
        headerRow.addView(countBadge)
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
            hintText = if (isTr) "Ülke ara..." else "Search country...",
            clearLabel = "✕"
        )
        val (searchBox, clearBtn) = searchPair
        root.addView(searchRow)

        val gridHeight = (context.resources.displayMetrics.heightPixels * 0.56)
            .toInt()
            .coerceAtLeast(TvUiTheme.dp(context, 260))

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
            text = if (isTr) "Ülkeler yükleniyor..." else "Loading countries..."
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

        var mode = ViewMode.COUNTRIES
        var allCountries: List<LiveTvCountry> = emptyList()
        var visibleCountries: List<LiveTvCountry> = emptyList()
        var allChannels: List<LiveTvChannel> = emptyList()
        var visibleChannels: List<LiveTvChannel> = emptyList()
        var activeCountry: LiveTvCountry = LiveTvCountry(
            code = initialCountryCode.uppercase(Locale.US),
            name = initialCountryCode.uppercase(Locale.US),
            channelCount = 0
        )
        var loadAllJob: Job? = null
        var channelJob: Job? = null
        var dialogRef: AlertDialog? = null

        val countryAdapter = object : BaseAdapter() {
            override fun getCount(): Int = visibleCountries.size
            override fun getItem(position: Int): LiveTvCountry = visibleCountries[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val c = visibleCountries[position]
                val isSelected = c.code.equals(activeCountry.code, ignoreCase = true)
                return TvUiTheme.createOrBindGridCard(
                    context = context,
                    convertView = convertView,
                    topLeftBadge = c.code,
                    topRightBadge = if (isTr) "${c.channelCount} kanal" else "${c.channelCount} ch",
                    title = c.name,
                    subtitle = null,
                    isActive = isSelected,
                    minHeightDp = 76
                )
            }
        }

        val channelAdapter = object : BaseAdapter() {
            override fun getCount(): Int = visibleChannels.size
            override fun getItem(position: Int): LiveTvChannel = visibleChannels[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val ch = visibleChannels[position]
                val backupBadge = if (ch.streamUrls.size > 1) {
                    if (isTr) "${ch.streamUrls.size} kaynak" else "${ch.streamUrls.size} src"
                } else {
                    null
                }
                val isCurrent = ch.countryCode.equals(initialCountryCode, ignoreCase = true) &&
                    position == selectedChannelIndex &&
                    searchBox.text.isNullOrBlank()
                return TvUiTheme.createOrBindGridCard(
                    context = context,
                    convertView = convertView,
                    topLeftBadge = "#${position + 1}",
                    topRightBadge = backupBadge,
                    title = ch.name,
                    subtitle = activeCountry.name,
                    isActive = isCurrent,
                    minHeightDp = 84
                )
            }
        }

        fun applyCountryFilter(query: String, focusGrid: Boolean) {
            val q = query.trim().lowercase(Locale.US)
            visibleCountries = if (q.isEmpty()) {
                allCountries
            } else {
                allCountries.filter {
                    it.name.lowercase(Locale.US).contains(q) || it.code.lowercase(Locale.US).contains(q)
                }
            }
            countBadge.text = if (isTr) "${visibleCountries.size} ülke" else "${visibleCountries.size} countries"
            if (visibleCountries.isEmpty()) {
                gridView.visibility = View.GONE
                statusView.visibility = View.VISIBLE
                statusView.text = if (isTr) "Aramayla eşleşen ülke yok." else "No countries match your filter."
                return
            }
            statusView.visibility = View.GONE
            gridView.visibility = View.VISIBLE
            if (gridView.adapter !== countryAdapter) {
                gridView.adapter = countryAdapter
            } else {
                countryAdapter.notifyDataSetChanged()
            }
            if (focusGrid) {
                val idx = visibleCountries.indexOfFirst { it.code.equals(activeCountry.code, ignoreCase = true) }.coerceAtLeast(0)
                gridView.post {
                    gridView.setSelection(idx)
                    gridView.requestFocus()
                }
            }
        }

        fun applyChannelFilter(query: String, focusGrid: Boolean, desiredIndex: Int = 0) {
            val q = query.trim().lowercase(Locale.US)
            visibleChannels = if (q.isEmpty()) {
                allChannels
            } else {
                allChannels.filter { it.name.lowercase(Locale.US).contains(q) }
            }
            countBadge.text = if (isTr) "${visibleChannels.size} kanal" else "${visibleChannels.size} ch"
            if (visibleChannels.isEmpty()) {
                gridView.visibility = View.GONE
                statusView.visibility = View.VISIBLE
                statusView.text = if (allChannels.isEmpty()) {
                    if (isTr) "Bu ülkede doğrudan yayın bulunamadı." else "No direct streams found for this country."
                } else {
                    if (isTr) "Aramayla eşleşen kanal yok." else "No channels match your filter."
                }
                return
            }
            statusView.visibility = View.GONE
            gridView.visibility = View.VISIBLE
            if (gridView.adapter !== channelAdapter) {
                gridView.adapter = channelAdapter
            } else {
                channelAdapter.notifyDataSetChanged()
            }
            if (focusGrid) {
                val safeIdx = desiredIndex.coerceIn(0, visibleChannels.lastIndex)
                gridView.post {
                    gridView.setSelection(safeIdx)
                    gridView.requestFocus()
                }
            }
        }

        fun showCountriesGrid(focusGrid: Boolean) {
            mode = ViewMode.COUNTRIES
            channelJob?.cancel()
            backToCountriesBtn.visibility = View.GONE
            titleView.text = if (isTr) "Canlı TV — Ülkeler" else "Live TV — Countries"
            subtitleView.text = if (isTr) "Ülke seçip kanalları ızgarada görün" else "Select a country to browse channels"
            searchBox.hint = if (isTr) "Ülke ara..." else "Search country..."
            if (allCountries.any { it.code.equals(activeCountry.code, ignoreCase = true) }) {
                quickLastBtn.text = if (isTr) "Son: ${activeCountry.name} ›" else "Last: ${activeCountry.name} ›"
                quickLastBtn.visibility = View.VISIBLE
            } else {
                quickLastBtn.visibility = View.GONE
            }
            searchBox.setText("")
            applyCountryFilter("", focusGrid)
        }

        fun openCountryChannels(country: LiveTvCountry, forceRefresh: Boolean = false, initialIdx: Int = 0) {
            mode = ViewMode.CHANNELS
            activeCountry = country
            FamelackRepository.saveLastCountryCode(context, country.code)
            backToCountriesBtn.visibility = View.VISIBLE
            quickLastBtn.visibility = View.GONE
            titleView.text = country.name
            subtitleView.text = if (isTr) "Canlı kanal ızgarası • İzlemek için seçin" else "Live channel grid • Select to watch"
            searchBox.hint = if (isTr) "Kanal ara..." else "Search channel..."
            searchBox.setText("")
            countBadge.text = country.code

            channelJob?.cancel()
            gridView.visibility = View.GONE
            statusView.visibility = View.VISIBLE
            statusView.text = if (isTr) "${country.name} kanalları yükleniyor..." else "Loading ${country.name} channels..."

            channelJob = scope.launch {
                val result = runCatching { FamelackRepository.getChannels(country.code, forceRefresh) }
                if (dialogRef?.isShowing != true || mode != ViewMode.CHANNELS) return@launch
                result.onSuccess { loaded ->
                    allChannels = loaded
                    applyChannelFilter(searchBox.text?.toString().orEmpty(), focusGrid = true, desiredIndex = initialIdx)
                }.onFailure { err ->
                    allChannels = emptyList()
                    visibleChannels = emptyList()
                    gridView.visibility = View.GONE
                    statusView.visibility = View.VISIBLE
                    statusView.text = if (isTr) {
                        "Kanallar yüklenemedi (${err.message ?: "ağ hatası"})."
                    } else {
                        "Failed to load channels (${err.message ?: "network error"})."
                    }
                }
            }
        }

        fun loadCountries(forceRefresh: Boolean, jumpToCountryAfter: Boolean) {
            loadAllJob?.cancel()
            countBadge.text = "..."
            statusView.visibility = View.VISIBLE
            statusView.text = if (isTr) "Ülkeler yükleniyor..." else "Loading countries..."
            gridView.visibility = View.GONE
            loadAllJob = scope.launch {
                val result = runCatching { FamelackRepository.getCountries(forceRefresh) }
                if (dialogRef?.isShowing != true) return@launch
                result.onSuccess { list ->
                    allCountries = list
                    val matched = list.firstOrNull { it.code.equals(activeCountry.code, ignoreCase = true) }
                        ?: list.firstOrNull { it.code == "TR" }
                        ?: list.firstOrNull()
                    if (matched != null) activeCountry = matched

                    if (jumpToCountryAfter && matched != null) {
                        openCountryChannels(matched, forceRefresh = forceRefresh, initialIdx = selectedChannelIndex)
                    } else {
                        showCountriesGrid(focusGrid = true)
                    }
                }.onFailure { err ->
                    countBadge.text = "!"
                    statusView.text = if (isTr) {
                        "Ülke listesi yüklenemedi (${err.message ?: "ağ hatası"})."
                    } else {
                        "Failed to load countries (${err.message ?: "network error"})."
                    }
                }
            }
        }

        backToCountriesBtn.setOnClickListener { showCountriesGrid(focusGrid = true) }
        quickLastBtn.setOnClickListener {
            val matched = allCountries.firstOrNull { it.code.equals(activeCountry.code, ignoreCase = true) }
            if (matched != null) openCountryChannels(matched, forceRefresh = false, initialIdx = 0)
        }

        gridView.setOnItemClickListener { _, _, position, _ ->
            if (mode == ViewMode.COUNTRIES) {
                val picked = visibleCountries.getOrNull(position) ?: return@setOnItemClickListener
                openCountryChannels(picked, forceRefresh = false, initialIdx = 0)
            } else {
                val chosenList = visibleChannels.toList()
                val chosenCountry = activeCountry
                if (position in chosenList.indices) {
                    dialogRef?.dismiss()
                    onPlayChannel(chosenCountry, chosenList, position)
                }
            }
        }

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString().orEmpty()
                clearBtn.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                if (mode == ViewMode.COUNTRIES && allCountries.isNotEmpty()) {
                    applyCountryFilter(q, focusGrid = false)
                } else if (mode == ViewMode.CHANNELS && allChannels.isNotEmpty()) {
                    applyChannelFilter(q, focusGrid = false)
                }
            }
        })

        val footer = TvUiTheme.createFooterRow(
            context = context,
            hint = if (isTr) "OK: Seç / İzle  •  Geri: Ülkelere dön" else "OK: Select / Watch  •  Back: Countries",
            buttons = listOf(
                (if (isTr) "Yenile" else "Refresh") to {
                    if (mode == ViewMode.CHANNELS) {
                        openCountryChannels(activeCountry, forceRefresh = true, initialIdx = 0)
                    } else {
                        loadCountries(forceRefresh = true, jumpToCountryAfter = false)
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
        dialogRef.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP && mode == ViewMode.CHANNELS) {
                showCountriesGrid(focusGrid = true)
                true
            } else {
                false
            }
        }
        dialogRef.setOnDismissListener {
            loadAllJob?.cancel()
            channelJob?.cancel()
            if (activeDialog === dialogRef) activeDialog = null
            onDismiss()
        }
        dialogRef.show()
        TvUiTheme.applyDialogWidth(dialogRef, context, wide = true, fullGrid = true)
        searchBox.clearFocus()
        loadCountries(forceRefresh = false, jumpToCountryAfter = startInChannels)
    }
}
