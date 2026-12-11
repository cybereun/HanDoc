package com.handoc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.handoc.app.model.PrintConfig
import com.handoc.app.model.PrintMarginMode

@Composable
fun PrintOptionsDialog(
    config: PrintConfig,
    onConfigChange: (PrintConfig) -> Unit,
    onDismiss: () -> Unit,
    onConfirmPrint: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "인쇄 및 PDF 출력",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "안드로이드 인쇄 화면에서 무선(Wi-Fi) 프린터로 종이 출력하거나 'PDF로 저장'을 선택할 수 있습니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "용지 방향 (A4)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !config.landscape,
                            onClick = { onConfigChange(config.copy(landscape = false)) },
                            label = { Text("세로 (Portrait)") }
                        )
                        FilterChip(
                            selected = config.landscape,
                            onClick = { onConfigChange(config.copy(landscape = true)) },
                            label = { Text("가로 (Landscape)") }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "여백 설정",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrintMarginMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.marginMode == mode,
                                onClick = { onConfigChange(config.copy(marginMode = mode)) },
                                label = {
                                    Text(
                                        text = when (mode) {
                                            PrintMarginMode.ORIGINAL -> "원본"
                                            PrintMarginMode.NARROW -> "좁게"
                                            PrintMarginMode.NORMAL -> "표준"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirmPrint) {
                Text("인쇄 / PDF 열기")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}
