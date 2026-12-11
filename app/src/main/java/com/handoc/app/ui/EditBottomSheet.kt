package com.handoc.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.handoc.app.model.RhwpEditTarget
import com.handoc.app.model.TextAlignment

private val ColorSwatches = listOf(
    "#000000" to Color(0xFF000000),
    "#1E4E8C" to Color(0xFF1E4E8C),
    "#DC2626" to Color(0xFFDC2626),
    "#15803D" to Color(0xFF15803D),
    "#64748B" to Color(0xFF64748B)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditParagraphBottomSheet(
    target: RhwpEditTarget,
    onDismiss: () -> Unit,
    onApply: (
        target: RhwpEditTarget,
        newText: String,
        bold: Boolean,
        italic: Boolean,
        underline: Boolean,
        strikethrough: Boolean,
        fontSizePt: Float,
        textColorHex: String,
        alignment: TextAlignment
    ) -> Unit,
    onInsertParagraphBelow: (RhwpEditTarget) -> Unit,
    onTableAction: (RhwpEditTarget, String) -> Unit,
    onOpenSignature: (RhwpEditTarget) -> Unit,
    onPickPhoto: (RhwpEditTarget) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember(target.targetId) { mutableStateOf(target.text) }
    var bold by remember(target.targetId) { mutableStateOf(target.bold) }
    var italic by remember(target.targetId) { mutableStateOf(target.italic) }
    var underline by remember(target.targetId) { mutableStateOf(target.underline) }
    var strikethrough by remember(target.targetId) { mutableStateOf(target.strikethrough) }
    var fontSizePt by remember(target.targetId) { mutableFloatStateOf(target.fontSizePt) }
    var textColorHex by remember(target.targetId) { mutableStateOf(target.textColorHex) }
    var alignment by remember(target.targetId) { mutableStateOf(target.alignment) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "문단 · 셀 편집",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = target.locationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(
                    onClick = {
                        text = target.text
                        bold = target.bold
                        italic = target.italic
                        underline = target.underline
                        strikethrough = target.strikethrough
                        fontSizePt = target.fontSizePt
                        textColorHex = target.textColorHex
                        alignment = target.alignment
                    }
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("원문 복원")
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("수정할 내용") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp)
            )

            // Quick Insert & Table Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(
                    onClick = { onOpenSignature(target) },
                    label = { Text("S펜/손글씨 서명") },
                    leadingIcon = { Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = { onPickPhoto(target) },
                    label = { Text("사진 삽입") },
                    leadingIcon = { Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                if (target.isCell) {
                    AssistChip(
                        onClick = { onTableAction(target, "addRowBelow") },
                        label = { Text("행 추가") }
                    )
                    AssistChip(
                        onClick = { onTableAction(target, "deleteRow") },
                        label = { Text("행 삭제") }
                    )
                    AssistChip(
                        onClick = { onTableAction(target, "addColRight") },
                        label = { Text("열 추가") }
                    )
                    AssistChip(
                        onClick = { onTableAction(target, "deleteCol") },
                        label = { Text("열 삭제") }
                    )
                } else {
                    AssistChip(
                        onClick = { onInsertParagraphBelow(target) },
                        label = { Text("아래 문단 추가") },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = { onTableAction(target, "createTable") },
                        label = { Text("새 표 (3×3)") },
                        leadingIcon = { Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            HorizontalDivider()

            // Character styles: B / I / U / S + Size
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    StyleToggle(bold, { bold = it }, Icons.Default.FormatBold, "굵게")
                    StyleToggle(italic, { italic = it }, Icons.Default.FormatItalic, "기울임")
                    StyleToggle(underline, { underline = it }, Icons.Default.FormatUnderlined, "밑줄")
                    StyleToggle(strikethrough, { strikethrough = it }, Icons.Default.FormatStrikethrough, "취소선")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { fontSizePt = (fontSizePt - 1f).coerceAtLeast(6f) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "글자 작게", modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "${"%.0f".format(fontSizePt)}pt",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = { fontSizePt = (fontSizePt + 1f).coerceAtMost(48f) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "글자 크게", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Alignment + Text Color row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    StyleToggle(alignment == TextAlignment.LEFT, { if (it) alignment = TextAlignment.LEFT }, Icons.AutoMirrored.Filled.FormatAlignLeft, "왼쪽")
                    StyleToggle(alignment == TextAlignment.CENTER, { if (it) alignment = TextAlignment.CENTER }, Icons.Default.FormatAlignCenter, "가운데")
                    StyleToggle(alignment == TextAlignment.RIGHT, { if (it) alignment = TextAlignment.RIGHT }, Icons.AutoMirrored.Filled.FormatAlignRight, "오른쪽")
                    StyleToggle(alignment == TextAlignment.JUSTIFY, { if (it) alignment = TextAlignment.JUSTIFY }, Icons.Default.FormatAlignJustify, "양쪽")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorSwatches.forEach { (hex, color) ->
                        val selected = textColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                    shape = CircleShape
                                )
                                .clickable { textColorHex = hex }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("취소")
                }
                Button(
                    onClick = {
                        onApply(target, text, bold, italic, underline, strikethrough, fontSizePt, textColorHex, alignment)
                    },
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("적용")
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StyleToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String
) {
    FilledTonalIconToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.size(34.dp)
    ) {
        Icon(icon, contentDescription = desc, modifier = Modifier.size(18.dp))
    }
}
