package com.example.myapplication.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.ui.theme.NumberStyle
import com.example.myapplication.util.Fmt
import kotlin.math.abs
import kotlin.math.max

@Composable
fun Sparkline(values: List<Double>, modifier: Modifier = Modifier, color: Color? = null, baseline: Double? = null) {
    if (values.size < 2) return
    val c = color ?: if (values.last() >= (baseline ?: values.first())) AppColors.market.gain else AppColors.market.loss
    Canvas(modifier) {
        var lo = values.min()
        var hi = values.max()
        baseline?.let { lo = minOf(lo, it); hi = maxOf(hi, it) }
        val range = (hi - lo).takeIf { it > 0 } ?: 1.0
        val stepX = size.width / (values.size - 1)
        fun y(v: Double) = (size.height * (1 - (v - lo) / range)).toFloat()
        val path = Path()
        values.forEachIndexed { i, v -> if (i == 0) path.moveTo(0f, y(v)) else path.lineTo(i * stepX, y(v)) }
        val area = Path().apply { addPath(path); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(area, Brush.verticalGradient(listOf(c.copy(alpha = 0.22f), Color.Transparent)))
        drawPath(path, c, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
        baseline?.let {
            drawLine(c.copy(alpha = 0.35f), Offset(0f, y(it)), Offset(size.width, y(it)), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 4f)))
        }
    }
}

