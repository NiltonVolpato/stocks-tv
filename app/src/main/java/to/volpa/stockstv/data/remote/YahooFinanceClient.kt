package to.volpa.stockstv.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import to.volpa.stockstv.data.model.SearchResult
import to.volpa.stockstv.data.model.StockChartData
import to.volpa.stockstv.data.model.TimeRange
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface MarketDataClient {
    suspend fun fetchChart(symbol: String, timeRange: TimeRange): StockChartData
    suspend fun search(query: String): List<SearchResult>
}

class YahooFinanceClient(
    private val httpClient: OkHttpClient,
    private val baseUrls: List<String> = DEFAULT_BASE_URLS,
) : MarketDataClient {

    init {
        require(baseUrls.isNotEmpty()) { "At least one Yahoo Finance base URL is required" }
    }

    override suspend fun fetchChart(symbol: String, timeRange: TimeRange): StockChartData {
        val cleanSymbol = symbol.trim()
        if (cleanSymbol.isEmpty()) {
            throw YahooApiException("Symbol must not be blank")
        }

        val body = executeWithFallback { baseUrl ->
            baseUrl.toHttpUrl().newBuilder()
                .addPathSegments("v8/finance/chart")
                .addPathSegment(cleanSymbol)
                .addQueryParameter("range", timeRange.apiRange)
                .addQueryParameter("interval", timeRange.apiInterval)
                .build()
        }

        return YahooParser.parseChartResponse(rawJson = body, timeRange = timeRange)
    }

    override suspend fun search(query: String): List<SearchResult> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return emptyList()

        val body = executeWithFallback { baseUrl ->
            baseUrl.toHttpUrl().newBuilder()
                .addPathSegments("v1/finance/search")
                .addQueryParameter("q", cleanQuery)
                .addQueryParameter("quotesCount", DEFAULT_SEARCH_LIMIT.toString())
                .addQueryParameter("newsCount", "0")
                .build()
        }

        return YahooParser.parseSearchResponse(rawJson = body)
    }

    private suspend fun executeWithFallback(buildUrl: (String) -> HttpUrl): String {
        var lastException: Exception? = null

        for (baseUrl in baseUrls) {
            val request = Request.Builder()
                .url(buildUrl(baseUrl))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()

            try {
                return executeRequest(request)
            } catch (exception: YahooApiException) {
                val status = exception.httpStatusCode
                val isRetryableStatus = status == null || status == 429 || status >= 500
                lastException = exception
                if (!isRetryableStatus) throw exception
            } catch (exception: IOException) {
                lastException = exception
            }
        }

        throw lastException ?: YahooApiException("Failed to contact Yahoo Finance")
    }

    private suspend fun executeRequest(request: Request): String = withContext(Dispatchers.IO) {
        val call = httpClient.newCall(request)
        val response = call.await()
        response.use { res ->
            val bodyText = res.body.string()
            if (!res.isSuccessful) {
                throw YahooApiException(
                    message = "Yahoo Finance HTTP ${res.code}: ${res.message.ifBlank { "Request failed" }}",
                    httpStatusCode = res.code,
                )
            }
            if (bodyText.isBlank()) {
                throw YahooApiException("Yahoo Finance returned an empty response body")
            }
            bodyText
        }
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) {
                    continuation.resumeWithException(e)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                if (continuation.isActive) {
                    continuation.resume(response)
                } else {
                    response.close()
                }
            }
        })
    }

    companion object {
        val DEFAULT_BASE_URLS = listOf(
            "https://query1.finance.yahoo.com",
            "https://query2.finance.yahoo.com",
        )

        private const val DEFAULT_SEARCH_LIMIT = 15
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Google TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
