package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.DocumentPageConfig
import com.example.model.GutterPosition
import com.example.model.MarginPreset
import com.example.model.PageMarginsMm
import com.example.model.PageOrientation
import com.example.model.PageSize
import java.util.Locale

@Composable
fun PageSetupDialog(
    currentConfig: DocumentPageConfig,
    onApply: (DocumentPageConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var pageSize by remember { mutableStateOf(currentConfig.pageSize) }
    var orientation by remember { mutableStateOf(currentConfig.orientation) }
    var marginPreset by remember { mutableStateOf(currentConfig.marginPreset) }
    var topStr by remember { mutableStateOf(formatMm(currentConfig.marginsMm.top)) }
    var bottomStr by remember { mutableStateOf(formatMm(currentConfig.marginsMm.bottom)) }
    var leftStr by remember { mutableStateOf(formatMm(currentConfig.marginsMm.left)) }
    var rightStr by remember { mutableStateOf(formatMm(currentConfig.marginsMm.right)) }
    var gutterStr by remember { mutableStateOf(formatMm(currentConfig.gutterMm)) }
    var gutterPos by remember { mutableStateOf(currentConfig.gutterPosition) }
    var showHeaderFooter by remember { mutableStateOf(currentConfig.showHeaderFooter) }
    var headerText by remember { mutableStateOf(currentConfig.headerText) }
    var footerText by remember { mutableStateOf(currentConfig.footerText) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 700.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Page Setup & Margins",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Paper size, orientation, gutter & headers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Page Setup")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Paper Size
                    Text(
                        text = "Paper Size",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PageSize.entries.forEach { sz ->
                            val selected = pageSize == sz
                            SetupChoicePill(
                                title = sz.label,
                                subtitle = "${sz.widthMm.toInt()}×${sz.heightMm.toInt()}mm",
                                selected = selected,
                                modifier = Modifier.weight(1f),
                                onClick = { pageSize = sz }
                            )
                        }
                    }

                    // Orientation
                    Text(
                        text = "Orientation",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PageOrientation.entries.forEach { ori ->
                            SetupChoicePill(
                                title = ori.label,
                                subtitle = null,
                                selected = orientation == ori,
                                modifier = Modifier.weight(1f),
                                onClick = { orientation = ori }
                            )
                        }
                    }

                    // Margin Presets
                    Text(
                        text = "Margins (millimeters)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(MarginPreset.NARROW, MarginPreset.NORMAL, MarginPreset.WIDE).forEach { preset ->
                            SetupChoicePill(
                                title = preset.label,
                                subtitle = null,
                                selected = marginPreset == preset,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    marginPreset = preset
                                    topStr = formatMm(preset.marginsMm.top)
                                    bottomStr = formatMm(preset.marginsMm.bottom)
                                    leftStr = formatMm(preset.marginsMm.left)
                                    rightStr = formatMm(preset.marginsMm.right)
                                }
                            )
                        }
                    }

                    // Custom numeric margin inputs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = topStr,
                            onValueChange = {
                                topStr = it
                                marginPreset = MarginPreset.CUSTOM
                            },
                            label = { Text("Top (mm)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bottomStr,
                            onValueChange = {
                                bottomStr = it
                                marginPreset = MarginPreset.CUSTOM
                            },
                            label = { Text("Bottom (mm)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = leftStr,
                            onValueChange = {
                                leftStr = it
                                marginPreset = MarginPreset.CUSTOM
                            },
                            label = { Text("Left (mm)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = rightStr,
                            onValueChange = {
                                rightStr = it
                                marginPreset = MarginPreset.CUSTOM
                            },
                            label = { Text("Right (mm)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Binding Gutter
                    Text(
                        text = "Binding Gutter",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = gutterStr,
                            onValueChange = { gutterStr = it },
                            label = { Text("Gutter (mm)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        GutterPosition.entries.forEach { pos ->
                            SetupChoicePill(
                                title = pos.label,
                                subtitle = null,
                                selected = gutterPos == pos,
                                modifier = Modifier.weight(0.75f),
                                onClick = { gutterPos = pos }
                            )
                        }
                    }

                    HorizontalDivider()

                    // Header & Footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show Header & Footer",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "Display running header and footer strips on pages",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showHeaderFooter,
                            onCheckedChange = { showHeaderFooter = it },
                            modifier = Modifier.testTag("page_setup_header_footer_switch")
                        )
                    }

                    if (showHeaderFooter) {
                        OutlinedTextField(
                            value = headerText,
                            onValueChange = { headerText = it },
                            label = { Text("Header Text") },
                            placeholder = { Text("e.g. Confidential • Project Brief") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = footerText,
                            onValueChange = { footerText = it },
                            label = { Text("Footer Text") },
                            placeholder = { Text("e.g. DocuCraft Pro • 2026") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val margins = PageMarginsMm(
                                top = topStr.toFloatOrNull()?.coerceIn(5f, 80f) ?: currentConfig.marginsMm.top,
                                bottom = bottomStr.toFloatOrNull()?.coerceIn(5f, 80f) ?: currentConfig.marginsMm.bottom,
                                left = leftStr.toFloatOrNull()?.coerceIn(5f, 80f) ?: currentConfig.marginsMm.left,
                                right = rightStr.toFloatOrNull()?.coerceIn(5f, 80f) ?: currentConfig.marginsMm.right
                            )
                            val gutter = gutterStr.toFloatOrNull()?.coerceIn(0f, 50f) ?: currentConfig.gutterMm
                            onApply(
                                currentConfig.copy(
                                    pageSize = pageSize,
                                    orientation = orientation,
                                    marginPreset = marginPreset,
                                    marginsMm = margins,
                                    gutterMm = gutter,
                                    gutterPosition = gutterPos,
                                    showHeaderFooter = showHeaderFooter,
                                    headerText = headerText,
                                    footerText = footerText
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("page_setup_apply_button")
                    ) {
                        Text("Apply Setup")
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupChoicePill(
    title: String,
    subtitle: String?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatMm(value: Float): String {
    return if (value % 1f == 0f) value.toInt().toString()
    else String.format(Locale.US, "%.1f", value)
}
