package to.volpa.stockstv.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import to.volpa.stockstv.data.StockRepository
import to.volpa.stockstv.data.local.WatchlistStore
import to.volpa.stockstv.data.model.MarketIndexDescriptor
import to.volpa.stockstv.data.model.StockChartData

data class IndexItemUiState(
    val descriptor: MarketIndexDescriptor,
    val chartData: StockChartData? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

data class WatchlistCardUiState(
    val symbol: String,
    val chartData: StockChartData? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

data class DashboardUiState(
    val indices: List<IndexItemUiState> = WatchlistStore.DEFAULT_MARKET_INDICES.map {
        IndexItemUiState(descriptor = it)
    },
    val watchlistItems: List<WatchlistCardUiState> = emptyList(),
    val lastUpdatedEpochMillis: Long? = null,
    val isRefreshing: Boolean = false,
)

class DashboardViewModel(
    private val repository: StockRepository,
    private val marketIndices: List<MarketIndexDescriptor> = WatchlistStore.DEFAULT_MARKET_INDICES,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DashboardUiState(
            indices = marketIndices.map { IndexItemUiState(descriptor = it) },
        ),
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var currentWatchlistSymbols: List<String> = emptyList()

    init {
        observeWatchlist()
    }

    private fun observeWatchlist() {
        viewModelScope.launch {
            repository.watchlistSymbols.collect { symbols ->
                val previousBySymbol = _uiState.value.watchlistItems.associateBy { it.symbol }
                currentWatchlistSymbols = symbols

                val updatedItems = symbols.map { symbol ->
                    previousBySymbol[symbol] ?: WatchlistCardUiState(symbol = symbol, isLoading = true)
                }
                _uiState.update { it.copy(watchlistItems = updatedItems) }

                val missingSymbols = updatedItems
                    .filter { it.chartData == null }
                    .map { it.symbol }

                if (missingSymbols.isNotEmpty() || _uiState.value.lastUpdatedEpochMillis == null) {
                    val toFetch = if (_uiState.value.lastUpdatedEpochMillis == null) {
                        marketIndices.map { it.symbol } + symbols
                    } else {
                        missingSymbols
                    }
                    fetchAndApply(toFetch)
                }
            }
        }
    }

    suspend fun refreshAll() {
        val allSymbols = marketIndices.map { it.symbol } + currentWatchlistSymbols
        fetchAndApply(allSymbols)
    }

    private suspend fun fetchAndApply(symbols: List<String>) {
        if (symbols.isEmpty()) return
        _uiState.update { it.copy(isRefreshing = true) }

        val results = repository.fetchQuotes(symbols)
        val nowMillis = clockMillis()

        _uiState.update { state ->
            val updatedIndices = state.indices.map { item ->
                val result = results[item.descriptor.symbol] ?: return@map item
                result.fold(
                    onSuccess = { data ->
                        item.copy(chartData = data, isLoading = false, errorMessage = null)
                    },
                    onFailure = { error ->
                        item.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Failed to load",
                        )
                    },
                )
            }

            val updatedWatchlist = state.watchlistItems.map { item ->
                val result = results[item.symbol] ?: return@map item
                result.fold(
                    onSuccess = { data ->
                        item.copy(chartData = data, isLoading = false, errorMessage = null)
                    },
                    onFailure = { error ->
                        item.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unavailable",
                        )
                    },
                )
            }

            val anySuccess = results.values.any { it.isSuccess }
            state.copy(
                indices = updatedIndices,
                watchlistItems = updatedWatchlist,
                lastUpdatedEpochMillis = if (anySuccess) nowMillis else state.lastUpdatedEpochMillis,
                isRefreshing = false,
            )
        }
    }

    class Factory(
        private val repository: StockRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository = repository) as T
        }
    }

    companion object {
        const val AUTO_REFRESH_INTERVAL_MS = 60_000L
    }
}
