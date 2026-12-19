package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.fmsinhalakeyboard.FmConverter

val PaperWhite = Color(0xFFFFFFFF)
val PaperInk = Color(0xFF1E293B)

@Composable
fun UnicodeToFmDialog(
    initialText: String = "",
    onDismiss: () -> Unit,
    onInsertResult: (String) -> Unit
) {
    var inputText by remember { mutableStateOf(initialText) }
    var unicodeToFm by remember { mutableStateOf(true) }

    val outputText = remember(inputText, unicodeToFm) {
        if (inputText.isEmpty()) {
            ""
        } else if (unicodeToFm) {
            FmConverter.unicodeToFm(inputText)
        } else {
            FmConverter.fmToUnicode(inputText)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PaperWhite,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (unicodeToFm) "Unicode → FM" else "FM → Unicode",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PaperInk
                    )
                    OutlinedButton(onClick = { unicodeToFm = !unicodeToFm }) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = "Swap conversion direction"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Swap")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = {
                        Text(if (unicodeToFm) "Sinhala Unicode Input" else "FM ASCII Input")
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PaperInk.copy(alpha = 0.06f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = outputText.ifEmpty { "Converted output appears here" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (outputText.isEmpty()) PaperInk.copy(alpha = 0.5f) else PaperInk,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = outputText.isNotEmpty(),
                        onClick = { onInsertResult(outputText) }
                    ) {
                        Text("Insert")
                    }
                }
            }
        }
    }
}
