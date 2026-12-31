package tr.dizdar.ssiptv.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.TextViewCompat
import tr.dizdar.ssiptv.R

/**
 * Shared visual tokens and layout builders aligned with SS IPTV's matte dark charcoal
 * palette and muted teal accent. Keeps all added TV dialogs cohesive and uncluttered.
 */
object TvUiTheme {

    val TEXT_PRIMARY: Int = Color.parseColor("#F3F4F6")
    val TEXT_SECONDARY: Int = Color.parseColor("#9CA3AF")
    val TEXT_MUTED: Int = Color.parseColor("#6B7280")
    val ACCENT_TEAL: Int = Color.parseColor("#45C7C9")
    val ACCENT_TEAL_SOLID: Int = Color.parseColor("#149194")
    val DIVIDER: Int = Color.parseColor("#2B3038")
    val BADGE_BG: Int = Color.parseColor("#2A303A")
    val BADGE_ACTIVE_BG: Int = Color.parseColor("#1B4346")
    val STATUS_AMBER: Int = Color.parseColor("#D99B43")
    val STATUS_RED: Int = Color.parseColor("#D66868")

    fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    fun createDialogRoot(context: Context, padDp: Int = 20): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.dialog_bg)
            val p = dp(context, padDp)
            setPadding(p, p, p, dp(context, padDp - 2))
        }

    fun applyDialogWidth(dialog: AlertDialog, context: Context, wide: Boolean, fullGrid: Boolean = false) {
        val dm = context.resources.displayMetrics
        val maxDp = when {
            fullGrid -> 1120
            wide -> 920
            else -> 600
        }
        val fraction = when {
            fullGrid -> 0.94f
            wide -> 0.90f
            else -> 0.72f
        }
        val targetWidth = (dm.widthPixels * fraction).toInt().coerceAtMost(dp(context, maxDp))
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(targetWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    fun createHeader(
        context: Context,
        title: String,
        subtitle: String? = null,
        badge: String? = null,
        leading: View? = null
    ): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        if (leading != null) {
            row.addView(leading)
        }

        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        textCol.addView(TextView(context).apply {
            text = title
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT_PRIMARY)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })

        if (!subtitle.isNullOrBlank()) {
            textCol.addView(TextView(context).apply {
                text = subtitle
                textSize = 12f
                setTextColor(TEXT_SECONDARY)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(context, 2), 0, 0)
            })
        }
        row.addView(textCol)

        if (!badge.isNullOrBlank()) {
            row.addView(createBadge(context, badge, active = true).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = dp(context, 10)
                }
            })
        }

        container.addView(row)
        container.addView(View(context).apply {
            setBackgroundColor(DIVIDER)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 1)
            ).apply {
                topMargin = dp(context, 12)
            }
        })
        return container
    }

    fun createSectionLabel(context: Context, label: String, topMarginDp: Int = 14): TextView =
        TextView(context).apply {
            text = label
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT_SECONDARY)
            letterSpacing = 0.03f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(context, topMarginDp)
                bottomMargin = dp(context, 6)
            }
        }

    fun createActionButton(
        context: Context,
        label: String,
        selected: Boolean = false,
        compact: Boolean = false
    ): Button =
        Button(context).apply {
            text = label
            isAllCaps = false
            isFocusable = true
            isFocusableInTouchMode = false
            textSize = if (compact) 13f else 14f
            setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
            setTextColor(if (selected) TEXT_PRIMARY else Color.parseColor("#E5E7EB"))
            minHeight = dp(context, if (compact) 38 else 42)
            minimumHeight = minHeight
            val padH = dp(context, if (compact) 14 else 16)
            val padV = dp(context, if (compact) 6 else 8)
            setPadding(padH, padV, padH, padV)
            setBackgroundResource(
                if (selected) R.drawable.menu_btn_selected_bg else R.drawable.menu_btn_bg
            )
            stateListAnimator = null
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

    fun createSearchRow(
        context: Context,
        hintText: String,
        clearLabel: String
    ): Pair<LinearLayout, Pair<EditText, Button>> {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(context, 12)
                bottomMargin = dp(context, 10)
            }
        }

        val input = EditText(context).apply {
            hint = hintText
            setHintTextColor(TEXT_MUTED)
            setTextColor(TEXT_PRIMARY)
            textSize = 14f
            setSingleLine(true)
            setBackgroundResource(R.drawable.input_bg)
            setPadding(dp(context, 12), dp(context, 9), dp(context, 12), dp(context, 9))
            isFocusable = true
            isFocusableInTouchMode = true
            layoutParams = LinearLayout.LayoutParams(0, dp(context, 40), 1f)
        }

        val clearBtn = createActionButton(context, clearLabel, selected = false, compact = true).apply {
            layoutParams = LinearLayout.LayoutParams(
                dp(context, 40),
                dp(context, 40)
            ).apply {
                marginStart = dp(context, 8)
            }
            setPadding(0, 0, 0, 0)
            visibility = View.GONE
            setOnClickListener { input.setText("") }
        }

        row.addView(input)
        row.addView(clearBtn)
        return row to (input to clearBtn)
    }

    fun createFooterRow(
        context: Context,
        hint: String? = null,
        buttons: List<Pair<String, () -> Unit>>
    ): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        container.addView(View(context).apply {
            setBackgroundColor(DIVIDER)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 1)
            ).apply {
                topMargin = dp(context, 12)
                bottomMargin = dp(context, 10)
            }
        })

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        if (!hint.isNullOrBlank()) {
            row.addView(TextView(context).apply {
                text = hint
                textSize = 11.5f
                setTextColor(TEXT_MUTED)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(context, 12)
                }
            })
        } else {
            row.addView(View(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
            })
        }

        buttons.forEachIndexed { idx, (label, action) ->
            val btn = createActionButton(context, label, selected = false, compact = true).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(context, 38)
                ).apply {
                    if (idx > 0) marginStart = dp(context, 8)
                }
                setOnClickListener { action() }
            }
            row.addView(btn)
        }

        container.addView(row)
        return container
    }

    fun createBadge(context: Context, label: String, active: Boolean = false): TextView =
        TextView(context).apply {
            text = label
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (active) ACCENT_TEAL else TEXT_SECONDARY)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(context, 6).toFloat()
                setColor(if (active) BADGE_ACTIVE_BG else BADGE_BG)
            }
            setPadding(dp(context, 8), dp(context, 3), dp(context, 8), dp(context, 3))
            maxLines = 1
        }

    fun createDot(context: Context, color: Int, sizeDp: Int = 7): View =
        View(context).apply {
            val s = dp(context, sizeDp)
            layoutParams = LinearLayout.LayoutParams(s, s)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
            }
        }

    /**
     * Reusable row layout for ListViews (avoids raw `simple_list_item_1`).
     */
    fun createOrBindRowView(
        context: Context,
        convertView: View?,
        title: String,
        subtitle: String? = null,
        badge: String? = null,
        isActive: Boolean = false
    ): View {
        val holder: RowHolder
        val view: LinearLayout
        if (convertView is LinearLayout && convertView.tag is RowHolder) {
            view = convertView
            holder = convertView.tag as RowHolder
        } else {
            view = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(context, 12), dp(context, 9), dp(context, 12), dp(context, 9))
            }
            val dot = createDot(context, ACCENT_TEAL, sizeDp = 7).apply {
                layoutParams = LinearLayout.LayoutParams(dp(context, 7), dp(context, 7)).apply {
                    marginEnd = dp(context, 9)
                }
            }
            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val titleView = TextView(context).apply {
                textSize = 13.5f
                setTextColor(TEXT_PRIMARY)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val subView = TextView(context).apply {
                textSize = 11.5f
                setTextColor(TEXT_SECONDARY)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(context, 1), 0, 0)
            }
            textCol.addView(titleView)
            textCol.addView(subView)

            val badgeView = createBadge(context, "", active = false).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = dp(context, 10)
                }
            }

            view.addView(dot)
            view.addView(textCol)
            view.addView(badgeView)
            holder = RowHolder(dot, titleView, subView, badgeView)
            view.tag = holder
        }

        holder.dot.visibility = if (isActive) View.VISIBLE else View.GONE
        holder.title.text = title
        holder.title.setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)

        if (!subtitle.isNullOrBlank()) {
            holder.subtitle.text = subtitle
            holder.subtitle.visibility = View.VISIBLE
        } else {
            holder.subtitle.visibility = View.GONE
        }

        if (!badge.isNullOrBlank()) {
            holder.badge.text = badge
            holder.badge.visibility = View.VISIBLE
            holder.badge.setTextColor(if (isActive) ACCENT_TEAL else TEXT_SECONDARY)
            (holder.badge.background as? GradientDrawable)?.setColor(
                if (isActive) BADGE_ACTIVE_BG else BADGE_BG
            )
        } else {
            holder.badge.visibility = View.GONE
        }

        return view
    }

    /**
     * Reusable multi-column tile card for GridView (SS IPTV-style grid browsing).
     * Each card owns its dark matte surface; GridView draws `grid_focus_overlay` on top when focused.
     */
    fun createOrBindGridCard(
        context: Context,
        convertView: View?,
        topLeftBadge: String?,
        topRightBadge: String?,
        title: String,
        subtitle: String? = null,
        isActive: Boolean = false,
        minHeightDp: Int = 82
    ): View {
        val holder: GridCardHolder
        val view: LinearLayout
        if (convertView is LinearLayout && convertView.tag is GridCardHolder) {
            view = convertView
            holder = convertView.tag as GridCardHolder
        } else {
            view = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                minimumHeight = dp(context, minHeightDp)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(context, 12), dp(context, 10), dp(context, 12), dp(context, 10))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(context, 8).toFloat()
                    setColor(Color.parseColor("#22262D"))
                    setStroke(dp(context, 1), Color.parseColor("#303640"))
                }
            }

            val topRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(context, 6) }
            }
            val dot = createDot(context, ACCENT_TEAL, sizeDp = 7).apply {
                layoutParams = LinearLayout.LayoutParams(dp(context, 7), dp(context, 7)).apply {
                    marginEnd = dp(context, 6)
                }
            }
            val leftMeta = TextView(context).apply {
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(TEXT_MUTED)
                maxLines = 1
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val rightPill = createBadge(context, "", active = false).apply {
                textSize = 10.5f
                setPadding(dp(context, 7), dp(context, 2), dp(context, 7), dp(context, 2))
            }
            topRow.addView(dot)
            topRow.addView(leftMeta)
            topRow.addView(rightPill)

            val titleView = TextView(context).apply {
                textSize = 13.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(TEXT_PRIMARY)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                TextViewCompat.setLineHeight(this, dp(context, 18))
            }
            val subView = TextView(context).apply {
                textSize = 11.5f
                setTextColor(TEXT_SECONDARY)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(context, 3), 0, 0)
            }

            view.addView(topRow)
            view.addView(titleView)
            view.addView(subView)
            holder = GridCardHolder(dot, leftMeta, rightPill, titleView, subView)
            view.tag = holder
        }

        (view.background as? GradientDrawable)?.apply {
            setColor(if (isActive) Color.parseColor("#1B393C") else Color.parseColor("#22262D"))
            setStroke(
                dp(context, if (isActive) 1 else 1),
                if (isActive) Color.parseColor("#2FA3A6") else Color.parseColor("#303640")
            )
        }
        holder.dot.visibility = if (isActive) View.VISIBLE else View.GONE
        holder.leftMeta.text = topLeftBadge.orEmpty()
        holder.leftMeta.setTextColor(if (isActive) ACCENT_TEAL else TEXT_MUTED)

        if (!topRightBadge.isNullOrBlank()) {
            holder.rightPill.text = topRightBadge
            holder.rightPill.visibility = View.VISIBLE
            holder.rightPill.setTextColor(if (isActive) ACCENT_TEAL else TEXT_SECONDARY)
            (holder.rightPill.background as? GradientDrawable)?.setColor(
                if (isActive) BADGE_ACTIVE_BG else BADGE_BG
            )
        } else {
            holder.rightPill.visibility = View.GONE
        }

        holder.title.text = title
        if (!subtitle.isNullOrBlank()) {
            holder.subtitle.text = subtitle
            holder.subtitle.visibility = View.VISIBLE
        } else {
            holder.subtitle.visibility = View.GONE
        }
        return view
    }

    private class GridCardHolder(
        val dot: View,
        val leftMeta: TextView,
        val rightPill: TextView,
        val title: TextView,
        val subtitle: TextView
    )

    private class RowHolder(
        val dot: View,
        val title: TextView,
        val subtitle: TextView,
        val badge: TextView
    )
}
