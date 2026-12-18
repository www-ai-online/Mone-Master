package com.example.fmsinhalakeyboard

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.os.IBinder
import android.text.Editable
import android.text.TextWatcher
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import com.example.R

object FmConverterDialog {

    fun show(
        context: Context,
        windowToken: IBinder? = null,
        onInsertText: ((String) -> Unit)? = null
    ) {
        val themedContext = if (context is Activity) {
            context
        } else {
            ContextThemeWrapper(context, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        }
        val view = LayoutInflater.from(themedContext).inflate(R.layout.dialog_fm_converter, null)
        val tvDirection = view.findViewById<TextView>(R.id.tvDirectionLabel)
        val btnSwap = view.findViewById<Button>(R.id.btnSwapDirection)
        val etInput = view.findViewById<EditText>(R.id.etConverterInput)
        val tvOutput = view.findViewById<TextView>(R.id.tvConverterOutput)
        val btnCopy = view.findViewById<Button>(R.id.btnConverterCopy)
        val btnInsert = view.findViewById<Button>(R.id.btnConverterInsert)

        val fmFont: Typeface? = try {
            ResourcesCompat.getFont(context, R.font.fm_bindu)
        } catch (_: Exception) {
            null
        }
        var direction = FmConverter.Direction.UNICODE_TO_FM

        fun updateFontsAndResult() {
            if (direction == FmConverter.Direction.UNICODE_TO_FM) {
                tvDirection.text = "Unicode → FM"
                etInput.typeface = Typeface.DEFAULT
                tvOutput.typeface = fmFont ?: Typeface.DEFAULT
            } else {
                tvDirection.text = "FM → Unicode"
                etInput.typeface = fmFont ?: Typeface.DEFAULT
                tvOutput.typeface = Typeface.DEFAULT
            }
            tvOutput.text = FmConverter.convert(etInput.text.toString(), direction)
        }

        etInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                tvOutput.text = FmConverter.convert(s?.toString().orEmpty(), direction)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnSwap.setOnClickListener {
            val currentOut = tvOutput.text.toString()
            direction = if (direction == FmConverter.Direction.UNICODE_TO_FM) {
                FmConverter.Direction.FM_TO_UNICODE
            } else {
                FmConverter.Direction.UNICODE_TO_FM
            }
            etInput.setText(currentOut)
            etInput.setSelection(currentOut.length)
            updateFontsAndResult()
        }

        btnCopy.setOnClickListener {
            val text = tvOutput.text.toString()
            if (text.isNotEmpty()) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Converted Text", text))
                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
            }
        }

        val dialog = AlertDialog.Builder(themedContext)
            .setTitle("Unicode ↔ FM Converter")
            .setView(view)
            .setNegativeButton("Close", null)
            .create()

        if (windowToken != null && context !is Activity) {
            dialog.window?.apply {
                attributes = attributes.apply {
                    token = windowToken
                    type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
                }
            }
        }

        btnInsert.setOnClickListener {
            val text = tvOutput.text.toString()
            if (text.isNotEmpty()) {
                onInsertText?.invoke(text)
            }
            dialog.dismiss()
        }

        updateFontsAndResult()
        dialog.show()
    }
}
