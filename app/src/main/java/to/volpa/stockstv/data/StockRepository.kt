package to.volpa.stockstv.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import to.volpa.stockstv.data.local.WatchlistStorage
import to.volpa.stockstv.data.model.SearchResult
import to.volpa.stockstv.data.model.StockChartData
import to.volpa.stockstv.data.model.TimeRange
import to.volpa.stockstv.data.remote.MarketDataClient

class StockRepository(
    private val marketDataClient: MarketDataClient,
    private val watchlistStorage: WatchlistStorage,
    private val maxConcurrentRequests: Int = DEFAULT_CONCURRENCY,
) {
    val watchlistSymbols: Flow<List<String>> = watchlistStorage.symbols

    suspend fun fetchQuotes(symbols: List<String>): Map<String, Result<StockChartData>> {
        if (symbols.isEmpty()) return emptyMap()
        val semaphore = Semaphore(maxConcurrentRequests)

        return coroutineScope {
            symbols.distinct().map { symbol ->
                async {
                    semaphore.withPermit {
                        symbol to fetchChart(symbol = symbol, timeRange = TimeRange.ONE_DAY)
                    }
                }
            }.awaitAll().toMap()
        }
    }

    suspend fun fetchChart(symbol: String, timeRange: TimeRange): Result<StockChartData> {
        return try {
            Result.success(marketDataClient.fetchChart(symbol = symbol, timeRange = timeRange))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    suspend fun search(query: String): Result<List<SearchResult>> {
        return try {
            Result.success(marketDataClient.search(query = query))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    suspend fun addToWatchlist(symbol: String) = watchlistStorage.add(symbol)

    suspend fun removeFromWatchlist(symbol: String) = watchlistStorage.remove(symbol)

    suspend fun toggleWatchlist(symbol: String) = watchlistStorage.toggle(symbol)

    companion object {
        private const val DEFAULT_CONCURRENCY = 4
    }
}
