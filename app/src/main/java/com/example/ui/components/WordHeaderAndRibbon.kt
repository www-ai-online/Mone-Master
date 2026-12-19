package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.InsertPageBreak
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.FontOption
import com.example.R

val AmberSaving = Color(0xFFF59E0B)
val EmeraldSaved = Color(0xFF10B981)
val FmIndigo = Color(0xFF3F51B5)
val FmIndigoBorder = Color(0xFFC5CAE9)
val FmIndigoContainer = Color(0xFFE8EAF6)
val WordCobalt = Color(0xFF185ABD)

val FontOption.name: String
    get() = id

val FontOption.label: String
    get() = displayName

@Composable
fun WordHeaderAndRibbon(
    selectedFont: FontOption,
    availableFonts: List<FontOption>,
    isBold: Boolean,
    isItalic: Boolean,
    isUnderline: Boolean,
    isSaving: Boolean,
    onNewDocument: () -> Unit,
    onImportDocument: () -> Unit,
    onExportDocx: () -> Unit,
    onExportPdf: () -> Unit,
    onExportHtml: () -> Unit,
    onExportTxt: () -> Unit,
    onSelectFont: (FontOption) -> Unit,
    onOpenFmFonts: () -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onInsertTable: () -> Unit,
    onInsertHorizontalRule: () -> Unit,
    onInsertPageBreak: () -> Unit,
    modifier: Modifier = Modifier
) {
    var exportExpanded by remember { mutableStateOf(false) }
    var fontMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header row: Brand subtitle, Save status, and file actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = WordCobalt,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "L",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.subtitle_brand),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Save status badge
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = (if (isSaving) AmberSaving else EmeraldSaved).copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isSaving) AmberSaving else EmeraldSaved)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (isSaving) R.string.status_saving else R.string.status_saved
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSaving) AmberSaving else EmeraldSaved
                        )
                    }
                }
            }

            // Primary file action strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = onNewDocument,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.action_new),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stringResource(R.string.action_new))
                }

                TextButton(
                    onClick = onImportDocument,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UploadFile,
                        contentDescription = stringResource(R.string.action_import),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stringResource(R.string.action_import))
                }

                Box {
                    TextButton(
                        onClick = { exportExpanded = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = stringResource(R.string.action_export),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(R.string.action_export))
                    }
                    DropdownMenu(
                        expanded = exportExpanded,
                        onDismissRequest = { exportExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_docx)) },
                            onClick = {
                                exportExpanded = false
                                onExportDocx()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_pdf)) },
                            onClick = {
                                exportExpanded = false
                                onExportPdf()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_html)) },
                            onClick = {
                                exportExpanded = false
                                onExportHtml()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_txt)) },
                            onClick = {
                                exportExpanded = false
                                onExportTxt()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Surface(
                    onClick = onOpenFmFonts,
                    shape = RoundedCornerShape(8.dp),
                    color = FmIndigoContainer,
                    border = BorderStroke(1.dp, FmIndigoBorder),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TextFields,
                            contentDescription = stringResource(R.string.fm_fonts),
                            tint = FmIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.fm_fonts),
                            color = FmIndigo,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Formatting & insert ribbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box {
                    OutlinedButton(
                        onClick = { fontMenuExpanded = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = selectedFont.label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    DropdownMenu(
                        expanded = fontMenuExpanded,
                        onDismissRequest = { fontMenuExpanded = false }
                    ) {
                        availableFonts.forEach { font ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = font.label,
                                        fontWeight = if (font.name == selectedFont.name) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        }
                                    )
                                },
                                onClick = {
                                    fontMenuExpanded = false
                                    onSelectFont(font)
                                }
                            )
                        }
                    }
                }

                IconToggleButton(
                    checked = isBold,
                    onCheckedChange = { onToggleBold() }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatBold,
                        contentDescription = "Bold"
                    )
                }

                IconToggleButton(
                    checked = isItalic,
                    onCheckedChange = { onToggleItalic() }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatItalic,
                        contentDescription = "Italic"
                    )
                }

                IconToggleButton(
                    checked = isUnderline,
                    onCheckedChange = { onToggleUnderline() }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatUnderlined,
                        contentDescription = "Underline"
                    )
                }

                FilterChip(
                    selected = false,
                    onClick = onInsertTable,
                    label = { Text(stringResource(R.string.insert_table)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(),
                    modifier = Modifier.heightIn(min = 48.dp)
                )

                FilterChip(
                    selected = false,
                    onClick = onInsertHorizontalRule,
                    label = { Text(stringResource(R.string.horizontal_line)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.HorizontalRule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                )

                FilterChip(
                    selected = false,
                    onClick = onInsertPageBreak,
                    label = { Text(stringResource(R.string.page_break)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.InsertPageBreak,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
