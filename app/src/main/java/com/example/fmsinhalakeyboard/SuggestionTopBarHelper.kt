package com.example.fmsinhalakeyboard

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

object SuggestionTopBarHelper {

    fun updateSuggestions(
        topBarIconsView: View?,
        suggestionContainer: LinearLayout?,
        suggestions: List<String>,
        textColor: Int = Color.parseColor("#111111"),
        dividerColor: Int = Color.parseColor("#55332200"),
        onSuggestionSelected: (String) -> Unit
    ) {
        if (suggestionContainer == null) return

        if (suggestions.isEmpty()) {
            showTopBarIcons(topBarIconsView, suggestionContainer)
            return
        }

        topBarIconsView?.visibility = View.GONE
        suggestionContainer.visibility = View.VISIBLE
        suggestionContainer.removeAllViews()

        val ctx = suggestionContainer.context
        val density = ctx.resources.displayMetrics.density
        val padH = (8 * density).toInt()
        val padV = (4 * density).toInt()
        val divWidth = (1 * density).toInt().coerceAtLeast(1)
        val divMarginV = (8 * density).toInt()
        val rippleColor = Color.argb(45, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
        val itemsToShow = suggestions.take(3)

        itemsToShow.forEachIndexed { index, word ->
            val itemView = TextView(ctx).apply {
                text = word
                contentDescription = "Suggestion: $word"
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(padH, padV, padH, padV)
                isClickable = true
                isFocusable = true
                val rippleShape = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 6f * density
                    setColor(Color.TRANSPARENT)
                }
                background = RippleDrawable(ColorStateList.valueOf(rippleColor), rippleShape, null)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    1f
                )
                setOnClickListener {
                    onSuggestionSelected(word)
                    showTopBarIcons(topBarIconsView, suggestionContainer)
                }
            }
            suggestionContainer.addView(itemView)

            if (index < itemsToShow.lastIndex) {
                val divider = View(ctx).apply {
                    setBackgroundColor(dividerColor)
                    layoutParams = LinearLayout.LayoutParams(
                        divWidth,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    ).apply {
                        topMargin = divMarginV
                        bottomMargin = divMarginV
                    }
                }
                suggestionContainer.addView(divider)
            }
        }
    }

    fun showTopBarIcons(
        topBarIconsView: View?,
        suggestionContainer: LinearLayout?
    ) {
        suggestionContainer?.removeAllViews()
        suggestionContainer?.visibility = View.GONE
        topBarIconsView?.visibility = View.VISIBLE
    }
}
