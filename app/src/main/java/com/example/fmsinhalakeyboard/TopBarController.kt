package com.example.fmsinhalakeyboard

import android.content.Context
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import com.example.R

object TopBarController {

    private var isExpanded = false

    fun bind(
        context: Context,
        rootView: View,
        onOpenConverter: () -> Unit,
        onOpenSettings: () -> Unit,
        onApplyKeyTextColor: ((Int) -> Unit)? = null,
        onToggleMode: (() -> Unit)? = null,
        onOpenEmoji: (() -> Unit)? = null,
        onOpenClipboard: (() -> Unit)? = null,
        onToggleMic: (() -> Unit)? = null,
        onOpenInfo: (() -> Unit)? = null
    ) {
        val topBar = rootView.findViewById<LinearLayout>(R.id.keyboardTopBar) ?: return
        val btnLogo = rootView.findViewById<ImageButton>(R.id.btnLankaTypeLogo)
        val expandedContainer = rootView.findViewById<LinearLayout>(R.id.expandedActionsContainer)
        val btnConvert = rootView.findViewById<ImageButton>(R.id.btnTopConvert)
        val btnSettings = rootView.findViewById<ImageButton>(R.id.btnTopSettings)
        val btnInfo = rootView.findViewById<ImageButton>(R.id.btnTopInfo)
        val btnMode = rootView.findViewById<ImageButton>(R.id.btnTopModeToggle)
        val btnEmoji = rootView.findViewById<ImageButton>(R.id.btnTopEmoji)
        val btnClipboard = rootView.findViewById<ImageButton>(R.id.btnTopClipboard)
        val btnMic = rootView.findViewById<ImageButton>(R.id.btnTopMic)
        val rightDot = rootView.findViewById<View>(R.id.rightStatusDot)

        applyStyle(context, topBar, expandedContainer, rightDot, onApplyKeyTextColor)

        expandedContainer?.visibility = if (isExpanded) View.VISIBLE else View.GONE

        btnLogo?.setOnClickListener {
            val container = expandedContainer ?: return@setOnClickListener
            container.animate().cancel()
            if (!isExpanded) {
                isExpanded = true
                container.alpha = 0f
                container.translationX = -32f
                container.visibility = View.VISIBLE
                container.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(180)
                    .start()
            } else {
                isExpanded = false
                container.animate()
                    .alpha(0f)
                    .translationX(-32f)
                    .setDuration(150)
                    .withEndAction {
                        if (!isExpanded) {
                            container.visibility = View.GONE
                            container.translationX = 0f
                            container.alpha = 1f
                        }
                    }
                    .start()
            }
        }

        btnConvert?.setOnClickListener { onOpenConverter() }
        btnSettings?.setOnClickListener { onOpenSettings() }
        btnInfo?.setOnClickListener {
            if (onOpenInfo != null) {
                onOpenInfo()
            } else {
                LankaTypeInfoDialog.show(context = context, windowToken = rootView.windowToken)
            }
        }
        btnMode?.setOnClickListener { onToggleMode?.invoke() }
        btnEmoji?.setOnClickListener { onOpenEmoji?.invoke() }
        btnClipboard?.setOnClickListener { onOpenClipboard?.invoke() }
        btnMic?.setOnClickListener { onToggleMic?.invoke() }
    }

    fun applyStyle(
        context: Context,
        topBar: LinearLayout,
        expandedContainer: LinearLayout?,
        rightDot: View?,
        onApplyKeyTextColor: ((Int) -> Unit)? = null
    ) {
        val style = TopBarStyleManager.getStyle(context)
        topBar.background = style.toTopBarDrawable()
        rightDot?.background = style.toDotDrawable()

        expandedContainer?.let { group ->
            for (i in 0 until group.childCount) {
                val child = group.getChildAt(i)
                if (child is ImageButton) {
                    child.setColorFilter(style.iconTint)
                }
            }
        }

        if (style.useCustomKeyTextColor) {
            onApplyKeyTextColor?.invoke(style.keyTextColor)
        }
    }
}