/** Area chart for time series such as account value or drawdown. */
@Composable
fun AreaChart(
    points: List<Pair<Long, Double>>,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
    color: Color? = null,
    format: (Double) -> String = { Fmt.compact(it) },
    secondary: List<Pair<Long, Double>>? = null,
    secondaryColor: Color = AppColors.market.neutral,
    fromZero: Boolean = false,
) {
    if (points.size < 2) return
    val tm = rememberTextMeasurer()
    val axis = MaterialTheme.colorScheme.onSurfaceVariant
    val grid = AppColors.market.chartGrid
    val c = color ?: if (points.last().second >= points.first().second) AppColors.market.gain else AppColors.market.loss
    Canvas(modifier.fillMaxWidth().height(height)) {
        val axisW = 52.dp.toPx()
        val timeH = 16.dp.toPx()
        val w = size.width - axisW
        val h = size.height - timeH
        val all = points.map { it.second } + (secondary?.map { it.second } ?: emptyList())
        var lo = all.min()
        var hi = all.max()
        if (fromZero) { hi = maxOf(hi, 0.0); lo = minOf(lo, 0.0) }
        val pad = ((hi - lo).takeIf { it > 0 } ?: abs(hi).coerceAtLeast(1.0)) * 0.08
        lo -= pad; hi += pad
        val t0 = points.first().first
        val t1 = points.last().first
        val span = (t1 - t0).coerceAtLeast(1)
        fun x(t: Long) = (w * (t - t0) / span.toDouble()).toFloat()
        fun y(v: Double) = (h * (1 - (v - lo) / (hi - lo))).toFloat()
        for (g in 0..3) {
            val v = lo + (hi - lo) * g / 3
            drawLine(grid, Offset(0f, y(v)), Offset(w, y(v)), 1f)
            val l = tm.measure(format(v), TextStyle(color = axis, fontSize = 9.sp))
            drawText(l, topLeft = Offset(size.width - l.size.width, y(v) - l.size.height / 2f))
        }
        val timeStyle = TextStyle(color = axis, fontSize = 9.sp)
        val gap = 8.dp.toPx()
        val first = tm.measure(Fmt.shortDate(t0), timeStyle)
        drawText(first, topLeft = Offset(0f, h + 3.dp.toPx()))
        var lastX = w - first.size.width.toFloat()
        if (Fmt.shortDate(t1) != Fmt.shortDate(t0)) {
            val last = tm.measure(Fmt.shortDate(t1), timeStyle)
            lastX = (w - last.size.width).coerceAtLeast(first.size.width + gap)
            drawText(last, topLeft = Offset(lastX, h + 3.dp.toPx()))
        }
        val tm0 = t0 + span / 2
        val midText = Fmt.shortDate(tm0)
        if (midText != Fmt.shortDate(t0) && midText != Fmt.shortDate(t1)) {
            val mid = tm.measure(midText, timeStyle)
            val mx = x(tm0) - mid.size.width / 2f
            if (mx > first.size.width + gap && mx + mid.size.width < lastX - gap) {
                drawText(mid, topLeft = Offset(mx, h + 3.dp.toPx()))
            }
        }
        secondary?.takeIf { it.size >= 2 }?.let { s ->
            val p = Path()
            s.forEachIndexed { i, (t, v) -> if (i == 0) p.moveTo(x(t), y(v)) else p.lineTo(x(t), y(v)) }
            drawPath(p, secondaryColor, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
        }
        val path = Path()
        points.forEachIndexed { i, (t, v) -> if (i == 0) path.moveTo(x(t), y(v)) else path.lineTo(x(t), y(v)) }
        val baseY = if (fromZero) y(0.0) else h
        val area = Path().apply { addPath(path); lineTo(x(t1), baseY); lineTo(x(t0), baseY); close() }
        drawPath(area, Brush.verticalGradient(listOf(c.copy(alpha = 0.25f), c.copy(alpha = 0.02f))))
        drawPath(path, c, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** Grouped vertical bars for financial statement lines across years. */
@Composable
fun BarChart(
    values: List<Double?>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    color: Color = AppColors.market.chartAccent,
) {
    if (values.all { it == null }) return
    val tm = rememberTextMeasurer()
    val axis = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val loss = AppColors.market.loss
    Canvas(modifier.fillMaxWidth().height(height)) {
        val labelH = 16.dp.toPx()
        val valueH = 14.dp.toPx()
        val h = size.height - labelH - valueH
        val nums = values.map { it ?: 0.0 }
        val hi = max(nums.max(), 0.0)
        val lo = minOf(nums.min(), 0.0)
        val range = (hi - lo).takeIf { it > 0 } ?: 1.0
        val zeroY = valueH + (h * (hi / range)).toFloat()
        val slot = size.width / values.size
        val barW = slot * 0.56f
        drawLine(axis.copy(alpha = 0.3f), Offset(0f, zeroY), Offset(size.width, zeroY), 1f)
        values.forEachIndexed { i, v ->
            val cx = slot * i + slot / 2
            if (v != null) {
                val bh = (abs(v) / range * h).toFloat()
                val top = if (v >= 0) zeroY - bh else zeroY
                val col = if (v >= 0) color else loss
                val alpha = if (i == values.lastIndex) 1f else 0.55f
                drawRoundRect(col.copy(alpha = alpha), Offset(cx - barW / 2, top), Size(barW, max(bh, 1f)), CornerRadius(4.dp.toPx()))
                val vl = tm.measure(Fmt.compact(v), TextStyle(color = onSurface, fontSize = 9.sp))
                val vy = if (v >= 0) top - vl.size.height - 1.dp.toPx() else top + bh + 1.dp.toPx()
                drawText(vl, topLeft = Offset(cx - vl.size.width / 2f, vy.coerceIn(0f, size.height - labelH - vl.size.height)))
            }
            val l = tm.measure(labels.getOrElse(i) { "" }, TextStyle(color = axis, fontSize = 10.sp))
            drawText(l, topLeft = Offset(cx - l.size.width / 2f, size.height - labelH + 2.dp.toPx()))
        }
    }
}

data class DonutSlice(val label: String, val value: Double, val share: Double)

@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    size: Dp = 150.dp,
    center: @Composable BoxScope.() -> Unit = {},
) {
    val palette = AppColors.market.palette
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(size)) {
                val stroke = 18.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                var start = -90f
                slices.forEachIndexed { i, s ->
                    val sweep = (s.share * 360).toFloat()
                    if (sweep > 0.5f) {
                        drawArc(palette[i % palette.size], start + 1f, (sweep - 2f).coerceAtLeast(0.5f), false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                    }
                    start += sweep
                }
            }
            center()
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.take(7).forEachIndexed { i, s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(palette[i % palette.size]))
                    Spacer(Modifier.width(8.dp))
                    Text(s.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(Fmt.pct(s.share, 1), style = MaterialTheme.typography.bodySmall.merge(NumberStyle), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun Histogram(bins: List<Pair<Double, Int>>, modifier: Modifier = Modifier, height: Dp = 110.dp) {
    if (bins.isEmpty()) return
    val tm = rememberTextMeasurer()
    val axis = MaterialTheme.colorScheme.onSurfaceVariant
    val gain = AppColors.market.gain
    val loss = AppColors.market.loss
    val neutral = AppColors.market.neutral
    Canvas(modifier.fillMaxWidth().height(height)) {
        val labelH = 14.dp.toPx()
        val h = size.height - labelH
        val maxC = bins.maxOf { it.second }.coerceAtLeast(1)
        val slot = size.width / bins.size
        bins.forEachIndexed { i, (b, count) ->
            val bh = h * count / maxC
            val col = when { b > 0 -> gain; b < 0 -> loss; else -> neutral }
            drawRoundRect(col.copy(alpha = 0.75f), Offset(slot * i + slot * 0.12f, h - bh), Size(slot * 0.76f, bh), CornerRadius(3f))
            if (i % 4 == 0 || i == bins.lastIndex) {
                val txt = (if (b > 0) "+" else "") + Fmt.num(b * 100, 0) + "%"
                val l = tm.measure(txt, TextStyle(color = axis, fontSize = 9.sp))
                drawText(l, topLeft = Offset(slot * i + slot / 2 - l.size.width / 2f, h + 2.dp.toPx()))
            }
        }
    }
}

/** RSI style oscillator with reference bands. */
@Composable
fun OscillatorChart(
    series: List<Double?>,
    modifier: Modifier = Modifier,
    height: Dp = 100.dp,
    min: Double = 0.0,
    max: Double = 100.0,
    bands: List<Double> = listOf(30.0, 70.0),
    color: Color = AppColors.market.chartAccent,
) {
    val tm = rememberTextMeasurer()
    val axis = MaterialTheme.colorScheme.onSurfaceVariant
    val grid = AppColors.market.chartGrid
    val loss = AppColors.market.loss
    val gain = AppColors.market.gain
    Canvas(modifier.fillMaxWidth().height(height)) {
        val axisW = 28.dp.toPx()
        val w = size.width - axisW
        fun y(v: Double) = (size.height * (1 - (v - min) / (max - min))).toFloat()
        if (bands.size == 2) {
            drawRect(grid, Offset(0f, y(bands[1])), Size(w, y(bands[0]) - y(bands[1])))
            drawLine(loss.copy(alpha = 0.5f), Offset(0f, y(bands[1])), Offset(w, y(bands[1])), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
            drawLine(gain.copy(alpha = 0.5f), Offset(0f, y(bands[0])), Offset(w, y(bands[0])), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
        }
        bands.forEach { b ->
            val l = tm.measure(Fmt.num(b, 0), TextStyle(color = axis, fontSize = 9.sp))
            drawText(l, topLeft = Offset(size.width - l.size.width, y(b) - l.size.height / 2f))
        }
        val step = w / series.size.coerceAtLeast(1)
        val path = Path()
        var started = false
        series.forEachIndexed { i, v ->
            v ?: return@forEachIndexed
            val px = step * i + step / 2
            if (!started) { path.moveTo(px, y(v)); started = true } else path.lineTo(px, y(v))
        }
        drawPath(path, color, style = Stroke(1.8.dp.toPx()))
    }
}

@Composable
fun MacdChart(macd: List<Double?>, signal: List<Double?>, hist: List<Double?>, modifier: Modifier = Modifier, height: Dp = 110.dp) {
    val gain = AppColors.market.gain
    val loss = AppColors.market.loss
    val accent = AppColors.market.chartAccent
    val gold = AppColors.market.gold
    Canvas(modifier.fillMaxWidth().height(height)) {
        val all = (macd + signal + hist).filterNotNull()
        if (all.isEmpty()) return@Canvas
        val m = all.maxOf { abs(it) }.takeIf { it > 0 } ?: 1.0
        fun y(v: Double) = (size.height / 2 * (1 - v / (m * 1.1))).toFloat()
        val step = size.width / hist.size.coerceAtLeast(1)
        drawLine(Color.Gray.copy(alpha = 0.3f), Offset(0f, y(0.0)), Offset(size.width, y(0.0)), 1f)
        hist.forEachIndexed { i, v ->
            v ?: return@forEachIndexed
            val top = minOf(y(v), y(0.0))
            val bottom = maxOf(y(v), y(0.0))
            drawRect((if (v >= 0) gain else loss).copy(alpha = 0.55f), Offset(step * i + step * 0.15f, top), Size(step * 0.7f, bottom - top))
        }
        fun line(s: List<Double?>, c: Color) {
            val p = Path(); var st = false
            s.forEachIndexed { i, v ->
                v ?: return@forEachIndexed
                val px = step * i + step / 2
                if (!st) { p.moveTo(px, y(v)); st = true } else p.lineTo(px, y(v))
            }
            drawPath(p, c, style = Stroke(1.5.dp.toPx()))
        }
        line(macd, accent)
        line(signal, gold)
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
