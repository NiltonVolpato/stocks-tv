package to.volpa.stockstv.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import to.volpa.stockstv.data.model.TimeRange

class YahooFinanceClientTest {

    private lateinit var primaryServer: MockWebServer
    private lateinit var fallbackServer: MockWebServer
    private lateinit var client: YahooFinanceClient

    @Before
    fun setUp() {
        primaryServer = MockWebServer().apply { start() }
        fallbackServer = MockWebServer().apply { start() }
        client = YahooFinanceClient(
            httpClient = OkHttpClient(),
            baseUrls = listOf(
                primaryServer.url("/").toString().removeSuffix("/"),
                fallbackServer.url("/").toString().removeSuffix("/"),
            ),
        )
    }

    @After
    fun tearDown() {
        primaryServer.shutdown()
        fallbackServer.shutdown()
    }

    @Test
    fun fetchChart_encodesIndexSymbolAndSendsUserAgent() = runTest {
        primaryServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(sampleChartJson("^GSPC", 7182.78, 7201.09)),
        )

        val data = client.fetchChart("^GSPC", TimeRange.ONE_DAY)
        val recorded = primaryServer.takeRequest()

        assertEquals("^GSPC", data.quote.symbol)
        assertEquals("/v8/finance/chart/%5EGSPC?range=1d&interval=5m", recorded.path)
        assertTrue(recorded.getHeader("User-Agent")!!.contains("Mozilla/5.0"))
        assertEquals(0, fallbackServer.requestCount)
    }

    @Test
    fun fetchChart_fallsBackToSecondaryHostOnServerError() = runTest {
        primaryServer.enqueue(MockResponse().setResponseCode(503).setBody("Service unavailable"))
        fallbackServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(sampleChartJson("NVDA", 213.90, 212.17)),
        )

        val data = client.fetchChart("NVDA", TimeRange.ONE_MONTH)

        assertEquals("NVDA", data.quote.symbol)
        assertEquals(1, primaryServer.requestCount)
        assertEquals(1, fallbackServer.requestCount)
        assertEquals("/v8/finance/chart/NVDA?range=1mo&interval=1d", fallbackServer.takeRequest().path)
    }

    @Test
    fun fetchChart_failsFastOn404WithoutCallingFallback() = runTest {
        primaryServer.enqueue(MockResponse().setResponseCode(404).setBody("Not found"))

        try {
            client.fetchChart("INVALID_TICKER", TimeRange.ONE_DAY)
            fail("Expected YahooApiException")
        } catch (exception: YahooApiException) {
            assertEquals(404, exception.httpStatusCode)
            assertEquals(1, primaryServer.requestCount)
            assertEquals(0, fallbackServer.requestCount)
        }
    }

    @Test
    fun fetchChart_propagatesRateLimitWhenBothHostsReturn429() = runTest {
        primaryServer.enqueue(MockResponse().setResponseCode(429).setBody("Too many requests"))
        fallbackServer.enqueue(MockResponse().setResponseCode(429).setBody("Too many requests"))

        try {
            client.fetchChart("AAPL", TimeRange.ONE_DAY)
            fail("Expected YahooApiException")
        } catch (exception: YahooApiException) {
            assertEquals(429, exception.httpStatusCode)
            assertEquals(1, primaryServer.requestCount)
            assertEquals(1, fallbackServer.requestCount)
        }
    }

    @Test
    fun search_sendsExpectedQueryParametersAndParsesResults() = runTest {
        primaryServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "quotes": [
                        {"symbol": "TSLA", "longname": "Tesla, Inc.", "quoteType": "EQUITY", "exchDisp": "NASDAQ"}
                      ]
                    }
                    """.trimIndent(),
                ),
        )

        val results = client.search("tesla")
        val recorded = primaryServer.takeRequest()

        assertEquals("/v1/finance/search?q=tesla&quotesCount=15&newsCount=0", recorded.path)
        assertEquals(1, results.size)
        assertEquals("TSLA", results.first().symbol)
    }

    private fun sampleChartJson(symbol: String, price: Double, prevClose: Double): String = """
        {
          "chart": {
            "result": [{
              "meta": {
                "symbol": "$symbol",
                "shortName": "$symbol Corp",
                "regularMarketPrice": $price,
                "previousClose": $prevClose,
                "chartPreviousClose": $prevClose
              },
              "timestamp": [1795617000, 1795617300],
              "indicators": {
                "quote": [{
                  "open": [$prevClose, $price],
                  "close": [$prevClose, $price]
                }]
              }
            }]
          }
        }
    """.trimIndent()
}
