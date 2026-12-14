package com.example.myapplication.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.model.Candle
import com.example.myapplication.domain.analytics.Indicators
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.util.Fmt
import kotlin.math.max
import kotlin.math.roundToInt

enum class ChartType { LINE, CANDLES }

data class ChartOverlays(
    val sma50: Boolean = false,
    val sma200: Boolean = false,
    val bollinger: Boolean = false,
    val volume: Boolean = true,
)

private fun DrawScope.label(tm: TextMeasurer, text: String, x: Float, y: Float, color: Color, alignRight: Boolean = false, size: Float = 10f) {
    val layout = tm.measure(text, TextStyle(color = color, fontSize = size.sp))
    val dx = if (alignRight) x - layout.size.width else x
    drawText(layout, topLeft = Offset(dx, y - layout.size.height / 2f))
}

@Composable
fun PriceChart(
    candles: List<Candle>,
    type: ChartType,
    overlays: ChartOverlays,
    intraday: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 280.dp,
    baseline: Double? = null,
    onHover: (Candle?) -> Unit = {},
) {
    val tm = rememberTextMeasurer()
    val colors = AppColors.market
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val onSurface = MaterialTheme.colorScheme.onSurface
    var hover by remember(candles) { mutableStateOf<Int?>(null) }

    val closes = remember(candles) { candles.map { it.close } }
    val sma50 = remember(candles, overlays.sma50) { if (overlays.sma50) Indicators.sma(closes, 50) else null }
    val sma200 = remember(candles, overlays.sma200) { if (overlays.sma200) Indicators.sma(closes, 200) else null }
    val bands = remember(candles, overlays.bollinger) { if (overlays.bollinger) Indicators.bollinger(closes) else null }

    if (candles.size < 2) return

    val up = closes.last() >= (baseline ?: closes.first())
    val lineColor = if (up) colors.gain else colors.loss

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(candles) {
                detectTapGestures(onTap = { pos ->
                    val axisW = 58.dp.toPx()
                    val w = size.width - axisW
                    val idx = ((pos.x / w) * candles.size).toInt().coerceIn(0, candles.lastIndex)
                    hover = if (hover != null) null else idx
                    onHover(hover?.let { candles[it] })
                })
            }
            .pointerInput(candles) {
                detectHorizontalDragGestures(
                    onDragStart = { pos ->
                        val w = size.width - 58.dp.toPx()
                        hover = ((pos.x / w) * candles.size).toInt().coerceIn(0, candles.lastIndex)
                        onHover(candles[hover!!])
                    },
                    onDragEnd = { hover = null; onHover(null) },
                    onDragCancel = { hover = null; onHover(null) },
                    onHorizontalDrag = { change, _ ->
                        val w = size.width - 58.dp.toPx()
                        hover = ((change.position.x / w) * candles.size).toInt().coerceIn(0, candles.lastIndex)
                        onHover(candles[hover!!])
                    },
                )
            }
    ) {
        val axisW = 58.dp.toPx()
        val timeH = 18.dp.toPx()
        val chartW = size.width - axisW
        val volH = if (overlays.volume) size.height * 0.16f else 0f
        val priceH = size.height - timeH - volH - (if (overlays.volume) 6.dp.toPx() else 0f)
        val n = candles.size
        val step = chartW / n

        var lo = if (type == ChartType.CANDLES) candles.minOf { it.low } else closes.min()
        var hi = if (type == ChartType.CANDLES) candles.maxOf { it.high } else closes.max()
        listOfNotNull(sma50, sma200, bands?.upper, bands?.lower).forEach { s ->
            s.filterNotNull().takeIf { it.isNotEmpty() }?.let { lo = minOf(lo, it.min()); hi = maxOf(hi, it.max()) }
        }
        baseline?.let { lo = minOf(lo, it); hi = maxOf(hi, it) }
        val pad = (hi - lo).let { if (it <= 0) hi * 0.01 else it } * 0.08
        lo -= pad; hi += pad
        fun y(v: Double) = (priceH * (1 - (v - lo) / (hi - lo))).toFloat()
        fun x(i: Int) = step * i + step / 2

        // grid + price labels
        val gridLines = 4
        for (g in 0..gridLines) {
            val v = lo + (hi - lo) * g / gridLines
            val yy = y(v)
            drawLine(colors.chartGrid, Offset(0f, yy), Offset(chartW, yy), strokeWidth = 1f)
            label(tm, Fmt.price(v), size.width - 2.dp.toPx(), yy, axisColor, alignRight = true)
        }

        // time labels
        val labelCount = 4
        for (k in 0 until labelCount) {
            val i = ((n - 1) * (k + 0.5) / labelCount).roundToInt()
            val t = candles[i].time
            val text = when {
                intraday && n > 0 && (candles.last().time - candles.first().time) < 36 * 3600_000L -> Fmt.time(t)
                intraday -> Fmt.shortDate(t)
                (candles.last().time - candles.first().time) > 400L * 86_400_000 -> Fmt.monthYear(t)
                else -> Fmt.shortDate(t)
            }
            val layout = tm.measure(text, TextStyle(color = axisColor, fontSize = 10.sp))
            drawText(layout, topLeft = Offset((x(i) - layout.size.width / 2f).coerceIn(0f, chartW - layout.size.width), size.height - timeH + 3.dp.toPx()))
        }

        // bollinger bands
        bands?.let { b ->
            val fill = Path()
            var started = false
            for (i in 0 until n) {
                val u = b.upper[i] ?: continue
                if (!started) { fill.moveTo(x(i), y(u)); started = true } else fill.lineTo(x(i), y(u))
            }
            for (i in n - 1 downTo 0) {
                val l = b.lower[i] ?: continue
                fill.lineTo(x(i), y(l))
            }
            if (started) {
                fill.close()
                drawPath(fill, colors.bands.copy(alpha = 0.08f))
            }
            drawSeries(b.upper, ::x, ::y, colors.bands.copy(alpha = 0.6f), 1.dp.toPx())
            drawSeries(b.lower, ::x, ::y, colors.bands.copy(alpha = 0.6f), 1.dp.toPx())
            drawSeries(b.middle, ::x, ::y, colors.bands.copy(alpha = 0.35f), 1.dp.toPx(), dashed = true)
        }

        baseline?.let {
            drawLine(
                axisColor.copy(alpha = 0.5f), Offset(0f, y(it)), Offset(chartW, y(it)),
                strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)),
            )
        }

        when (type) {
            ChartType.LINE -> {
                val path = Path()
                closes.forEachIndexed { i, c -> if (i == 0) path.moveTo(x(i), y(c)) else path.lineTo(x(i), y(c)) }
                val area = Path().apply {
                    addPath(path)
                    lineTo(x(n - 1), priceH)
                    lineTo(x(0), priceH)
                    close()
                }
                drawPath(area, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0f)), endY = priceH))
                drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }

            ChartType.CANDLES -> {
                val bodyW = max(step * 0.68f, 1.5f)
                candles.forEachIndexed { i, c ->
                    val col = if (c.close >= c.open) colors.gain else colors.loss
                    drawLine(col, Offset(x(i), y(c.high)), Offset(x(i), y(c.low)), strokeWidth = max(1f, step * 0.12f))
                    val top = y(maxOf(c.open, c.close))
                    val bottom = y(minOf(c.open, c.close))
                    drawRect(col, topLeft = Offset(x(i) - bodyW / 2, top), size = Size(bodyW, max(bottom - top, 1f)))
                }
            }
        }

        sma50?.let { drawSeries(it, ::x, ::y, colors.sma50, 1.5.dp.toPx()) }
        sma200?.let { drawSeries(it, ::x, ::y, colors.sma200, 1.5.dp.toPx()) }

        // volume
        if (overlays.volume) {
            val maxVol = candles.maxOf { it.volume }
            if (maxVol > 0) {
                val top = size.height - timeH - volH
                candles.forEachIndexed { i, c ->
                    val h = (c.volume / maxVol * volH).toFloat()
                    val col = (if (c.close >= c.open) colors.gain else colors.loss).copy(alpha = 0.35f)
                    drawRect(col, topLeft = Offset(x(i) - max(step * 0.34f, 0.75f), top + volH - h), size = Size(max(step * 0.68f, 1.5f), h))
                }
            }
        }

        // last price tag
        val last = closes.last()
        val ly = y(last)
        drawLine(lineColor.copy(alpha = 0.6f), Offset(0f, ly), Offset(chartW, ly), strokeWidth = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        val tag = tm.measure(Fmt.price(last), TextStyle(color = Color.White, fontSize = 10.sp))
        drawRoundRect(lineColor, topLeft = Offset(chartW + 2.dp.toPx(), ly - tag.size.height / 2f - 2.dp.toPx()), size = Size(axisW - 2.dp.toPx(), tag.size.height + 4.dp.toPx()), cornerRadius = CornerRadius(4.dp.toPx()))
        drawText(tag, topLeft = Offset(chartW + 5.dp.toPx(), ly - tag.size.height / 2f))

        // crosshair
        hover?.let { i ->
            val c = candles[i]
            val cx = x(i)
            val cy = y(c.close)
            drawLine(onSurface.copy(alpha = 0.5f), Offset(cx, 0f), Offset(cx, size.height - timeH), strokeWidth = 1.dp.toPx())
            drawLine(onSurface.copy(alpha = 0.3f), Offset(0f, cy), Offset(chartW, cy), strokeWidth = 1.dp.toPx())
            drawCircle(surface, radius = 6.dp.toPx(), center = Offset(cx, cy))
            drawCircle(lineColor, radius = 4.dp.toPx(), center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawSeries(
    series: List<Double?>,
    x: (Int) -> Float,
    y: (Double) -> Float,
    color: Color,
    width: Float,
    dashed: Boolean = false,
) {
    val path = Path()
    var started = false
    series.forEachIndexed { i, v ->
        if (v == null) return@forEachIndexed
        if (!started) { path.moveTo(x(i), y(v)); started = true } else path.lineTo(x(i), y(v))
    }
    if (started) drawPath(
        path, color,
        style = Stroke(width = width, pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null),
    )
}
