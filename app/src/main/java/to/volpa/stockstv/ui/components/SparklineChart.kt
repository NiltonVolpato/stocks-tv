package to.volpa.stockstv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import to.volpa.stockstv.data.model.PricePoint

@Composable
fun SparklineChart(
    points: List<PricePoint>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (points.size < 2 || size.width <= 0f || size.height <= 0f) return@Canvas

        val prices = points.map { it.price }
        val minPrice = prices.min()
        val maxPrice = prices.max()
        val priceSpan = (maxPrice - minPrice).takeIf { it > 0.0 } ?: 1.0

        val verticalPadding = size.height * 0.12f
        val usableHeight = (size.height - verticalPadding * 2f).coerceAtLeast(1f)
        val stepX = size.width / (points.size - 1).toFloat()

        val linePath = Path()
        val fillPath = Path()
        var lastOffset = Offset.Zero

        points.forEachIndexed { index, point ->
            val x = index * stepX
            val normalizedY = ((point.price - minPrice) / priceSpan).toFloat()
            val y = size.height - verticalPadding - (normalizedY * usableHeight)
            val offset = Offset(x, y)

            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            lastOffset = offset
        }

        fillPath.lineTo(lastOffset.x, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = 0.22f),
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
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        drawCircle(
            color = lineColor,
            radius = 2.5.dp.toPx(),
            center = lastOffset,
        )
    }
}
