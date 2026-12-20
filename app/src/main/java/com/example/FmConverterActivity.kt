package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.fmsinhalakeyboard.FmConverter

class FmConverterActivity : ComponentActivity() {

    private var direction = FmConverter.Direction.UNICODE_TO_FM
    private var rawConvertedOutput: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_fm_converter)

        val root = findViewById<LinearLayout>(R.id.converterRoot)
        val header = findViewById<LinearLayout>(R.id.converterHeader)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            header.setPadding(
                header.paddingLeft,
                sysBars.top + dp(8),
                header.paddingRight,
                dp(8)
            )
            v.setPadding(
                sysBars.left,
                0,
                sysBars.right,
                maxOf(sysBars.bottom, ime.bottom)
            )
            insets
        }

        val btnBack = findViewById<Button>(R.id.btnBack)
        btnBack.setOnClickListener { finish() }

        val tvDirection = findViewById<TextView>(R.id.tvConverterDirection)
        val btnSwap = findViewById<Button>(R.id.btnActivitySwap)
        val etInput = findViewById<EditText>(R.id.etActivityInput)
        val etOutput = findViewById<EditText>(R.id.etActivityOutput)
        val tvOutputLabel = findViewById<TextView>(R.id.tvOutputLabel)
        val tvCharCount = findViewById<TextView>(R.id.tvCharCount)
        val tvRawAsciiPreview = findViewById<TextView>(R.id.tvRawAsciiPreview)
        val btnClear = findViewById<Button>(R.id.btnActivityClear)
        val btnCopy = findViewById<Button>(R.id.btnActivityCopy)

        val abhayaFont: Typeface? = try {
            ResourcesCompat.getFont(this, R.font.abhaya_libre)
        } catch (_: Exception) {
            null
        }

        val fmBindumathiFont: Typeface? = try {
            ResourcesCompat.getFont(this, R.font.fm_bindumathi)
        } catch (_: Exception) {
            try {
                ResourcesCompat.getFont(this, R.font.fm_bindu)
            } catch (_: Exception) {
                try {
                    Typeface.createFromAsset(assets, "fonts/fm_bindumathi.ttf")
                } catch (_: Exception) {
                    try {
                        Typeface.createFromAsset(assets, "fm_bindumathi.ttf")
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        }

        fun renderOutput(inputStr: String) {
            val converted = FmConverter.convert(inputStr, direction)
            rawConvertedOutput = converted
            tvCharCount.text = "${inputStr.length} chars"

            if (direction == FmConverter.Direction.UNICODE_TO_FM) {
                // Show genuine FM Sinhala glyphs in preview while copying true legacy FM ASCII
                etOutput.typeface = fmBindumathiFont ?: abhayaFont ?: Typeface.DEFAULT
                etOutput.setText(inputStr)
                if (converted.isNotEmpty()) {
                    tvRawAsciiPreview.text = "FM ASCII (Copy): $converted"
                    tvRawAsciiPreview.visibility = View.VISIBLE
                } else {
                    tvRawAsciiPreview.visibility = View.GONE
                }
            } else {
                etOutput.typeface = abhayaFont ?: Typeface.DEFAULT
                etOutput.setText(converted)
                tvRawAsciiPreview.visibility = View.GONE
            }
        }

        fun updateUiState() {
            if (direction == FmConverter.Direction.UNICODE_TO_FM) {
                tvDirection.text = "Unicode → FM (Abhaya)"
                tvOutputLabel.text = "FM Sinhala Preview"
                etInput.typeface = abhayaFont ?: Typeface.DEFAULT
                etInput.hint = "Type Sinhala Unicode text here..."
            } else {
                tvDirection.text = "FM → Unicode"
                tvOutputLabel.text = "Sinhala Unicode Output"
                etInput.typeface = fmBindumathiFont ?: abhayaFont ?: Typeface.DEFAULT
                etInput.hint = "Paste legacy FM text (e.g., isxy,)..."
            }
            renderOutput(etInput.text.toString())
        }

        etInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderOutput(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnSwap.setOnClickListener {
            val nextInput = rawConvertedOutput
            direction = if (direction == FmConverter.Direction.UNICODE_TO_FM) {
                FmConverter.Direction.FM_TO_UNICODE
            } else {
                FmConverter.Direction.UNICODE_TO_FM
            }
            etInput.setText(nextInput)
            etInput.setSelection(nextInput.length)
            updateUiState()
        }

        btnClear.setOnClickListener {
            rawConvertedOutput = ""
            etInput.setText("")
            etOutput.setText("")
            tvRawAsciiPreview.visibility = View.GONE
        }

        btnCopy.setOnClickListener {
            val textToCopy = rawConvertedOutput
            if (textToCopy.isNotEmpty()) {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Converted Text", textToCopy))
                val msg = if (direction == FmConverter.Direction.UNICODE_TO_FM) {
                    "FM encoded text copied"
                } else {
                    "Unicode text copied"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }

        updateUiState()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
