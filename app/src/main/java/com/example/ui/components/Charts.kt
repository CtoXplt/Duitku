package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DuitkuTheme
import com.example.ui.theme.InkBlack
import com.example.ui.theme.tabularNumbers
import com.example.ui.viewmodel.DayBarPoint
import com.example.ui.viewmodel.DonutSlice
import com.example.ui.viewmodel.PeriodBarPoint
import com.example.ui.viewmodel.TrendLinePoint
import com.example.util.Formatters
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Signature Neobrutalist pill-track vertical bar chart (matching Screen 2 in the reference):
 * white capsule tracks with 2dp ink black borders and rising colored liquid bars.
 */
@Composable
fun MiniSevenDayBarChart(
    days: List<DayBarPoint>,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(days) { started = true }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "mini_bar_anim"
    )

    var selectedIdx by remember(days) {
        mutableStateOf(
            days.indices.maxByOrNull { max(days[it].income, days[it].expense) }
        )
    }

    val maxAmount = remember(days) {
        max(1L, days.maxOfOrNull { max(it.income, it.expense) } ?: 1L)
    }

    val selectedPoint = selectedIdx?.let { days.getOrNull(it) }

    Column(modifier = modifier.fillMaxWidth()) {
        // Floating Ink Black pill badge showing selected day's totals (like "16,520" pill in reference)
        if (selectedPoint != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(InkBlack)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${selectedPoint.label}: +${Formatters.formatCompactRupiah(selectedPoint.income)} / -${Formatters.formatCompactRupiah(selectedPoint.expense)}",
                        style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .pointerInput(days) {
                    detectTapGestures { offset ->
                        if (days.isEmpty()) return@detectTapGestures
                        val idx = ((offset.x / size.width) * days.size).toInt()
                            .coerceIn(0, days.lastIndex)
                        selectedIdx = idx
                    }
                }
        ) {
            val count = days.size.coerceAtLeast(1)
            val groupWidth = size.width / count
            val capsuleW = (groupWidth * 0.56f).coerceIn(22f, 54f)
            val strokePx = 2.dp.toPx()
            val trackTop = 4f
            val trackH = size.height - 8f

            days.forEachIndexed { index, point ->
                val left = groupWidth * index + (groupWidth - capsuleW) / 2f
                val corner = CornerRadius(capsuleW / 2f, capsuleW / 2f)

                // White pill track background
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(left, trackTop),
                    size = Size(capsuleW, trackH),
                    cornerRadius = corner
                )

                val clipCapsule = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = left,
                            top = trackTop,
                            right = left + capsuleW,
                            bottom = trackTop + trackH,
                            cornerRadius = corner
                        )
                    )
                }

                clipPath(clipCapsule) {
                    val netMax = max(point.income, point.expense)
                    val totalRatio = (netMax.toFloat() / maxAmount.toFloat()).coerceIn(0f, 1f)
                    if (netMax > 0L) {
                        val barColor = when {
                            point.expense > point.income -> colors.cardCoral
                            index == selectedIdx -> colors.cardMint
                            else -> colors.cardSky
                        }
                        val fillH = max(trackH * totalRatio * progress, capsuleW * 0.65f)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, trackTop + trackH - fillH),
                            size = Size(capsuleW, fillH + 4f),
                            cornerRadius = corner
                        )

                        // If both income & expense exist on same day, show inner accent bar
                        if (point.income > 0L && point.expense > 0L) {
                            val smaller = minOf(point.income, point.expense)
                            val smallerColor = if (point.income < point.expense) colors.cardMint else colors.cardCoral
                            val innerH = max(trackH * (smaller.toFloat() / maxAmount.toFloat()) * progress, capsuleW * 0.4f)
                            drawRoundRect(
                                color = smallerColor,
                                topLeft = Offset(left + capsuleW * 0.22f, trackTop + trackH - innerH),
                                size = Size(capsuleW * 0.56f, innerH + 4f),
                                cornerRadius = CornerRadius(capsuleW * 0.28f, capsuleW * 0.28f)
                            )
                        }
                    }
                }

                // Crisp ink border around capsule
                drawRoundRect(
                    color = colors.inkBorder,
                    topLeft = Offset(left, trackTop),
                    size = Size(capsuleW, trackH),
                    cornerRadius = corner,
                    style = Stroke(width = if (index == selectedIdx) strokePx * 1.25f else strokePx)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            days.forEachIndexed { idx, pt ->
                val isSel = idx == selectedIdx
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isSel) colors.onPastel else colors.onPastel.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun InteractiveDonutChart(
    slices: List<DonutSlice>,
    totalExpense: Long,
    selectedIndex: Int?,
    onSelectSlice: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(slices) { started = true }
    val sweepFactor by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "donut_sweep"
    )

    val selectedSlice = selectedIndex?.let { slices.getOrNull(it) }

    Box(
        modifier = modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(slices, selectedIndex) {
                    detectTapGestures { offset ->
                        if (slices.isEmpty()) return@detectTapGestures
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val dist = hypot(dx, dy)
                        val outerR = minOf(cx, cy) - 10f
                        val innerR = outerR * 0.54f
                        if (dist in innerR..outerR) {
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                            if (angle < 0f) angle += 360f
                            var acc = 0f
                            var hit: Int? = null
                            slices.forEachIndexed { idx, slice ->
                                val sweep = (slice.percentage / 100f) * 360f
                                if (angle in acc..(acc + sweep)) {
                                    hit = idx
                                }
                                acc += sweep
                            }
                            onSelectSlice(if (hit == selectedIndex) null else hit)
                        } else {
                            onSelectSlice(null)
                        }
                    }
                }
        ) {
            val strokeBase = size.minDimension * 0.175f
            val diameter = size.minDimension - strokeBase - 24f
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val borderStroke = 2.dp.toPx()

            if (slices.isEmpty() || totalExpense <= 0L) {
                drawArc(
                    color = colors.surfaceElevated,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(diameter, diameter),
                    style = Stroke(width = strokeBase, cap = StrokeCap.Round)
                )
            } else {
                var startAngle = -90f
                val gapDegrees = if (slices.size > 1) 3f else 0f
                slices.forEachIndexed { index, slice ->
                    val rawSweep = (slice.percentage / 100f) * 360f * sweepFactor
                    val drawSweep = (rawSweep - gapDegrees).coerceAtLeast(1.5f)
                    val isSelected = selectedIndex == index
                    val strokeW = if (isSelected) strokeBase * 1.16f else strokeBase
                    val sliceColor = slice.category.parsedColor()

                    // Ink outline under slice
                    drawArc(
                        color = colors.inkBorder,
                        startAngle = startAngle - 0.5f,
                        sweepAngle = drawSweep + 1f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeW + borderStroke * 2f, cap = StrokeCap.Butt)
                    )
                    drawArc(
                        color = sliceColor,
                        startAngle = startAngle,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                    )
                    startAngle += rawSweep
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .size(106.dp)
                .clip(CircleShape)
                .background(colors.surface)
                .border(2.dp, colors.inkBorder, CircleShape)
                .padding(10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = selectedSlice?.category?.name ?: "Keluar",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = Formatters.formatCompactRupiah(selectedSlice?.amount ?: totalExpense),
                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                fontWeight = FontWeight.ExtraBold,
                color = colors.text,
                maxLines = 1
            )
            if (selectedSlice != null) {
                Text(
                    text = "${selectedSlice.percentage.roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                    fontWeight = FontWeight.Bold,
                    color = colors.expense
                )
            }
        }
    }
}

