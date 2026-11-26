package to.volpa.stockstv.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import to.volpa.stockstv.data.StockRepository
import to.volpa.stockstv.data.model.StockChartData
import to.volpa.stockstv.data.model.StockQuote
import to.volpa.stockstv.data.model.TimeRange
import java.util.Locale

data class DayStatsSnapshot(
    val openPrice: Double?,
    val previousClose: Double,
    val dayHigh: Double?,
    val dayLow: Double?,
    val fiftyTwoWeekHigh: Double?,
    val fiftyTwoWeekLow: Double?,
    val volume: Long?,
)

data class DetailUiState(
    val symbol: String,
    val selectedRange: TimeRange = TimeRange.ONE_DAY,
    val chartData: StockChartData? = null,
    val dayStats: DayStatsSnapshot? = null,
    val isInWatchlist: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class DetailViewModel(
    private val symbol: String,
    private val repository: StockRepository,
) : ViewModel() {

    private val normalizedSymbol = symbol.trim().uppercase(Locale.US)

    private val _uiState = MutableStateFlow(DetailUiState(symbol = normalizedSymbol))
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null

    init {
        observeWatchlistMembership()
        loadRange(TimeRange.ONE_DAY)
    }

    private fun observeWatchlistMembership() {
        viewModelScope.launch {
            repository.watchlistSymbols.collect { symbols ->
                val contains = symbols.any { it.equals(normalizedSymbol, ignoreCase = true) }
                _uiState.update { it.copy(isInWatchlist = contains) }
            }
        }
    }

    fun selectRange(timeRange: TimeRange) {
        if (_uiState.value.selectedRange == timeRange && _uiState.value.chartData != null && _uiState.value.errorMessage == null) {
            return
        }
        loadRange(timeRange)
    }

    fun toggleWatchlist() {
        viewModelScope.launch {
            repository.toggleWatchlist(normalizedSymbol)
        }
    }

    private fun loadRange(timeRange: TimeRange) {
        fetchJob?.cancel()
        _uiState.update {
            it.copy(
                selectedRange = timeRange,
                isLoading = true,
                errorMessage = null,
            )
        }

        fetchJob = viewModelScope.launch {
            val result = repository.fetchChart(symbol = normalizedSymbol, timeRange = timeRange)
            result.fold(
                onSuccess = { data ->
                    _uiState.update { state ->
                        val updatedStats = mergeDayStats(
                            existing = state.dayStats,
                            quote = data.quote,
                            isOneDay = timeRange == TimeRange.ONE_DAY,
                        )
                        state.copy(
                            chartData = data,
                            dayStats = updatedStats,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to load chart data",
                        )
                    }
                },
            )
        }
    }

    private fun mergeDayStats(
        existing: DayStatsSnapshot?,
        quote: StockQuote,
        isOneDay: Boolean,
    ): DayStatsSnapshot {
        return DayStatsSnapshot(
            openPrice = if (isOneDay) quote.openPrice ?: existing?.openPrice else existing?.openPrice,
            previousClose = if (isOneDay) quote.previousClose else existing?.previousClose ?: quote.previousClose,
            dayHigh = quote.dayHigh ?: existing?.dayHigh,
            dayLow = quote.dayLow ?: existing?.dayLow,
            fiftyTwoWeekHigh = quote.fiftyTwoWeekHigh ?: existing?.fiftyTwoWeekHigh,
            fiftyTwoWeekLow = quote.fiftyTwoWeekLow ?: existing?.fiftyTwoWeekLow,
            volume = quote.volume ?: existing?.volume,
        )
    }

    class Factory(
        private val symbol: String,
        private val repository: StockRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DetailViewModel(symbol = symbol, repository = repository) as T
        }
    }
}
