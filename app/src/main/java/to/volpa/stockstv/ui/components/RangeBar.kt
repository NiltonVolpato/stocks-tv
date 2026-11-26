package to.volpa.stockstv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import to.volpa.stockstv.ui.theme.StocksColors

@Composable
fun RangeBar(
    label: String,
    low: Double?,
    high: Double?,
    current: Double,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StocksColors.TextTertiary,
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (low != null && high != null) {
            val fraction = Formatters.computeRangeFraction(current = current, low = low, high = high)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
            ) {
                val trackHeight = 4.dp.toPx()
                val centerY = size.height / 2f
                val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

                drawRoundRect(
                    color = StocksColors.TrackBackground,
                    topLeft = Offset(0f, centerY - trackHeight / 2f),
                    size = Size(size.width, trackHeight),
                    cornerRadius = corner,
                )

                val thumbRadius = 5.dp.toPx()
                val usableWidth = (size.width - thumbRadius * 2f).coerceAtLeast(0f)
                val thumbX = thumbRadius + usableWidth * fraction

                drawRoundRect(
                    color = StocksColors.TextSecondary.copy(alpha = 0.55f),
                    topLeft = Offset(0f, centerY - trackHeight / 2f),
                    size = Size(thumbX, trackHeight),
                    cornerRadius = corner,
                )

                drawCircle(
                    color = StocksColors.TextPrimary,
                    radius = thumbRadius,
                    center = Offset(thumbX, centerY),
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = Formatters.formatPrice(low, includeCurrencySymbol = false),
                    style = MaterialTheme.typography.labelMedium,
                    color = StocksColors.TextSecondary,
                )
                Text(
                    text = Formatters.formatPrice(high, includeCurrencySymbol = false),
                    style = MaterialTheme.typography.labelMedium,
                    color = StocksColors.TextSecondary,
                )
            }
        } else {
            Text(
                text = "—",
                style = MaterialTheme.typography.bodyMedium,
                color = StocksColors.TextSecondary,
            )
        }
    }
}
