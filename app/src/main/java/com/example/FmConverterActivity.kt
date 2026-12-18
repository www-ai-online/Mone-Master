package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.content.res.ResourcesCompat
import com.example.fmsinhalakeyboard.FmConverter

class FmConverterActivity : ComponentActivity() {

    private var direction = FmConverter.Direction.UNICODE_TO_FM

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_fm_converter)

        val btnBack = findViewById<Button>(R.id.btnBack)
        btnBack.setOnClickListener { finish() }

        val tvDirection = findViewById<TextView>(R.id.tvConverterDirection)
        val btnSwap = findViewById<Button>(R.id.btnActivitySwap)
        val etInput = findViewById<EditText>(R.id.etActivityInput)
        val etOutput = findViewById<EditText>(R.id.etActivityOutput)
        val tvOutputLabel = findViewById<TextView>(R.id.tvOutputLabel)
        val tvCharCount = findViewById<TextView>(R.id.tvCharCount)
        val btnClear = findViewById<Button>(R.id.btnActivityClear)
        val btnCopy = findViewById<Button>(R.id.btnActivityCopy)

        val fmFont: Typeface? = try {
            ResourcesCompat.getFont(this, R.font.fm_bindu)
        } catch (_: Exception) {
            null
        }

        fun updateUiState() {
            if (direction == FmConverter.Direction.UNICODE_TO_FM) {
                tvDirection.text = "Unicode → FM (Legacy)"
                tvOutputLabel.text = "FM Encoded Output (ASCII)"
                etInput.typeface = Typeface.DEFAULT
                etOutput.typeface = fmFont ?: Typeface.DEFAULT
            } else {
                tvDirection.text = "FM → Unicode"
                tvOutputLabel.text = "Sinhala Unicode Output"
                etInput.typeface = fmFont ?: Typeface.DEFAULT
                etOutput.typeface = Typeface.DEFAULT
            }
            val inputStr = etInput.text.toString()
            val converted = FmConverter.convert(inputStr, direction)
            etOutput.setText(converted)
            tvCharCount.text = "${inputStr.length} chars"
        }

        etInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val inputStr = s?.toString().orEmpty()
                etOutput.setText(FmConverter.convert(inputStr, direction))
                tvCharCount.text = "${inputStr.length} chars"
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnSwap.setOnClickListener {
            val currentOutput = etOutput.text.toString()
            direction = if (direction == FmConverter.Direction.UNICODE_TO_FM) {
                FmConverter.Direction.FM_TO_UNICODE
            } else {
                FmConverter.Direction.UNICODE_TO_FM
            }
            etInput.setText(currentOutput)
            etInput.setSelection(currentOutput.length)
            updateUiState()
        }

        btnClear.setOnClickListener {
            etInput.setText("")
            etOutput.setText("")
        }

        btnCopy.setOnClickListener {
            val text = etOutput.text.toString()
            if (text.isNotEmpty()) {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Converted Text", text))
                Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            }
        }

        updateUiState()
    }
}