@Composable
fun IncomeExpenseBarChart(
    points: List<PeriodBarPoint>,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(points) { started = true }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "period_bar_anim"
    )

    val maxVal = remember(points) {
        max(1L, points.maxOfOrNull { max(it.income, it.expense) } ?: 1L)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp)
        ) {
            val chartH = size.height - 10f
            val borderStroke = 1.6.dp.toPx()

            // Crisp baseline
            drawLine(
                color = colors.inkBorder,
                start = Offset(0f, chartH),
                end = Offset(size.width, chartH),
                strokeWidth = 2.dp.toPx()
            )

            if (points.isEmpty()) return@Canvas
            val groupW = size.width / points.size
            val barW = (groupW * 0.34f).coerceIn(5f, 20f)
            val gap = (barW * 0.25f).coerceAtLeast(2f)

            points.forEachIndexed { idx, pt ->
                val cx = groupW * idx + groupW / 2f
                val incH = ((pt.income.toFloat() / maxVal.toFloat()) * (chartH - 10f)) * progress
                val expH = ((pt.expense.toFloat() / maxVal.toFloat()) * (chartH - 10f)) * progress

                if (pt.income > 0L) {
                    val h = max(incH, 6f)
                    val corner = CornerRadius(barW / 2f, barW / 2f)
                    val tl = Offset(cx - gap / 2f - barW, chartH - h)
                    drawRoundRect(color = colors.cardMint, topLeft = tl, size = Size(barW, h), cornerRadius = corner)
                    drawRoundRect(
                        color = colors.inkBorder,
                        topLeft = tl,
                        size = Size(barW, h),
                        cornerRadius = corner,
                        style = Stroke(width = borderStroke)
                    )
                }
                if (pt.expense > 0L) {
                    val h = max(expH, 6f)
                    val corner = CornerRadius(barW / 2f, barW / 2f)
                    val tl = Offset(cx + gap / 2f, chartH - h)
                    drawRoundRect(color = colors.cardCoral, topLeft = tl, size = Size(barW, h), cornerRadius = corner)
                    drawRoundRect(
                        color = colors.inkBorder,
                        topLeft = tl,
                        size = Size(barW, h),
                        cornerRadius = corner,
                        style = Stroke(width = borderStroke)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        val step = when {
            points.size > 20 -> 5
            points.size > 12 -> 3
            else -> 1
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, pt ->
                val showLabel = idx % step == 0 || idx == points.lastIndex
                Text(
                    text = if (showLabel) pt.label else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun BalanceTrendLineChart(
    points: List<TrendLinePoint>,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(points) { started = true }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "line_chart_anim"
    )

    val fillAccent = if ((points.lastOrNull()?.balance ?: 0L) >= 0L) colors.cardMint else colors.cardCoral

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
        ) {
            if (points.size < 2) {
                drawLine(
                    color = colors.inkBorder,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 2.dp.toPx()
                )
                return@Canvas
            }

            val minVal = points.minOf { it.balance }.coerceAtMost(0L)
            val maxVal = points.maxOf { it.balance }.coerceAtLeast(1L)
            val range = (maxVal - minVal).coerceAtLeast(1L).toFloat()
            val padY = 16f
            val usableH = size.height - padY * 2f

            fun yFor(value: Long): Float {
                val norm = (value - minVal).toFloat() / range
                return size.height - padY - (norm * usableH * progress)
            }

            val zeroY = yFor(0L)
            drawLine(
                color = colors.inkBorder.copy(alpha = 0.25f),
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.5.dp.toPx()
            )

            val stepX = size.width / (points.size - 1).coerceAtLeast(1)
            val linePath = Path()
            val fillPath = Path()

            val coords = points.mapIndexed { idx, pt ->
                Offset(idx * stepX, yFor(pt.balance))
            }

            coords.forEachIndexed { idx, offset ->
                if (idx == 0) {
                    linePath.moveTo(offset.x, offset.y)
                    fillPath.moveTo(offset.x, size.height - padY)
                    fillPath.lineTo(offset.x, offset.y)
                } else {
                    val prev = coords[idx - 1]
                    val midX = (prev.x + offset.x) / 2f
                    linePath.cubicTo(midX, prev.y, midX, offset.y, offset.x, offset.y)
                    fillPath.cubicTo(midX, prev.y, midX, offset.y, offset.x, offset.y)
                }
            }

            fillPath.lineTo(coords.last().x, size.height - padY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fillAccent.copy(alpha = 0.45f),
                        fillAccent.copy(alpha = 0.04f)
                    )
                )
            )
            drawPath(
                path = linePath,
                color = colors.inkBorder,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            if (points.size <= 14) {
                coords.forEach { offset ->
                    drawCircle(
                        color = colors.inkBorder,
                        radius = 7.dp.toPx(),
                        center = offset
                    )
                    drawCircle(
                        color = fillAccent,
                        radius = 4.5.dp.toPx(),
                        center = offset
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        val step = when {
            points.size > 20 -> 5
            points.size > 12 -> 3
            else -> 1
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, pt ->
                val showLabel = idx % step == 0 || idx == points.lastIndex
                Text(
                    text = if (showLabel) pt.label else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
