package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElevateThemeTokens
import com.example.ui.theme.MonoFontFamily

data class ChartDatum(
    val label: String,
    val value: Float,
    val detail: String = "",
    val color: Color? = null
)

@Composable
fun InteractiveBarChart(
    data: List<ChartDatum>,
    modifier: Modifier = Modifier,
    maxValueOverride: Float? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    heightDp: Int = 160,
    unitSuffix: String = "%"
) {
    val reducedMotion = ElevateThemeTokens.reducedMotion
    var selectedIdx by remember(data) { mutableIntStateOf(-1) }
    val animFactor by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reducedMotion) tween(0) else tween(450),
        label = "bar_anim"
    )
    val maxVal = (maxValueOverride ?: (data.maxOfOrNull { it.value } ?: 1f)).coerceAtLeast(1f)
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
    val selectedColor = MaterialTheme.colorScheme.tertiary

    Column(modifier = modifier.fillMaxWidth()) {
        if (selectedIdx in data.indices) {
            val d = data[selectedIdx]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElevateThemeTokens.colors.surfaceHigh)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = d.label + if (d.detail.isNotBlank()) " · ${d.detail}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${if (d.value % 1f == 0f) d.value.toInt() else String.format(java.util.Locale.US, "%.1f", d.value)}$unitSuffix",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = selectedColor
                )
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .pointerInput(data) {
                    detectTapGestures { offset ->
                        if (data.isEmpty()) return@detectTapGestures
                        val slot = size.width.toFloat() / data.size
                        val idx = (offset.x / slot).toInt().coerceIn(0, data.lastIndex)
                        selectedIdx = if (selectedIdx == idx) -1 else idx
                    }
                }
        ) {
            if (data.isEmpty()) return@Canvas
            val n = data.size
            val slotW = size.width / n
            val barW = (slotW * 0.56f).coerceIn(6.dp.toPx(), 32.dp.toPx())
            val usableH = size.height - 6.dp.toPx()

            data.forEachIndexed { idx, item ->
                val centerX = slotW * idx + slotW / 2f
                val left = centerX - barW / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 2.dp.toPx()),
                    size = Size(barW, usableH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                val ratio = (item.value / maxVal).coerceIn(0f, 1f) * animFactor
                val barH = (usableH * ratio).coerceAtLeast(if (item.value > 0f) 4.dp.toPx() else 0f)
                if (barH > 0f) {
                    val col = if (idx == selectedIdx) selectedColor else (item.color ?: accentColor)
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(left, 2.dp.toPx() + usableH - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            data.forEachIndexed { idx, item ->
                val showLabel = data.size <= 12 || idx % 2 == 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedIdx = if (selectedIdx == idx) -1 else idx },
                    contentAlignment = Alignment.Center
                ) {
                    if (showLabel) {
                        Text(
                            text = item.label.take(3),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = if (idx == selectedIdx) MaterialTheme.colorScheme.onSurface
                            else ElevateThemeTokens.colors.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveLineChart(
    data: List<ChartDatum>,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    maxValueOverride: Float? = 100f,
    heightDp: Int = 165,
    unitSuffix: String = "%"
) {
    val reducedMotion = ElevateThemeTokens.reducedMotion
    var selectedIdx by remember(data) { mutableIntStateOf(-1) }
    val animFactor by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reducedMotion) tween(0) else tween(500),
        label = "line_anim"
    )
    val maxVal = (maxValueOverride ?: (data.maxOfOrNull { it.value } ?: 1f)).coerceAtLeast(1f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val selectedColor = MaterialTheme.colorScheme.tertiary

    Column(modifier = modifier.fillMaxWidth()) {
        if (selectedIdx in data.indices) {
            val d = data[selectedIdx]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElevateThemeTokens.colors.surfaceHigh)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = d.label + if (d.detail.isNotBlank()) " · ${d.detail}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${d.value.toInt()}$unitSuffix",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = selectedColor
                )
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .pointerInput(data) {
                    detectTapGestures { offset ->
                        if (data.isEmpty()) return@detectTapGestures
                        val step = if (data.size <= 1) size.width.toFloat()
                        else size.width.toFloat() / (data.size - 1)
                        val idx = if (data.size <= 1) 0
                        else kotlin.math.round(offset.x / step).toInt().coerceIn(0, data.lastIndex)
                        selectedIdx = if (selectedIdx == idx) -1 else idx
                    }
                }
        ) {
            val padY = 12.dp.toPx()
            val usableH = size.height - padY * 2
            listOf(0f, 0.5f, 1f).forEach { level ->
                val y = padY + usableH * (1f - level)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            if (data.size < 2) return@Canvas
            val stepX = size.width / (data.size - 1)
            val pts = data.mapIndexed { idx, d ->
                val x = idx * stepX
                val y = padY + usableH * (1f - (d.value / maxVal).coerceIn(0f, 1f) * animFactor)
                Offset(x, y)
            }
            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
            }
            val areaPath = Path().apply {
                addPath(linePath)
                lineTo(pts.last().x, padY + usableH)
                lineTo(pts.first().x, padY + usableH)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.28f), accentColor.copy(alpha = 0.01f)),
                    startY = padY,
                    endY = padY + usableH
                )
            )
            drawPath(
                path = linePath,
                color = accentColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            pts.forEachIndexed { idx, p ->
                val isSel = idx == selectedIdx
                drawCircle(
                    color = if (isSel) selectedColor else accentColor,
                    radius = if (isSel) 5.5.dp.toPx() else 3.dp.toPx(),
                    center = p
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            data.forEachIndexed { idx, d ->
                if (data.size <= 7 || idx == 0 || idx == data.lastIndex || idx % 3 == 0) {
                    Text(
                        text = d.label.take(3),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = if (idx == selectedIdx) MaterialTheme.colorScheme.onSurface
                        else ElevateThemeTokens.colors.textMuted
                    )
                }
            }
        }
    }
}

@Composable
fun HorizontalProgressBarRow(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = ElevateThemeTokens.reducedMotion
    val anim by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else tween(380),
        label = "horiz_bar"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = ElevateThemeTokens.colors.textMuted
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(anim)
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color)
            )
        }
    }
}
