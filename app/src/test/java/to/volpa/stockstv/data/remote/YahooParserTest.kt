package to.volpa.stockstv.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import to.volpa.stockstv.data.model.TimeRange

class YahooParserTest {

    @Test
    fun parseChartResponse_oneDayStock_extractsQuoteStatsAndPoints() {
        val json = """
            {
              "chart": {
                "result": [{
                  "meta": {
                    "currency": "USD",
                    "symbol": "AAPL",
                    "fullExchangeName": "NasdaqGS",
                    "shortName": "Apple Inc.",
                    "regularMarketPrice": 210.50,
                    "previousClose": 200.00,
                    "chartPreviousClose": 200.00,
                    "regularMarketDayHigh": 212.00,
                    "regularMarketDayLow": 204.25,
                    "fiftyTwoWeekHigh": 230.00,
                    "fiftyTwoWeekLow": 165.00,
                    "regularMarketVolume": 53060252,
                    "regularMarketTime": 1795640402,
                    "exchangeTimezoneName": "America/New_York"
                  },
                  "timestamp": [1795617000, 1795617300, 1795617600],
                  "indicators": {
                    "quote": [{
                      "open": [205.00, 207.00, 209.00],
                      "close": [206.50, 208.00, 210.50]
                    }]
                  }
                }],
                "error": null
              }
            }
        """.trimIndent()

        val data = YahooParser.parseChartResponse(json, TimeRange.ONE_DAY)

        assertEquals("AAPL", data.quote.symbol)
        assertEquals("Apple Inc.", data.quote.displayName)
        assertEquals("NasdaqGS", data.quote.exchange)
        assertEquals(210.50, data.quote.currentPrice, 0.0001)
        assertEquals(200.00, data.quote.previousClose, 0.0001)
        assertEquals(10.50, data.rangeChange, 0.0001)
        assertEquals(5.25, data.rangeChangePercent, 0.0001)
        assertEquals(205.00, data.quote.openPrice!!, 0.0001)
        assertEquals(212.00, data.quote.dayHigh!!, 0.0001)
        assertEquals(204.25, data.quote.dayLow!!, 0.0001)
        assertEquals(230.00, data.quote.fiftyTwoWeekHigh!!, 0.0001)
        assertEquals(165.00, data.quote.fiftyTwoWeekLow!!, 0.0001)
        assertEquals(53060252L, data.quote.volume)
        assertEquals(3, data.points.size)
        assertEquals(206.50, data.points.first().price, 0.0001)
        assertEquals(210.50, data.points.last().price, 0.0001)
    }

    @Test
    fun parseChartResponse_fiveYearRangeWithoutPreviousClose_usesChartPreviousCloseAndOmitsOpen() {
        val json = """
            {
              "chart": {
                "result": [{
                  "meta": {
                    "symbol": "AAPL",
                    "longName": "Apple Inc.",
                    "regularMarketPrice": 350.00,
                    "chartPreviousClose": 175.00
                  },
                  "timestamp": [1600000000, 1700000000],
                  "indicators": {
                    "quote": [{
                      "open": [174.00, 340.00],
                      "close": [180.00, 350.00]
                    }]
                  }
                }]
              }
            }
        """.trimIndent()

        val data = YahooParser.parseChartResponse(json, TimeRange.FIVE_YEARS)

        assertEquals(TimeRange.FIVE_YEARS, data.timeRange)
        assertEquals(175.00, data.baselinePrice, 0.0001)
        assertEquals(175.00, data.rangeChange, 0.0001)
        assertEquals(100.0, data.rangeChangePercent, 0.0001)
        assertNull(data.quote.openPrice)
    }

    @Test
    fun parseChartResponse_skipsNullGapsAndHandlesMismatchedArrayLengths() {
        val json = """
            {
              "chart": {
                "result": [{
                  "meta": {
                    "symbol": "^GSPC",
                    "shortName": "S&P 500",
                    "regularMarketPrice": 7182.78,
                    "chartPreviousClose": 7201.09
                  },
                  "timestamp": [100, 200, 300, 400],
                  "indicators": {
                    "quote": [{
                      "open": [null, 7190.0],
                      "close": [7195.0, null, 7182.78]
                    }]
                  }
                }]
              }
            }
        """.trimIndent()

        val data = YahooParser.parseChartResponse(json, TimeRange.ONE_DAY)

        assertEquals("^GSPC", data.quote.symbol)
        assertEquals(2, data.points.size)
        assertEquals(100L, data.points[0].timestampSeconds)
        assertEquals(300L, data.points[1].timestampSeconds)
        assertEquals(7190.0, data.quote.openPrice!!, 0.0001)
        assertTrue(data.rangeChange < 0.0)
    }

    @Test
    fun parseChartResponse_yahooErrorPayload_throwsYahooApiException() {
        val json = """
            {
              "chart": {
                "result": null,
                "error": {
                  "code": "Not Found",
                  "description": "No data found, symbol may be delisted"
                }
              }
            }
        """.trimIndent()

        try {
            YahooParser.parseChartResponse(json, TimeRange.ONE_DAY)
            fail("Expected YahooApiException")
        } catch (exception: YahooApiException) {
            assertTrue(exception.message!!.contains("Not Found"))
        }
    }

    @Test
    fun parseChartResponse_malformedJson_throwsYahooApiException() {
        try {
            YahooParser.parseChartResponse("{not valid json", TimeRange.ONE_DAY)
            fail("Expected YahooApiException")
        } catch (exception: YahooApiException) {
            assertTrue(exception.message!!.contains("Malformed"))
        }
    }

    @Test
    fun parseSearchResponse_ranksPreferredTypesExcludesOptionsAndDeduplicates() {
        val json = """
            {
              "quotes": [
                {"symbol": "SAAPL=F", "shortname": "Apple Futures", "quoteType": "FUTURE", "exchDisp": "CME"},
                {"symbol": "AAPL", "longname": "Apple Inc.", "quoteType": "EQUITY", "exchDisp": "NASDAQ"},
                {"symbol": "aapl", "shortname": "Duplicate Apple", "quoteType": "EQUITY", "exchDisp": "NASDAQ"},
                {"symbol": "AAPL260116C00200000", "shortname": "Call Option", "quoteType": "OPTION"},
                {"symbol": "   ", "shortname": "Blank Symbol", "quoteType": "EQUITY"},
                {"symbol": "^GSPC", "shortname": "S&P 500", "quoteType": "INDEX", "exchDisp": "SNP"}
              ]
            }
        """.trimIndent()

        val results = YahooParser.parseSearchResponse(json)

        assertEquals(listOf("AAPL", "^GSPC", "SAAPL=F"), results.map { it.symbol })
        assertEquals("Apple Inc.", results[0].name)
        assertEquals("NASDAQ", results[0].exchange)
    }
}
