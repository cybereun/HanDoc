package com.handoc.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.io.ByteArrayOutputStream

private data class SignatureStroke(
    val points: List<Offset>,
    val color: Color,
    val strokeWidthPx: Float
)

private val SignatureColors = listOf(
    Color(0xFF0F172A), // 검정
    Color(0xFF1E4E8C), // 파랑
    Color(0xFFDC2626)  // 빨강
)

/**
 * Finger & Galaxy S-Pen handwriting signature pad that exports a crisp transparent PNG
 * ready to be inserted directly into HWP/HWPX documents via rHWP `insertPictureEx`.
 */
@Composable
fun SignaturePadDialog(
    onDismiss: () -> Unit,
    onConfirmPng: (pngBytes: ByteArray, widthPx: Int, heightPx: Int) -> Unit
) {
    val strokes = remember { mutableStateListOf<SignatureStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(SignatureColors.first()) }
    var strokeWidthPx by remember { mutableFloatStateOf(7f) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "서명(사인) 그리기",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "손가락이나 S펜으로 아래 영역에 서명하세요. 투명 배경 PNG로 문서에 깔끔하게 삽입됩니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Color & stroke width controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SignatureColors.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selectedColor == c) 3.dp else 1.dp,
                                        color = if (selectedColor == c) MaterialTheme.colorScheme.primary else Color.LightGray,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = c }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = strokeWidthPx == 5f,
                            onClick = { strokeWidthPx = 5f },
                            label = { Text("얇게", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = strokeWidthPx == 7f,
                            onClick = { strokeWidthPx = 7f },
                            label = { Text("보통", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = strokeWidthPx == 11f,
                            onClick = { strokeWidthPx = 11f },
                            label = { Text("굵게", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Drawing Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(selectedColor, strokeWidthPx) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    activePoints = listOf(offset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activePoints = activePoints + change.position
                                },
                                onDragEnd = {
                                    if (activePoints.isNotEmpty()) {
                                        strokes.add(SignatureStroke(activePoints, selectedColor, strokeWidthPx))
                                        activePoints = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    activePoints = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle baseline guide
                        val guideY = size.height * 0.78f
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(24f, guideY),
                            end = Offset(size.width - 24f, guideY),
                            strokeWidth = 2f
                        )

                        fun drawStrokePath(pts: List<Offset>, color: Color, width: Float) {
                            if (pts.isEmpty()) return
                            if (pts.size == 1) {
                                drawCircle(color = color, radius = width / 2f, center = pts.first())
                                return
                            }
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x, pts[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(
                                    width = width,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        strokes.forEach { s -> drawStrokePath(s.points, s.color, s.strokeWidthPx) }
                        drawStrokePath(activePoints, selectedColor, strokeWidthPx)
                    }

                    if (strokes.isEmpty() && activePoints.isEmpty()) {
                        Text(
                            text = "여기에 서명해 주세요",
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        enabled = strokes.isNotEmpty()
                    ) {
                        Text("한 획 취소")
                    }
                    TextButton(
                        onClick = { strokes.clear() },
                        enabled = strokes.isNotEmpty()
                    ) {
                        Text("모두 지우기")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = strokes.isNotEmpty(),
                onClick = {
                    val (pngBytes, outW, outH) = renderSignaturePng(strokes, canvasSize)
                    onConfirmPng(pngBytes, outW, outH)
                }
            ) {
                Text("문서에 삽입")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}

private fun renderSignaturePng(
    strokes: List<SignatureStroke>,
    canvasSize: IntSize
): Triple<ByteArray, Int, Int> {
    val outW = 640
    val outH = 260
    val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val scaleX = outW.toFloat() / canvasSize.width.coerceAtLeast(1)
    val scaleY = outH.toFloat() / canvasSize.height.coerceAtLeast(1)
    val strokeScale = (scaleX + scaleY) / 2f

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    for (s in strokes) {
        if (s.points.isEmpty()) continue
        paint.color = s.color.toArgb()
        paint.strokeWidth = s.strokeWidthPx * strokeScale
        if (s.points.size == 1) {
            paint.style = Paint.Style.FILL
            canvas.drawCircle(s.points[0].x * scaleX, s.points[0].y * scaleY, paint.strokeWidth / 2f, paint)
            paint.style = Paint.Style.STROKE
        } else {
            val path = AndroidPath()
            path.moveTo(s.points[0].x * scaleX, s.points[0].y * scaleY)
            for (i in 1 until s.points.size) {
                path.lineTo(s.points[i].x * scaleX, s.points[i].y * scaleY)
            }
            canvas.drawPath(path, paint)
        }
    }

    val baos = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
    bitmap.recycle()
    return Triple(baos.toByteArray(), outW, outH)
}
