package to.volpa.stockstv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import to.volpa.stockstv.data.model.PricePoint
import to.volpa.stockstv.data.model.TimeRange
import to.volpa.stockstv.ui.theme.StocksColors

@Composable
fun PriceHistoryChart(
    points: List<PricePoint>,
    timeRange: TimeRange,
    lineColor: Color,
    baselinePrice: Double?,
    timezoneId: String?,
    modifier: Modifier = Modifier,
) {
    if (points.size < 2) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Not enough price history for ${timeRange.label}",
                style = MaterialTheme.typography.bodyLarge,
                color = StocksColors.TextSecondary,
            )
        }
        return
    }

    val rawMin = points.minOf { it.price }
    val rawMax = points.maxOf { it.price }
    val validBaseline = baselinePrice?.takeIf { timeRange == TimeRange.ONE_DAY && it.isFinite() }
    val dataMin = if (validBaseline != null) minOf(rawMin, validBaseline) else rawMin
    val dataMax = if (validBaseline != null) maxOf(rawMax, validBaseline) else rawMax

    val span = (dataMax - dataMin).takeIf { it > 0.0 } ?: (dataMax * 0.02).coerceAtLeast(1.0)
    val chartMin = dataMin - span * 0.06
    val chartMax = dataMax + span * 0.06
    val chartSpan = (chartMax - chartMin).coerceAtLeast(0.0001)

    val yLevels = List(5) { index ->
        chartMax - (chartSpan * index / 4.0)
    }

    val xLabelIndices = computeAxisSampleIndices(points.size, count = 5)
    val xLabels = xLabelIndices.map { idx ->
        Formatters.formatAxisTimestamp(
            epochSeconds = points[idx].timestampSeconds,
            timeRange = timeRange,
            timezoneId = timezoneId,
        )
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas

                val gridCount = yLevels.size
                for (i in 0 until gridCount) {
                    val y = size.height * (i.toFloat() / (gridCount - 1).toFloat())
                    drawLine(
                        color = StocksColors.GridLine,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                if (validBaseline != null) {
                    val normalizedBaseline = ((validBaseline - chartMin) / chartSpan).toFloat()
                    val baselineY = size.height * (1f - normalizedBaseline)
                    drawLine(
                        color = StocksColors.TextTertiary.copy(alpha = 0.7f),
                        start = Offset(0f, baselineY),
                        end = Offset(size.width, baselineY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f),
                    )
                }

                val stepX = size.width / (points.size - 1).toFloat()
                val offsets = points.mapIndexed { index, point ->
                    val x = index * stepX
                    val normalizedY = ((point.price - chartMin) / chartSpan).toFloat()
                    val y = size.height * (1f - normalizedY)
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(offsets.first().x, offsets.first().y)
                    for (i in 1 until offsets.size) {
                        val prev = offsets[i - 1]
                        val curr = offsets[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(offsets.last().x, size.height)
                    lineTo(offsets.first().x, size.height)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.20f),
                            lineColor.copy(alpha = 0.0f),
                        ),
                        startY = 0f,
                        endY = size.height,
                    ),
                )

                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                val endPoint = offsets.last()
                drawCircle(
                    color = lineColor.copy(alpha = 0.30f),
                    radius = 7.dp.toPx(),
                    center = endPoint,
                )
                drawCircle(
                    color = lineColor,
                    radius = 3.5.dp.toPx(),
                    center = endPoint,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .width(68.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                yLevels.forEach { level ->
                    Text(
                        text = Formatters.formatAxisPrice(level),
                        style = MaterialTheme.typography.labelMedium,
                        color = StocksColors.TextSecondary,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 80.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            xLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = StocksColors.TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

internal fun computeAxisSampleIndices(size: Int, count: Int): List<Int> {
    if (size <= 0 || count <= 0) return emptyList()
    if (size == 1 || count == 1) return listOf(0)
    val effectiveCount = minOf(size, count)
    return List(effectiveCount) { slot ->
        ((slot.toDouble() / (effectiveCount - 1).toDouble()) * (size - 1)).toInt()
    }.distinct()
}
