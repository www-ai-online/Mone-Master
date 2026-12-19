package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun LinkInsertDialog(
    initialText: String,
    onInsertLink: (displayText: String, url: String) -> Unit,
    onDismiss: () -> Unit
) {
    var linkText by remember(initialText) { mutableStateOf(initialText) }
    var url by remember { mutableStateOf("https://") }

    val normalizedUrl = url.trim()
    val canSubmit = normalizedUrl.isNotEmpty() && normalizedUrl != "https://"

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Insert Hyperlink") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = linkText,
                    onValueChange = { linkText = it },
                    label = { Text("Display Text (optional)") },
                    placeholder = { Text("e.g. Visit Website") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("link_text_input")
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    placeholder = { Text("https://example.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("link_url_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeUrl = if (normalizedUrl.contains("://")) normalizedUrl else "https://$normalizedUrl"
                    val finalLabel = linkText.trim().ifEmpty { safeUrl }
                    onInsertLink(finalLabel, safeUrl)
                    onDismiss()
                },
                enabled = canSubmit,
                modifier = Modifier.testTag("link_insert_confirm_button")
            ) {
                Text("Insert Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
