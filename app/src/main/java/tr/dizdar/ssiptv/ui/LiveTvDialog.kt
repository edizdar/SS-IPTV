package tr.dizdar.ssiptv.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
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
 * Two-pane TV D-pad & touch friendly dialog for browsing worldwide Live TV
 * countries and channels from Famelack.
 */
object LiveTvDialog {
    private var activeDialog: AlertDialog? = null

    fun dismissIfShowing() {
        runCatching { activeDialog?.dismiss() }
        activeDialog = null
    }

    fun show(
        context: Context,
        scope: CoroutineScope,
        initialCountryCode: String = FamelackRepository.getLastCountryCode(context),
        selectedChannelIndex: Int = 0,
        onPlayChannel: (LiveTvCountry, List<LiveTvChannel>, Int) -> Unit
    ) {
        dismissIfShowing()
        val isTr = AppLanguage.current(context) == AppLanguage.TR
        val density = context.resources.displayMetrics.density
        val pad = (16 * density).toInt()
        val gap = (8 * density).toInt()
        val rowPadV = (9 * density).toInt()
        val rowPadH = (12 * density).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleView = TextView(context).apply {
            text = if (isTr) "Canlı TV İzle — Dünya Kanalları" else "Watch Live TV — World Channels"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F8FAFC"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val subtitleView = TextView(context).apply {
            text = if (isTr) "Yükleniyor..." else "Loading..."
            textSize = 12f
            setTextColor(Color.parseColor("#38BDF8"))
        }
        headerRow.addView(titleView)
        headerRow.addView(subtitleView)
        root.addView(headerRow)

        val searchBox = EditText(context).apply {
            hint = if (isTr) "Kanal veya ülke ara..." else "Search channel or country..."
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.WHITE)
            textSize = 14f
            setSingleLine(true)
            setPadding(rowPadH, rowPadV, rowPadH, rowPadV)
            setBackgroundResource(R.drawable.menu_btn_bg)
            isFocusable = true
            isFocusableInTouchMode = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = gap
                bottomMargin = gap
            }
        }
        root.addView(searchBox)

        val listHeight = (context.resources.displayMetrics.heightPixels * 0.54).toInt().coerceAtLeast(260)
        val splitRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                listHeight
            )
        }

        val countryId = View.generateViewId()
        val channelId = View.generateViewId()

        // Left pane: Countries
        val leftPane = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.38f).apply {
                marginEnd = gap
            }
        }
        leftPane.addView(TextView(context).apply {
            text = if (isTr) "Ülkeler" else "Countries"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(0, 0, 0, gap / 2)
        })
        val countryListView = ListView(context).apply {
            id = countryId
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            divider = null
            dividerHeight = gap / 3
            isFocusable = true
            choiceMode = ListView.CHOICE_MODE_SINGLE
            isDrawSelectorOnTop = false
            selector = ContextCompat.getDrawable(context, R.drawable.list_item_selector)
            nextFocusRightId = channelId
        }
        leftPane.addView(countryListView)
        splitRow.addView(leftPane)

        // Right pane: Channels
        val rightPane = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.62f)
        }
        rightPane.addView(TextView(context).apply {
            text = if (isTr) "Kanallar" else "Channels"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(0, 0, 0, gap / 2)
        })
        val channelStatusView = TextView(context).apply {
            text = if (isTr) "Kanallar yükleniyor..." else "Loading channels..."
            textSize = 14f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, gap, 0, gap)
        }
        val channelListView = ListView(context).apply {
            id = channelId
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            divider = null
            dividerHeight = gap / 3
            visibility = View.GONE
            isFocusable = true
            choiceMode = ListView.CHOICE_MODE_SINGLE
            isDrawSelectorOnTop = false
            selector = ContextCompat.getDrawable(context, R.drawable.list_item_selector)
            nextFocusLeftId = countryId
        }
        rightPane.addView(channelStatusView)
        rightPane.addView(channelListView)
        splitRow.addView(rightPane)
        root.addView(splitRow)

        var allCountries: List<LiveTvCountry> = emptyList()
        var visibleCountries: List<LiveTvCountry> = emptyList()
        var allChannels: List<LiveTvChannel> = emptyList()
        var visibleChannels: List<LiveTvChannel> = emptyList()
        var activeCountry: LiveTvCountry = LiveTvCountry(
            code = initialCountryCode.uppercase(Locale.US),
            name = initialCountryCode.uppercase(Locale.US),
            channelCount = 0
        )
        var channelJob: Job? = null
        var dialogRef: AlertDialog? = null

        fun makeListAdapter(items: List<String>): ArrayAdapter<String> =
            object : ArrayAdapter<String>(context, android.R.layout.simple_list_item_1, items) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val tv = super.getView(position, convertView, parent) as TextView
                    tv.setTextColor(Color.WHITE)
                    tv.setBackgroundColor(Color.TRANSPARENT)
                    tv.setPadding(rowPadH, rowPadV, rowPadH, rowPadV)
                    tv.textSize = 13.5f
                    return tv
                }
            }

        fun renderCountries(query: String) {
            val q = query.trim().lowercase(Locale.US)
            visibleCountries = if (q.isEmpty()) {
                allCountries
            } else {
                val filtered = allCountries.filter {
                    it.name.lowercase(Locale.US).contains(q) || it.code.lowercase(Locale.US).contains(q)
                }
                // Keep full list if filter only matches channels, not country names
                filtered.ifEmpty { allCountries }
            }
            val labels = visibleCountries.map { c ->
                val mark = if (c.code.equals(activeCountry.code, ignoreCase = true)) "✓ " else ""
                "$mark${c.code} • ${c.name} (${c.channelCount})"
            }
            countryListView.adapter = makeListAdapter(labels)
            val activeIdx = visibleCountries.indexOfFirst { it.code.equals(activeCountry.code, ignoreCase = true) }
            if (activeIdx >= 0) {
                countryListView.setSelection(activeIdx)
                countryListView.setItemChecked(activeIdx, true)
            }
        }

        fun renderChannels(query: String, focusList: Boolean, desiredIndex: Int = 0) {
            val q = query.trim().lowercase(Locale.US)
            visibleChannels = if (q.isEmpty()) {
                allChannels
            } else {
                allChannels.filter { it.name.lowercase(Locale.US).contains(q) }
            }
            subtitleView.text = if (isTr) {
                "${activeCountry.code} • ${activeCountry.name} — ${visibleChannels.size} kanal"
            } else {
                "${activeCountry.code} • ${activeCountry.name} — ${visibleChannels.size} ch"
            }

            if (visibleChannels.isEmpty()) {
                channelListView.visibility = View.GONE
                channelStatusView.visibility = View.VISIBLE
                channelStatusView.text = if (allChannels.isEmpty()) {
                    if (isTr) "Bu ülkede doğrudan yayın bulunamadı." else "No direct streams found for this country."
                } else {
                    if (isTr) "Aramayla eşleşen kanal yok." else "No channels match your filter."
                }
                return
            }

            channelStatusView.visibility = View.GONE
            channelListView.visibility = View.VISIBLE
            val labels = visibleChannels.mapIndexed { idx, ch ->
                "${idx + 1}. ${ch.name}"
            }
            channelListView.adapter = makeListAdapter(labels)
            val safeIdx = desiredIndex.coerceIn(0, visibleChannels.lastIndex)
            channelListView.post {
                channelListView.setSelection(safeIdx)
                channelListView.setItemChecked(safeIdx, true)
                if (focusList) {
                    channelListView.requestFocus()
                }
            }
        }

        fun loadCountryChannels(
            country: LiveTvCountry,
            forceRefresh: Boolean = false,
            focusChannelsAfter: Boolean = true,
            initialIdx: Int = 0
        ) {
            activeCountry = country
            FamelackRepository.saveLastCountryCode(context, country.code)
            renderCountries(searchBox.text?.toString().orEmpty())

            channelJob?.cancel()
            channelListView.visibility = View.GONE
            channelStatusView.visibility = View.VISIBLE
            channelStatusView.text = if (isTr) {
                "${country.name} kanalları yükleniyor..."
            } else {
                "Loading ${country.name} channels..."
            }
            subtitleView.text = "${country.code} • ${country.name}"

            channelJob = scope.launch {
                val result = runCatching {
                    FamelackRepository.getChannels(country.code, forceRefresh)
                }
                if (dialogRef?.isShowing != true) return@launch
                result.onSuccess { loaded ->
                    allChannels = loaded
                    renderChannels(searchBox.text?.toString().orEmpty(), focusChannelsAfter, initialIdx)
                }.onFailure { err ->
                    allChannels = emptyList()
                    visibleChannels = emptyList()
                    channelListView.visibility = View.GONE
                    channelStatusView.visibility = View.VISIBLE
                    channelStatusView.text = if (isTr) {
                        "Kanallar yüklenemedi (${err.message ?: "ağ hatası"})."
                    } else {
                        "Failed to load channels (${err.message ?: "network error"})."
                    }
                }
            }
        }

        fun loadAll(forceRefresh: Boolean) {
            subtitleView.text = if (isTr) "Ülkeler yükleniyor..." else "Loading countries..."
            scope.launch {
                val countriesResult = runCatching { FamelackRepository.getCountries(forceRefresh) }
                if (dialogRef?.isShowing != true) return@launch
                countriesResult.onSuccess { list ->
                    allCountries = list
                    val targetCode = if (forceRefresh) activeCountry.code else initialCountryCode
                    val matched = list.firstOrNull { it.code.equals(targetCode, ignoreCase = true) }
                        ?: list.firstOrNull { it.code == "TR" }
                        ?: list.firstOrNull()
                    if (matched != null) {
                        val initIdx = if (matched.code.equals(initialCountryCode, ignoreCase = true)) {
                            selectedChannelIndex
                        } else {
                            0
                        }
                        loadCountryChannels(
                            country = matched,
                            forceRefresh = forceRefresh,
                            focusChannelsAfter = true,
                            initialIdx = initIdx
                        )
                    } else {
                        renderCountries("")
                        channelStatusView.text = if (isTr) "Ülke bulunamadı." else "No countries found."
                    }
                }.onFailure { err ->
                    subtitleView.text = if (isTr) "Bağlantı hatası" else "Connection error"
                    channelStatusView.text = if (isTr) {
                        "Ülke listesi yüklenemedi (${err.message ?: "ağ hatası"})."
                    } else {
                        "Failed to load countries (${err.message ?: "network error"})."
                    }
                }
            }
        }

        countryListView.setOnItemClickListener { _, _, position, _ ->
            if (position in visibleCountries.indices) {
                val picked = visibleCountries[position]
                searchBox.setText("")
                loadCountryChannels(picked, forceRefresh = false, focusChannelsAfter = true, initialIdx = 0)
            }
        }

        channelListView.setOnItemClickListener { _, _, position, _ ->
            if (position in visibleChannels.indices) {
                val chosenList = visibleChannels.toList()
                val chosenCountry = activeCountry
                dialogRef?.dismiss()
                onPlayChannel(chosenCountry, chosenList, position)
            }
        }

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString().orEmpty()
                if (allCountries.isNotEmpty()) renderCountries(q)
                if (allChannels.isNotEmpty()) renderChannels(q, focusList = false)
            }
        })

        dialogRef = AlertDialog.Builder(context, R.style.Theme_SSIPTV_Dialog)
            .setView(root)
            .setNeutralButton(if (isTr) "Yenile" else "Refresh", null)
            .setNegativeButton(if (isTr) "Kapat" else "Close", null)
            .create()
        activeDialog = dialogRef
        dialogRef.setOnDismissListener {
            channelJob?.cancel()
            if (activeDialog === dialogRef) activeDialog = null
        }
        dialogRef.show()
        dialogRef.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener {
            loadAll(forceRefresh = true)
        }
        searchBox.clearFocus()
        loadAll(forceRefresh = false)
    }
}
