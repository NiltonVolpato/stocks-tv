package to.volpa.stockstv.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import to.volpa.stockstv.ui.components.Formatters
import to.volpa.stockstv.ui.components.SparklineChart
import to.volpa.stockstv.ui.theme.StocksColors

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenSearch: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val initialFocusRequester = remember { FocusRequester() }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(DashboardViewModel.AUTO_REFRESH_INTERVAL_MS)
                viewModel.refreshAll()
            }
        }
    }

    LaunchedEffect(uiState.watchlistItems.isEmpty()) {
        runCatching { initialFocusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StocksColors.Background)
            .padding(horizontal = 40.dp, vertical = 26.dp),
    ) {
        DashboardHeader(
            lastUpdatedEpochMillis = uiState.lastUpdatedEpochMillis,
            onOpenSearch = onOpenSearch,
            searchFocusRequester = if (uiState.watchlistItems.isEmpty()) initialFocusRequester else null,
        )

        Spacer(modifier = Modifier.height(16.dp))

        MarketIndicesStrip(
            indices = uiState.indices,
            onOpenDetail = onOpenDetail,
        )

        Spacer(modifier = Modifier.height(18.dp))

        if (uiState.watchlistItems.isEmpty()) {
            EmptyWatchlistState(
                onOpenSearch = onOpenSearch,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                itemsIndexed(
                    items = uiState.watchlistItems,
                    key = { _, item -> item.symbol },
                ) { index, item ->
                    WatchlistStockCard(
                        item = item,
                        onClick = { onOpenDetail(item.symbol) },
                        modifier = if (index == 0) {
                            Modifier.focusRequester(initialFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    lastUpdatedEpochMillis: Long?,
    onOpenSearch: () -> Unit,
    searchFocusRequester: FocusRequester?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Stocks TV",
                style = MaterialTheme.typography.headlineMedium,
                color = StocksColors.TextPrimary,
            )
            if (lastUpdatedEpochMillis != null) {
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Updated ${Formatters.formatUpdatedTime(lastUpdatedEpochMillis)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StocksColors.TextTertiary,
                )
            }
        }

        val searchModifier = if (searchFocusRequester != null) {
            Modifier.focusRequester(searchFocusRequester)
        } else {
            Modifier
        }

        Surface(
            onClick = onOpenSearch,
            modifier = searchModifier,
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(24.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = StocksColors.SurfacePill,
                focusedContainerColor = StocksColors.SurfaceFocused,
                contentColor = StocksColors.TextPrimary,
                focusedContentColor = StocksColors.TextPrimary,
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
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search stocks",
                    modifier = Modifier.size(18.dp),
                    tint = StocksColors.TextPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.labelLarge,
                    color = StocksColors.TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun MarketIndicesStrip(
    indices: List<IndexItemUiState>,
    onOpenDetail: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        indices.forEach { item ->
            val quote = item.chartData?.quote
            val accentColor = when {
                quote == null -> StocksColors.TextSecondary
                quote.isPositive -> StocksColors.Gain
                else -> StocksColors.Loss
            }

            Surface(
                onClick = { onOpenDetail(item.descriptor.symbol) },
                modifier = Modifier.weight(1f),
                shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = StocksColors.Surface,
                    focusedContainerColor = StocksColors.SurfaceFocused,
                    contentColor = StocksColors.TextPrimary,
                    focusedContentColor = StocksColors.TextPrimary,
                ),
                border = ClickableSurfaceDefaults.border(
                    border = Border(
                        border = BorderStroke(1.dp, StocksColors.BorderSubtle),
                        shape = RoundedCornerShape(10.dp),
                    ),
                    focusedBorder = Border(
                        border = BorderStroke(2.dp, StocksColors.FocusRing),
                        shape = RoundedCornerShape(10.dp),
                    ),
                ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = item.descriptor.shortLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = StocksColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (quote != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = Formatters.formatPrice(quote.currentPrice, includeCurrencySymbol = false),
                                style = MaterialTheme.typography.labelLarge,
                                color = StocksColors.TextPrimary,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = Formatters.formatSignedPercent(quote.changePercent),
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                maxLines = 1,
                            )
                        }
                    } else {
                        Text(
                            text = if (item.isLoading) "…" else "—",
                            style = MaterialTheme.typography.labelMedium,
                            color = StocksColors.TextTertiary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchlistStockCard(
    item: WatchlistCardUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chartData = item.chartData
    val quote = chartData?.quote
    val accentColor = when {
        quote == null -> StocksColors.TextTertiary
        quote.isPositive -> StocksColors.Gain
        else -> StocksColors.Loss
    }

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp),
        shape = CardDefaults.shape(shape = RoundedCornerShape(14.dp)),
        colors = CardDefaults.colors(
            containerColor = StocksColors.Surface,
            focusedContainerColor = StocksColors.SurfaceFocused,
            contentColor = StocksColors.TextPrimary,
            focusedContentColor = StocksColors.TextPrimary,
        ),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, StocksColors.BorderSubtle),
                shape = RoundedCornerShape(14.dp),
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, StocksColors.FocusRing),
                shape = RoundedCornerShape(14.dp),
            ),
        ),
        scale = CardDefaults.scale(focusedScale = 1.03f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = item.symbol,
                        style = MaterialTheme.typography.titleLarge,
                        color = StocksColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = quote?.displayName ?: if (item.isLoading) "Loading…" else "Unavailable",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StocksColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (chartData != null && chartData.points.size >= 2) {
                SparklineChart(
                    points = chartData.points,
                    lineColor = accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                )
            } else {
                Spacer(modifier = Modifier.height(48.dp))
            }

            Column {
                if (quote != null) {
                    Text(
                        text = Formatters.formatPrice(quote.currentPrice),
                        style = MaterialTheme.typography.headlineSmall,
                        color = StocksColors.TextPrimary,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = Formatters.formatChangeWithPercent(
                            change = quote.change,
                            percent = quote.changePercent,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        text = if (item.isLoading) "—" else "Retry soon",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StocksColors.TextTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyWatchlistState(
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Your watchlist is empty",
                style = MaterialTheme.typography.titleLarge,
                color = StocksColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Search by company name or ticker symbol to track stocks here.",
                style = MaterialTheme.typography.bodyLarge,
                color = StocksColors.TextSecondary,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
                onClick = onOpenSearch,
                shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(24.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = StocksColors.SurfacePillSelected,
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
            ) {
                Text(
                    text = "Search Stocks",
                    style = MaterialTheme.typography.labelLarge,
                    color = StocksColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
        }
    }
}
