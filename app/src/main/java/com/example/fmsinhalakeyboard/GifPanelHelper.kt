package com.example.fmsinhalakeyboard

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView

object GifPanelHelper {

    fun buildGifPanel(
        context: Context,
        selectedCategoryIndex: Int,
        accentColor: Int,
        cardColor: Int,
        buttonColor: Int,
        textColor: Int,
        subTextColor: Int,
        isDarkText: Boolean,
        bottomBar: LinearLayout,
        onlineUrls: List<String> = emptyList(),
        statusLabel: String? = null,
        busyItemId: String? = null,
        onSelectCategory: (Int) -> Unit,
        onSwitchToEmoji: () -> Unit,
        onBindPreview: (item: GifItem, onlineUrl: String?, previewView: ImageView, fallbackEmoji: TextView) -> Unit = { _, _, _, _ -> },
        onGifSelected: (item: GifItem, onlineUrl: String?) -> Unit
    ): LinearLayout {
        fun dp(v: Int): Int = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            v.toFloat(),
            context.resources.displayMetrics
        ).toInt()

        val categories = GifCatalog.categories
        val safeIdx = selectedCategoryIndex.coerceIn(0, categories.lastIndex)
        val activeCategory = categories[safeIdx]

        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // Header bar: Emoji / GIF switcher + online status/count
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(36)
            ).apply {
                bottomMargin = dp(5)
            }
            setPadding(dp(4), dp(2), dp(6), dp(2))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(6).toFloat()
                setColor(cardColor)
            }
        }

        val emojiSwitchBtn = Button(context).apply {
            text = "😀 Emoji"
            isAllCaps = false
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), 0, dp(10), 0)
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            stateListAnimator = null
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(28)
            ).apply {
                marginEnd = dp(4)
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(6).toFloat()
                    setColor(buttonColor)
                },
                null
            )
            setOnClickListener { onSwitchToEmoji() }
        }
        headerRow.addView(emojiSwitchBtn)

        val gifActivePill = TextView(context).apply {
            text = "GIF"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(28)
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(6).toFloat()
                setColor(accentColor)
            }
        }
        headerRow.addView(gifActivePill)

        val countLabel = TextView(context).apply {
            val baseText = "${activeCategory.name} • ${activeCategory.items.size} GIFs"
            text = if (!statusLabel.isNullOrBlank()) "$statusLabel • ${activeCategory.name}" else baseText
            setTextColor(subTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            setPadding(dp(6), 0, 0, 0)
        }
        headerRow.addView(countLabel)
        panel.addView(headerRow)

        // Horizontally scrollable 20 category chips
        val categoryScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(36)
            ).apply {
                bottomMargin = dp(6)
            }
        }
        val categoryRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        categories.forEachIndexed { index, category ->
            val isSelected = index == safeIdx
            val chip = Button(context).apply {
                text = "${category.icon} ${category.name}"
                isAllCaps = false
                setTextColor(if (isSelected) Color.WHITE else textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setPadding(dp(10), 0, dp(10), 0)
                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0
                stateListAnimator = null
                contentDescription = "${category.name} GIFs"
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(32)
                ).apply {
                    marginEnd = dp(5)
                }
                background = RippleDrawable(
                    ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                    GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(16).toFloat()
                        setColor(if (isSelected) accentColor else buttonColor)
                    },
                    null
                )
                setOnClickListener { onSelectCategory(index) }
            }
            categoryRow.addView(chip)
        }
        categoryScroll.addView(categoryRow)
        panel.addView(categoryScroll)

        // 2-column scrollable grid showing all 20 items in the selected category
        val scrollView = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(166)
            ).apply {
                bottomMargin = dp(6)
            }
        }
        val gridContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val itemRows = activeCategory.items.withIndex().chunked(2)
        for (pair in itemRows) {
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(54)
                ).apply {
                    bottomMargin = dp(5)
                }
            }
            for (col in 0 until 2) {
                val indexedItem = pair.getOrNull(col)
                if (indexedItem != null) {
                    val itemIdx = indexedItem.index
                    val item = indexedItem.value
                    val resolvedOnlineUrl = item.gifUrl ?: onlineUrls.getOrNull(itemIdx)
                    val isBusy = busyItemId == item.id
                    val accentInt = item.accentColorHex.toInt()
                    val tintBg = if (isDarkText) {
                        Color.argb(36, Color.red(accentInt), Color.green(accentInt), Color.blue(accentInt))
                    } else {
                        Color.argb(72, Color.red(accentInt), Color.green(accentInt), Color.blue(accentInt))
                    }

                    val card = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        isClickable = true
                        isFocusable = true
                        alpha = if (isBusy) 0.72f else 1f
                        contentDescription = "${item.title} GIF"
                        setPadding(dp(5), dp(4), dp(7), dp(4))
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1f
                        ).apply {
                            marginStart = dp(2)
                            marginEnd = dp(2)
                        }
                        background = RippleDrawable(
                            ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                            GradientDrawable().apply {
                                shape = GradientDrawable.RECTANGLE
                                cornerRadius = dp(10).toFloat()
                                setColor(tintBg)
                                setStroke(
                                    dp(1),
                                    Color.argb(
                                        if (isBusy) 220 else 120,
                                        Color.red(accentInt),
                                        Color.green(accentInt),
                                        Color.blue(accentInt)
                                    )
                                )
                            },
                            null
                        )
                        setOnClickListener { v ->
                            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(60L).withEndAction {
                                v.animate().scaleX(1f).scaleY(1f).setDuration(90L).start()
                            }.start()
                            onGifSelected(item, resolvedOnlineUrl)
                        }
                    }

                    // Rounded animated GIF preview box
                    val thumbCorner = dp(7).toFloat()
                    val thumbBox = FrameLayout(context).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(54), dp(42)).apply {
                            marginEnd = dp(7)
                        }
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = thumbCorner
                            setColor(Color.argb(95, Color.red(accentInt), Color.green(accentInt), Color.blue(accentInt)))
                        }
                        clipToOutline = true
                        outlineProvider = object : ViewOutlineProvider() {
                            override fun getOutline(view: View, outline: Outline) {
                                outline.setRoundRect(0, 0, view.width, view.height, thumbCorner)
                            }
                        }
                    }

                    val previewImage = ImageView(context).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        tag = item.id
                        contentDescription = "${item.title} preview"
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }

                    val fallbackEmoji = TextView(context).apply {
                        text = item.badgeEmoji
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                        gravity = Gravity.CENTER
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }

                    val gifCornerBadge = TextView(context).apply {
                        text = if (resolvedOnlineUrl != null) "HD" else "GIF"
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 7.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(dp(3), dp(1), dp(3), dp(1))
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            Gravity.BOTTOM or Gravity.END
                        ).apply {
                            marginEnd = dp(2)
                            bottomMargin = dp(2)
                        }
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = dp(3).toFloat()
                            setColor(Color.argb(175, 0, 0, 0))
                        }
                    }

                    thumbBox.addView(fallbackEmoji)
                    thumbBox.addView(previewImage)
                    thumbBox.addView(gifCornerBadge)

                    if (isBusy) {
                        val spinner = ProgressBar(context).apply {
                            isIndeterminate = true
                            indeterminateTintList = ColorStateList.valueOf(Color.WHITE)
                            layoutParams = FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER)
                        }
                        thumbBox.addView(spinner)
                    }
                    card.addView(thumbBox)

                    val textCol = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        )
                    }
                    val titleView = TextView(context).apply {
                        text = item.title
                        setTextColor(textColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        typeface = Typeface.DEFAULT_BOLD
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    }
                    val captionView = TextView(context).apply {
                        text = if (isBusy) "Sending GIF…" else item.caption
                        setTextColor(subTextColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    }
                    textCol.addView(titleView)
                    textCol.addView(captionView)
                    card.addView(textCol)

                    // Trigger async cache / online preview binding
                    onBindPreview(item, resolvedOnlineUrl, previewImage, fallbackEmoji)

                    rowLayout.addView(card)
                } else {
                    val spacer = FrameLayout(context).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1f
                        ).apply {
                            marginStart = dp(2)
                            marginEnd = dp(2)
                        }
                    }
                    rowLayout.addView(spacer)
                }
            }
            gridContainer.addView(rowLayout)
        }
        scrollView.addView(gridContainer)
        panel.addView(scrollView)
        panel.addView(bottomBar)
        return panel
    }
}
