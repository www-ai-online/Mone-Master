package com.example.fmsinhalakeyboard

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

enum class EnterActionType(
    val imeActionId: Int,
    val contentDescription: String,
    val fallbackLabel: String,
    val usesPerformEditorAction: Boolean
) {
    SEARCH(
        imeActionId = EditorInfo.IME_ACTION_SEARCH,
        contentDescription = "Search",
        fallbackLabel = "Search",
        usesPerformEditorAction = true
    ),
    GO(
        imeActionId = EditorInfo.IME_ACTION_GO,
        contentDescription = "Go",
        fallbackLabel = "Go",
        usesPerformEditorAction = true
    ),
    SEND(
        imeActionId = EditorInfo.IME_ACTION_SEND,
        contentDescription = "Send",
        fallbackLabel = "Send",
        usesPerformEditorAction = true
    ),
    NEXT(
        imeActionId = EditorInfo.IME_ACTION_NEXT,
        contentDescription = "Next",
        fallbackLabel = "Next",
        usesPerformEditorAction = true
    ),
    PREVIOUS(
        imeActionId = EditorInfo.IME_ACTION_PREVIOUS,
        contentDescription = "Previous",
        fallbackLabel = "Prev",
        usesPerformEditorAction = true
    ),
    DONE(
        imeActionId = EditorInfo.IME_ACTION_DONE,
        contentDescription = "Done",
        fallbackLabel = "✓",
        usesPerformEditorAction = true
    ),
    SINGLE_LINE_ENTER(
        imeActionId = EditorInfo.IME_ACTION_UNSPECIFIED,
        contentDescription = "Enter",
        fallbackLabel = "↵",
        usesPerformEditorAction = false
    ),
    NEWLINE(
        imeActionId = EditorInfo.IME_ACTION_NONE,
        contentDescription = "Newline",
        fallbackLabel = "↵",
        usesPerformEditorAction = false
    )
}

object EnterActionResolver {

    fun resolve(imeOptions: Int, inputType: Int): EnterActionType {
        val noEnterAction = (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (noEnterAction) {
            return EnterActionType.NEWLINE
        }

        val actionId = imeOptions and EditorInfo.IME_MASK_ACTION
        return when (actionId) {
            EditorInfo.IME_ACTION_SEARCH -> EnterActionType.SEARCH
            EditorInfo.IME_ACTION_GO -> EnterActionType.GO
            EditorInfo.IME_ACTION_SEND -> EnterActionType.SEND
            EditorInfo.IME_ACTION_NEXT -> EnterActionType.NEXT
            EditorInfo.IME_ACTION_PREVIOUS -> EnterActionType.PREVIOUS
            EditorInfo.IME_ACTION_DONE -> EnterActionType.DONE
            EditorInfo.IME_ACTION_NONE -> EnterActionType.NEWLINE
            else -> {
                val isMultiLine = (inputType and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) != 0 ||
                    (inputType and EditorInfo.TYPE_TEXT_FLAG_IME_MULTI_LINE) != 0
                if (isMultiLine || inputType == EditorInfo.TYPE_NULL) {
                    EnterActionType.NEWLINE
                } else {
                    EnterActionType.SINGLE_LINE_ENTER
                }
            }
        }
    }

    fun resolve(info: EditorInfo?): EnterActionType {
        if (info == null) return EnterActionType.NEWLINE
        return resolve(info.imeOptions, info.inputType)
    }

    /**
     * Executes the resolved Enter / Search / Go / Send / Next / Done action against the
     * target InputConnection. Never inserts a newline or space when an IME editor action is active.
     */
    fun dispatchAction(
        ic: InputConnection,
        action: EnterActionType,
        sendDefaultOrEnterKey: () -> Unit
    ) {
        when {
            action.usesPerformEditorAction -> {
                val handled = ic.performEditorAction(action.imeActionId)
                if (!handled && action == EnterActionType.SEARCH) {
                    sendDefaultOrEnterKey()
                }
            }
            action == EnterActionType.SINGLE_LINE_ENTER -> {
                sendDefaultOrEnterKey()
            }
            else -> {
                ic.commitText("\n", 1)
            }
        }
    }
}
