package com.example.fmsinhalakeyboard

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.os.IBinder
import android.view.ContextThemeWrapper
import android.view.WindowManager
import android.widget.ScrollView
import android.widget.TextView

object LankaTypeInfoDialog {

    fun show(
        context: Context,
        emailAddress: String = "",
        windowToken: IBinder? = null
    ) {
        val emailLine = if (emailAddress.isNotBlank()) "Email: $emailAddress\n" else ""

        val message = """
            ★ ප්‍රධාන පහසුකම් (Facilities)
            • සිංහල (Unicode) සහ FM අතර පහසුවෙන් මාරු වීමේ හැකියාව
            • 100% Offline Unicode ↔ FM Converter (මිශ්‍ර English, Email, අංක, දින සහ සංඛේත ආරක්ෂා කරමින්)
            • විවිධ Keyboard Themes සහ Top Bar Style විකල්ප
            • Clipboard Clips, Emoji සහ Voice Dictation පහසුකම්
            • FM Bindu (fm_bindu.ttf) font සහාය

            ★ නිවැරදිව අකුරු ගහන විදිහ (How to Type Accurately)
            1. මුලින්ම අදාළ අකුර (Consonant) tap කරන්න; ඉන්පසු අවශ්‍ය පිල්ල (ඇලපිල්ල, ඉස්පිල්ල, පාපිල්ල, කොම්බුව ආදිය) හෝ හල්/බැඳි අකුරු සංයෝජනය යොදන්න.
            2. කොම්බුව (ෙ / ේ / ෛ) සහ රේපය / රකාරාංශය / යංසය වැනි සංයෝජන යොදන විට අකුරේ පිළිවෙළ නිවැරදිව තබා ගන්න (උදා: ක්‍ෂ වැනි සංයෝජන සම්පූර්ණ වන තෙක් නිවැරදි යතුරු තෝරන්න).
            3. FM පෙළක් Unicode වලට හෝ Unicode පෙළක් FM වලට හරවන විට English වචන, Email ලිපින, දින (2026.09.04) සහ සංඛේත ($, @, ., /, -, |, (, )) එලෙසම තබා ගැනීමට converter එක භාවිතා කරන්න.
            4. අකුරක් වැරදුණහොත් Backspace (⌫) ඔබා නැවත නිවැරදි යතුර/පිල්ල තෝරන්න.
            5. ක්‍ෂ වැනි බැඳි අකුරු නිවැරදිව ටයිප් කිරීමට හැකි වීම. (CI) FM keyboard එකට හරවා ගැසීමෙන් නිවැරදිව ටයිප් කරගැනීමට හැක.

            ★ Contact
            නම: අමිල ලසන්ත
            දුරකතන අංකය: 0770323346
            $emailLine
        """.trimIndent()

        val themedContext = if (context is Activity) {
            context
        } else {
            ContextThemeWrapper(context, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        }

        val density = themedContext.resources.displayMetrics.density
        val padH = (20 * density).toInt()
        val padTop = (14 * density).toInt()
        val padBottom = (10 * density).toInt()

        val scrollView = ScrollView(themedContext).apply {
            setPadding(padH, padTop, padH, padBottom)
            addView(
                TextView(themedContext).apply {
                    text = message
                    textSize = 14f
                    setLineSpacing(6f, 1.2f)
                }
            )
        }

        val dialog = AlertDialog.Builder(themedContext)
            .setTitle("ℹ Lanka Type — Info & Guide")
            .setView(scrollView)
            .setPositiveButton("හරි", null)
            .create()

        // InputMethodService (Keyboard) තුළින් dialog පෙන්වීමට window token සකස් කිරීම
        dialog.window?.let { win ->
            val lp = win.attributes
            if (windowToken != null) {
                lp.token = windowToken
                lp.type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
                win.attributes = lp
            } else if (context !is Activity && lp.token == null) {
                lp.type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
                win.attributes = lp
            }
        }
        try {
            dialog.show()
        } catch (_: WindowManager.BadTokenException) {
            // Safely ignore if the host IME window has already detached
        }
    }
}
