package to.volpa.stockstv.ui.theme

import androidx.compose.runtime.Composable
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

private val OledColorScheme = darkColorScheme(
    primary = StocksColors.FocusRing,
    onPrimary = StocksColors.Background,
    secondary = StocksColors.Gain,
    onSecondary = StocksColors.Background,
    error = StocksColors.Loss,
    onError = StocksColors.Background,
    background = StocksColors.Background,
    onBackground = StocksColors.TextPrimary,
    surface = StocksColors.Surface,
    onSurface = StocksColors.TextPrimary,
    surfaceVariant = StocksColors.SurfaceElevated,
    onSurfaceVariant = StocksColors.TextSecondary,
    border = StocksColors.BorderSubtle,
)

@Composable
fun StocksTvTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = OledColorScheme,
        typography = StocksTypography,
        content = content,
    )
}
