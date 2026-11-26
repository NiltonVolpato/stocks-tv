package to.volpa.stockstv.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import to.volpa.stockstv.data.model.SearchResult
import to.volpa.stockstv.ui.theme.StocksColors
import java.util.Locale

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val inputFocusRequester = remember { FocusRequester() }
    var isInputFocused by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { inputFocusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StocksColors.Background)
            .padding(horizontal = 40.dp, vertical = 26.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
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
                    modifier = Modifier.padding(12.dp),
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

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .background(
                        color = if (isInputFocused) StocksColors.SurfaceFocused else StocksColors.Surface,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .border(
                        width = if (isInputFocused) 2.dp else 1.dp,
                        color = if (isInputFocused) StocksColors.FocusRing else StocksColors.BorderSubtle,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = StocksColors.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (uiState.query.isEmpty()) {
                        Text(
                            text = "Search by ticker or company name (e.g. AAPL, Tesla, ^GSPC)",
                            style = MaterialTheme.typography.bodyLarge,
                            color = StocksColors.TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = uiState.query,
                        onValueChange = viewModel::onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = StocksColors.TextPrimary,
                        ),
                        cursorBrush = SolidColor(StocksColors.FocusRing),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { viewModel.submitSearch() },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(inputFocusRequester)
                            .onFocusChanged { isInputFocused = it.isFocused },
                    )
                }
            }

            if (uiState.query.isNotEmpty()) {
                Surface(
                    onClick = {
                        viewModel.onQueryChange("")
                        runCatching { inputFocusRequester.requestFocus() }
                    },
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
                ) {
                    Box(
                        modifier = Modifier.padding(12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = StocksColors.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        when {
            uiState.isLoading -> {
                SearchStatusMessage("Searching Yahoo Finance…")
            }

            uiState.errorMessage != null -> {
                SearchStatusMessage(uiState.errorMessage ?: "Search failed")
            }

            uiState.results.isNotEmpty() -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = uiState.results,
                        key = { it.symbol },
                    ) { result ->
                        val isInWatchlist = uiState.watchlistSymbols.contains(
                            result.symbol.uppercase(Locale.US),
                        )
                        SearchResultRow(
                            result = result,
                            isInWatchlist = isInWatchlist,
                            onOpenDetail = { onOpenDetail(result.symbol) },
                            onToggleWatchlist = { viewModel.onToggleWatchlist(result.symbol) },
                        )
                    }
                }
            }

            uiState.hasSearched -> {
                SearchStatusMessage("No stocks matched \"${uiState.query.trim()}\".")
            }

            else -> {
                SearchStatusMessage("Type a company name or ticker symbol to view quotes or add to your watchlist.")
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    result: SearchResult,
    isInWatchlist: Boolean,
    onOpenDetail: () -> Unit,
    onToggleWatchlist: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            onClick = onOpenDetail,
            modifier = Modifier.weight(1f),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = StocksColors.Surface,
                focusedContainerColor = StocksColors.SurfaceFocused,
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    border = BorderStroke(1.dp, StocksColors.BorderSubtle),
                    shape = RoundedCornerShape(12.dp),
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.dp, StocksColors.FocusRing),
                    shape = RoundedCornerShape(12.dp),
                ),
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.015f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = result.symbol,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = StocksColors.TextPrimary,
                        modifier = Modifier.width(108.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = result.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = StocksColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                val metaText = listOfNotNull(result.exchange, result.quoteType)
                    .joinToString(" · ")
                if (metaText.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelMedium,
                        color = StocksColors.TextTertiary,
                        maxLines = 1,
                    )
                }
            }
        }

        Surface(
            onClick = onToggleWatchlist,
            modifier = Modifier.width(142.dp),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = if (isInWatchlist) StocksColors.GainBadgeBackground else StocksColors.SurfacePill,
                focusedContainerColor = if (isInWatchlist) StocksColors.GainBadgeBackground else StocksColors.SurfaceFocused,
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    border = BorderStroke(
                        1.dp,
                        if (isInWatchlist) StocksColors.Gain.copy(alpha = 0.5f) else StocksColors.BorderSubtle,
                    ),
                    shape = RoundedCornerShape(12.dp),
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.dp, StocksColors.FocusRing),
                    shape = RoundedCornerShape(12.dp),
                ),
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (isInWatchlist) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = null,
                    tint = if (isInWatchlist) StocksColors.Gain else StocksColors.TextPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isInWatchlist) "Watching" else "Watch",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isInWatchlist) StocksColors.Gain else StocksColors.TextPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SearchStatusMessage(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = StocksColors.TextSecondary,
        )
    }
}
