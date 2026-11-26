package to.volpa.stockstv.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import to.volpa.stockstv.data.model.StockChartData
import to.volpa.stockstv.data.model.TimeRange
import to.volpa.stockstv.ui.components.Formatters
import to.volpa.stockstv.ui.components.PriceHistoryChart
import to.volpa.stockstv.ui.components.RangeBar
import to.volpa.stockstv.ui.theme.StocksColors

@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultRangeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { defaultRangeFocusRequester.requestFocus() }
    }

    val chartData = uiState.chartData
    val accentColor = when {
        chartData == null -> StocksColors.TextSecondary
        chartData.isRangePositive -> StocksColors.Gain
        else -> StocksColors.Loss
    }
    val badgeBackground = when {
        chartData == null -> StocksColors.SurfacePill
        chartData.isRangePositive -> StocksColors.GainBadgeBackground
        else -> StocksColors.LossBadgeBackground
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StocksColors.Background)
            .padding(horizontal = 40.dp, vertical = 26.dp),
    ) {
        DetailHeader(
            symbol = uiState.symbol,
            chartData = chartData,
            accentColor = accentColor,
            badgeBackground = badgeBackground,
            onBack = onBack,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            MarketStatsSidebar(
                stats = uiState.dayStats,
                currentPrice = chartData?.quote?.currentPrice,
                modifier = Modifier
                    .weight(0.27f)
                    .fillMaxHeight(),
            )

            Column(
                modifier = Modifier
                    .weight(0.73f)
                    .fillMaxHeight(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(StocksColors.Surface, RoundedCornerShape(14.dp))
                        .border(1.dp, StocksColors.BorderSubtle, RoundedCornerShape(14.dp))
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    when {
                        chartData != null -> {
                            PriceHistoryChart(
                                points = chartData.points,
                                timeRange = chartData.timeRange,
                                lineColor = accentColor,
                                baselinePrice = chartData.baselinePrice,
                                timezoneId = chartData.quote.timezoneId,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (uiState.isLoading) {
                                Text(
                                    text = "Loading ${uiState.selectedRange.label}…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StocksColors.TextSecondary,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .background(
                                            StocksColors.Background.copy(alpha = 0.78f),
                                            RoundedCornerShape(8.dp),
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }

                        uiState.isLoading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Loading ${uiState.symbol} chart…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = StocksColors.TextSecondary,
                                )
                            }
                        }

                        else -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = uiState.errorMessage ?: "Unable to load chart data",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = StocksColors.Loss,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                DetailControlsRow(
                    selectedRange = uiState.selectedRange,
                    isInWatchlist = uiState.isInWatchlist,
                    defaultRangeFocusRequester = defaultRangeFocusRequester,
                    onSelectRange = viewModel::selectRange,
                    onToggleWatchlist = viewModel::toggleWatchlist,
                )
            }
        }
    }
}

@Composable
private fun DetailHeader(
    symbol: String,
    chartData: StockChartData?,
    accentColor: androidx.compose.ui.graphics.Color,
    badgeBackground: androidx.compose.ui.graphics.Color,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Surface(
                onClick = onBack,
                shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(24.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = StocksColors.SurfacePill,
                    focusedContainerColor = StocksColors.SurfaceFocused,
                ),
                border = ClickableSurfaceDefaults.border(
                    border = Border(
                        border = BorderStroke(1.dp, StocksColors.BorderSubtle),
                        shape = RoundedCornerShape(24.dp),
                    ),
                    focusedBorder = Border(
                        border = BorderStroke(2.dp, StocksColors.FocusRing),
                        shape = RoundedCornerShape(24.dp),
                    ),
                ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
            ) {
                Box(
                    modifier = Modifier.padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = StocksColors.TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = symbol,
                        style = MaterialTheme.typography.headlineMedium,
                        color = StocksColors.TextPrimary,
                    )
                    val exchange = chartData?.quote?.exchange
                    if (!exchange.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = exchange,
                            style = MaterialTheme.typography.labelSmall,
                            color = StocksColors.TextSecondary,
                            modifier = Modifier
                                .background(StocksColors.SurfaceElevated, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = chartData?.quote?.displayName ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                    color = StocksColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (chartData != null) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatPrice(chartData.quote.currentPrice),
                    style = MaterialTheme.typography.displaySmall,
                    color = StocksColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(badgeBackground, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = Formatters.formatChangeWithPercent(
                            change = chartData.rangeChange,
                            percent = chartData.rangeChangePercent,
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = accentColor,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = chartData.timeRange.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MarketStatsSidebar(
    stats: DayStatsSnapshot?,
    currentPrice: Double?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(StocksColors.Surface, RoundedCornerShape(14.dp))
            .border(1.dp, StocksColors.BorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "MARKET DATA",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = StocksColors.TextSecondary,
        )

        if (stats != null && currentPrice != null) {
            RangeBar(
                label = "DAY RANGE",
                low = stats.dayLow,
                high = stats.dayHigh,
                current = currentPrice,
            )

            RangeBar(
                label = "52 WEEK RANGE",
                low = stats.fiftyTwoWeekLow,
                high = stats.fiftyTwoWeekHigh,
                current = currentPrice,
            )

            Spacer(modifier = Modifier.height(4.dp))

            StatRow(
                label = "Open",
                value = stats.openPrice?.let { Formatters.formatPrice(it, includeCurrencySymbol = false) } ?: "—",
            )
            StatRow(
                label = "Prev Close",
                value = Formatters.formatPrice(stats.previousClose, includeCurrencySymbol = false),
            )
            StatRow(
                label = "Volume",
                value = Formatters.formatCompactVolume(stats.volume),
            )
        } else {
            Text(
                text = "Loading market stats…",
                style = MaterialTheme.typography.bodyMedium,
                color = StocksColors.TextTertiary,
            )
        }
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = StocksColors.TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = StocksColors.TextPrimary,
        )
    }
}

@Composable
private fun DetailControlsRow(
    selectedRange: TimeRange,
    isInWatchlist: Boolean,
    defaultRangeFocusRequester: FocusRequester,
    onSelectRange: (TimeRange) -> Unit,
    onToggleWatchlist: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TimeRange.entries.forEach { range ->
                val isSelected = range == selectedRange
                val pillModifier = if (range == TimeRange.ONE_DAY) {
                    Modifier.focusRequester(defaultRangeFocusRequester)
                } else {
                    Modifier
                }

                Surface(
                    onClick = { onSelectRange(range) },
                    modifier = pillModifier,
                    shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isSelected) StocksColors.SurfacePillSelected else StocksColors.SurfacePill,
                        focusedContainerColor = StocksColors.SurfaceFocused,
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) StocksColors.TextSecondary.copy(alpha = 0.6f) else StocksColors.BorderSubtle,
                            ),
                            shape = RoundedCornerShape(10.dp),
                        ),
                        focusedBorder = Border(
                            border = BorderStroke(2.dp, StocksColors.FocusRing),
                            shape = RoundedCornerShape(10.dp),
                        ),
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
                ) {
                    Text(
                        text = range.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) StocksColors.TextPrimary else StocksColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }

        Surface(
            onClick = onToggleWatchlist,
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = if (isInWatchlist) StocksColors.LossBadgeBackground else StocksColors.GainBadgeBackground,
                focusedContainerColor = if (isInWatchlist) StocksColors.LossBadgeBackground else StocksColors.GainBadgeBackground,
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    border = BorderStroke(
                        1.dp,
                        if (isInWatchlist) StocksColors.Loss.copy(alpha = 0.5f) else StocksColors.Gain.copy(alpha = 0.5f),
                    ),
                    shape = RoundedCornerShape(10.dp),
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.dp, StocksColors.FocusRing),
                    shape = RoundedCornerShape(10.dp),
                ),
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isInWatchlist) Icons.Rounded.Remove else Icons.Rounded.Add,
                    contentDescription = null,
                    tint = if (isInWatchlist) StocksColors.Loss else StocksColors.Gain,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isInWatchlist) "Remove" else "Watchlist",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isInWatchlist) StocksColors.Loss else StocksColors.Gain,
                )
            }
        }
    }
}
