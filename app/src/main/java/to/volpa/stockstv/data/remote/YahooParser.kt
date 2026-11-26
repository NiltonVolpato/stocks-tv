package to.volpa.stockstv.data.remote

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import to.volpa.stockstv.data.model.PricePoint
import to.volpa.stockstv.data.model.SearchResult
import to.volpa.stockstv.data.model.StockChartData
import to.volpa.stockstv.data.model.StockQuote
import to.volpa.stockstv.data.model.TimeRange
import java.io.IOException
import java.util.Locale

class YahooApiException(
    message: String,
    val httpStatusCode: Int? = null,
    cause: Throwable? = null,
) : IOException(message, cause)

internal object YahooParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val preferredQuoteTypes = setOf(
        "EQUITY",
        "ETF",
        "INDEX",
        "MUTUALFUND",
        "CRYPTOCURRENCY",
    )

    private val excludedQuoteTypes = setOf(
        "OPTION",
    )

    fun parseChartResponse(
        rawJson: String,
        timeRange: TimeRange,
    ): StockChartData {
        val envelope = try {
            json.decodeFromString<YahooChartEnvelopeDto>(rawJson)
        } catch (exception: SerializationException) {
            throw YahooApiException("Malformed Yahoo Finance chart payload", cause = exception)
        } catch (exception: IllegalArgumentException) {
            throw YahooApiException("Invalid Yahoo Finance chart payload", cause = exception)
        }

        val body = envelope.chart
            ?: throw YahooApiException("Missing chart payload in Yahoo Finance response")

        body.error?.let { error ->
            val detail = listOfNotNull(error.code, error.description).joinToString(": ")
            throw YahooApiException(detail.ifBlank { "Yahoo Finance chart error" })
        }

        val result = body.result?.firstOrNull()
            ?: throw YahooApiException("Yahoo Finance returned no chart results")

        val meta = result.meta
            ?: throw YahooApiException("Yahoo Finance chart response missing metadata")

        val symbol = meta.symbol?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw YahooApiException("Yahoo Finance chart metadata missing symbol")

        val timestamps = result.timestamp.orEmpty()
        val series = result.indicators?.quote?.firstOrNull()
        val closes = series?.close.orEmpty()
        val pairCount = minOf(timestamps.size, closes.size)

        val points = ArrayList<PricePoint>(pairCount)
        for (index in 0 until pairCount) {
            val timestamp = timestamps[index] ?: continue
            val price = closes[index]?.takeIf { it.isFinite() } ?: continue
            points.add(PricePoint(timestampSeconds = timestamp, price = price))
        }

        val currentPrice = meta.regularMarketPrice?.takeIf { it.isFinite() }
            ?: points.lastOrNull()?.price
            ?: throw YahooApiException("Yahoo Finance returned no market price for $symbol")

        val previousClose = (meta.previousClose ?: meta.chartPreviousClose)
            ?.takeIf { it.isFinite() && it > 0.0 }
            ?: points.firstOrNull()?.price
            ?: currentPrice

        val baselinePrice = if (timeRange == TimeRange.ONE_DAY) {
            previousClose
        } else {
            meta.chartPreviousClose?.takeIf { it.isFinite() && it > 0.0 }
                ?: points.firstOrNull()?.price
                ?: currentPrice
        }

        val rangeChange = currentPrice - baselinePrice
        val rangeChangePercent = computePercentChange(change = rangeChange, baseline = baselinePrice)

        val dayChange = if (timeRange == TimeRange.ONE_DAY) {
            rangeChange
        } else {
            meta.fulldayChange?.takeIf { it.isFinite() } ?: rangeChange
        }

        val dayChangePercent = if (timeRange == TimeRange.ONE_DAY) {
            rangeChangePercent
        } else {
            meta.regularMarketChangePercent?.takeIf { it.isFinite() } ?: rangeChangePercent
        }

        val openPrice = if (timeRange == TimeRange.ONE_DAY) {
            series?.open?.firstOrNull { it != null && it.isFinite() }
        } else {
            null
        }

        val displayName = meta.shortName?.trim()?.takeIf { it.isNotEmpty() }
            ?: meta.longName?.trim()?.takeIf { it.isNotEmpty() }
            ?: symbol

        val exchange = meta.fullExchangeName?.trim()?.takeIf { it.isNotEmpty() }
            ?: meta.exchangeName?.trim()?.takeIf { it.isNotEmpty() }

        val quote = StockQuote(
            symbol = symbol,
            displayName = displayName,
            exchange = exchange,
            currency = meta.currency?.trim()?.takeIf { it.isNotEmpty() } ?: "USD",
            currentPrice = currentPrice,
            previousClose = previousClose,
            change = dayChange,
            changePercent = dayChangePercent,
            openPrice = openPrice,
            dayHigh = meta.regularMarketDayHigh?.takeIf { it.isFinite() },
            dayLow = meta.regularMarketDayLow?.takeIf { it.isFinite() },
            fiftyTwoWeekHigh = meta.fiftyTwoWeekHigh?.takeIf { it.isFinite() },
            fiftyTwoWeekLow = meta.fiftyTwoWeekLow?.takeIf { it.isFinite() },
            volume = meta.regularMarketVolume?.takeIf { it >= 0L },
            marketTimeSeconds = meta.regularMarketTime,
            timezoneId = meta.exchangeTimezoneName?.trim()?.takeIf { it.isNotEmpty() },
        )

        return StockChartData(
            quote = quote,
            timeRange = timeRange,
            baselinePrice = baselinePrice,
            rangeChange = rangeChange,
            rangeChangePercent = rangeChangePercent,
            points = points,
        )
    }

    fun parseSearchResponse(rawJson: String): List<SearchResult> {
        val response = try {
            json.decodeFromString<YahooSearchResponseDto>(rawJson)
        } catch (exception: SerializationException) {
            throw YahooApiException("Malformed Yahoo Finance search payload", cause = exception)
        } catch (exception: IllegalArgumentException) {
            throw YahooApiException("Invalid Yahoo Finance search payload", cause = exception)
        }

        val seenSymbols = LinkedHashSet<String>()
        val candidates = response.quotes.orEmpty().mapNotNull { dto ->
            val symbol = dto.symbol?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val normalizedType = dto.quoteType?.trim()?.uppercase(Locale.US)
            if (normalizedType in excludedQuoteTypes) return@mapNotNull null

            val normalizedKey = symbol.uppercase(Locale.US)
            if (!seenSymbols.add(normalizedKey)) return@mapNotNull null

            val name = dto.longName?.trim()?.takeIf { it.isNotEmpty() }
                ?: dto.shortName?.trim()?.takeIf { it.isNotEmpty() }
                ?: symbol

            val exchange = dto.exchangeDisplay?.trim()?.takeIf { it.isNotEmpty() }
                ?: dto.exchange?.trim()?.takeIf { it.isNotEmpty() }

            val priority = if (normalizedType in preferredQuoteTypes) 0 else 1
            priority to SearchResult(
                symbol = symbol,
                name = name,
                exchange = exchange,
                quoteType = normalizedType,
            )
        }

        return candidates
            .sortedBy { it.first }
            .map { it.second }
    }

    private fun computePercentChange(change: Double, baseline: Double): Double {
        if (!baseline.isFinite() || baseline == 0.0) return 0.0
        return (change / baseline) * 100.0
    }
}
