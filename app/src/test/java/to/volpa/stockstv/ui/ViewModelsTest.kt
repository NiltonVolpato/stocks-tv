package to.volpa.stockstv.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import to.volpa.stockstv.data.StockRepository
import to.volpa.stockstv.data.local.WatchlistStorage
import to.volpa.stockstv.data.model.MarketIndexDescriptor
import to.volpa.stockstv.data.model.PricePoint
import to.volpa.stockstv.data.model.SearchResult
import to.volpa.stockstv.data.model.StockChartData
import to.volpa.stockstv.data.model.StockQuote
import to.volpa.stockstv.data.model.TimeRange
import to.volpa.stockstv.data.remote.MarketDataClient
import to.volpa.stockstv.ui.dashboard.DashboardViewModel
import to.volpa.stockstv.ui.detail.DetailViewModel
import to.volpa.stockstv.ui.search.SearchViewModel
import java.io.IOException
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun dashboardViewModel_loadsIndicesAndWatchlistAndIsolatesSingleTickerError() = runTest {
        val fakeClient = FakeMarketDataClient(
            chartHandler = { symbol, range ->
                if (symbol == "BAD") throw IOException("Ticker unavailable")
                sampleChartData(symbol = symbol, timeRange = range, price = 150.0, openPrice = 148.0)
            },
        )
        val storage = InMemoryWatchlistStorage(listOf("AAPL", "BAD"))
        val repository = StockRepository(fakeClient, storage)

        val viewModel = DashboardViewModel(
            repository = repository,
            marketIndices = listOf(MarketIndexDescriptor("^GSPC", "S&P 500")),
            clockMillis = { 1_700_000_000_000L },
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.indices.size)
        assertNotNull(state.indices.first().chartData)
        assertEquals(2, state.watchlistItems.size)
        assertNotNull(state.watchlistItems[0].chartData)
        assertNull(state.watchlistItems[1].chartData)
        assertEquals("Ticker unavailable", state.watchlistItems[1].errorMessage)
        assertEquals(1_700_000_000_000L, state.lastUpdatedEpochMillis)

        // Adding a new symbol fetches only the new one and appends its card
        storage.add("NVDA")
        advanceUntilIdle()

        assertEquals(listOf("AAPL", "BAD", "NVDA"), viewModel.uiState.value.watchlistItems.map { it.symbol })
        assertNotNull(viewModel.uiState.value.watchlistItems[2].chartData)
    }

    @Test
    fun searchViewModel_debouncesQueriesHandlesErrorsAndTogglesWatchlist() = runTest {
        val searchedQueries = mutableListOf<String>()
        val fakeClient = FakeMarketDataClient(
            searchHandler = { query ->
                searchedQueries.add(query)
                if (query == "fail") throw IOException("Network offline")
                listOf(SearchResult(symbol = "NVDA", name = "NVIDIA Corporation", exchange = "NASDAQ", quoteType = "EQUITY"))
            },
        )
        val storage = InMemoryWatchlistStorage(listOf("AAPL"))
        val viewModel = SearchViewModel(
            repository = StockRepository(fakeClient, storage),
            debounceMillis = 300L,
        )

        viewModel.onQueryChange("n")
        advanceTimeBy(100L)
        viewModel.onQueryChange("nvda")
        advanceTimeBy(350L)
        advanceUntilIdle()

        assertEquals(listOf("nvda"), searchedQueries)
        assertEquals(1, viewModel.uiState.value.results.size)
        assertFalse(viewModel.uiState.value.watchlistSymbols.contains("NVDA"))

        viewModel.onToggleWatchlist("NVDA")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.watchlistSymbols.contains("NVDA"))

        viewModel.onQueryChange("fail")
        advanceTimeBy(350L)
        advanceUntilIdle()
        assertEquals("Network offline", viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.results.isEmpty())

        viewModel.onQueryChange("   ")
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.hasSearched)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun detailViewModel_preservesOneDayStatsAcrossRangesAndCancelsStaleRangeFetch() = runTest {
        val fakeClient = FakeMarketDataClient(
            chartHandler = { symbol, range ->
                when (range) {
                    TimeRange.ONE_DAY -> sampleChartData(
                        symbol = symbol,
                        timeRange = range,
                        price = 210.0,
                        previousClose = 200.0,
                        openPrice = 202.0,
                    )
                    TimeRange.ONE_MONTH -> {
                        delay(500L) // slow request that should be cancelled
                        sampleChartData(symbol = symbol, timeRange = range, price = 210.0, previousClose = 180.0, openPrice = null)
                    }
                    else -> sampleChartData(
                        symbol = symbol,
                        timeRange = range,
                        price = 210.0,
                        previousClose = 100.0,
                        openPrice = null,
                    )
                }
            },
        )
        val storage = InMemoryWatchlistStorage(listOf("AAPL"))
        val viewModel = DetailViewModel(
            symbol = "aapl",
            repository = StockRepository(fakeClient, storage),
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isInWatchlist)
        assertEquals(202.0, viewModel.uiState.value.dayStats?.openPrice!!, 0.0001)
        assertEquals(200.0, viewModel.uiState.value.dayStats?.previousClose!!, 0.0001)

        // Rapidly switch 1M -> 5Y so 1M is cancelled and 5Y wins
        viewModel.selectRange(TimeRange.ONE_MONTH)
        advanceTimeBy(100L)
        viewModel.selectRange(TimeRange.FIVE_YEARS)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(TimeRange.FIVE_YEARS, state.selectedRange)
        assertEquals(TimeRange.FIVE_YEARS, state.chartData?.timeRange)
        // 1D stats remain preserved
        assertEquals(202.0, state.dayStats?.openPrice!!, 0.0001)
        assertEquals(200.0, state.dayStats.previousClose, 0.0001)

        viewModel.toggleWatchlist()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isInWatchlist)
    }

    private fun sampleChartData(
        symbol: String,
        timeRange: TimeRange,
        price: Double,
        previousClose: Double = 145.0,
        openPrice: Double? = 146.0,
    ): StockChartData {
        val change = price - previousClose
        val pct = (change / previousClose) * 100.0
        return StockChartData(
            quote = StockQuote(
                symbol = symbol,
                displayName = "$symbol Inc.",
                exchange = "NASDAQ",
                currency = "USD",
                currentPrice = price,
                previousClose = previousClose,
                change = change,
                changePercent = pct,
                openPrice = openPrice,
                dayHigh = price + 2.0,
                dayLow = price - 2.0,
                fiftyTwoWeekHigh = price + 30.0,
                fiftyTwoWeekLow = price - 40.0,
                volume = 12_000_000L,
                marketTimeSeconds = 1795640402L,
                timezoneId = "America/New_York",
            ),
            timeRange = timeRange,
            baselinePrice = previousClose,
            rangeChange = change,
            rangeChangePercent = pct,
            points = listOf(
                PricePoint(1795617000L, previousClose),
                PricePoint(1795640400L, price),
            ),
        )
    }

    private class FakeMarketDataClient(
        private val chartHandler: suspend (String, TimeRange) -> StockChartData = { symbol, range ->
            throw UnsupportedOperationException("Unexpected fetchChart($symbol, $range)")
        },
        private val searchHandler: suspend (String) -> List<SearchResult> = { emptyList() },
    ) : MarketDataClient {
        override suspend fun fetchChart(symbol: String, timeRange: TimeRange): StockChartData =
            chartHandler(symbol, timeRange)

        override suspend fun search(query: String): List<SearchResult> = searchHandler(query)
    }

    private class InMemoryWatchlistStorage(initial: List<String>) : WatchlistStorage {
        private val state = MutableStateFlow(initial)
        override val symbols: Flow<List<String>> = state

        override suspend fun add(symbol: String) {
            val normalized = symbol.trim().uppercase(Locale.US)
            if (state.value.none { it.equals(normalized, ignoreCase = true) }) {
                state.value = state.value + normalized
            }
        }

        override suspend fun remove(symbol: String) {
            val normalized = symbol.trim().uppercase(Locale.US)
            state.value = state.value.filterNot { it.equals(normalized, ignoreCase = true) }
        }

        override suspend fun toggle(symbol: String) {
            val normalized = symbol.trim().uppercase(Locale.US)
            if (state.value.any { it.equals(normalized, ignoreCase = true) }) {
                remove(normalized)
            } else {
                add(normalized)
            }
        }
    }

    class MainDispatcherRule(
        private val dispatcher: TestDispatcher = StandardTestDispatcher(),
    ) : TestWatcher() {
        override fun starting(description: Description) {
            Dispatchers.setMain(dispatcher)
        }

        override fun finished(description: Description) {
            Dispatchers.resetMain()
        }
    }
}
