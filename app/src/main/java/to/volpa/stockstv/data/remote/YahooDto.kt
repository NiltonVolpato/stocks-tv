package to.volpa.stockstv.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class YahooChartEnvelopeDto(
    val chart: YahooChartBodyDto? = null,
)

@Serializable
internal data class YahooChartBodyDto(
    val result: List<YahooChartResultDto>? = null,
    val error: YahooErrorDto? = null,
)

@Serializable
internal data class YahooErrorDto(
    val code: String? = null,
    val description: String? = null,
)

@Serializable
internal data class YahooChartResultDto(
    val meta: YahooChartMetaDto? = null,
    val timestamp: List<Long?>? = null,
    val indicators: YahooIndicatorsDto? = null,
)

@Serializable
internal data class YahooChartMetaDto(
    val symbol: String? = null,
    val currency: String? = null,
    val exchangeName: String? = null,
    val fullExchangeName: String? = null,
    val shortName: String? = null,
    val longName: String? = null,
    val regularMarketPrice: Double? = null,
    val regularMarketChangePercent: Double? = null,
    val fulldayChange: Double? = null,
    val regularMarketDayHigh: Double? = null,
    val regularMarketDayLow: Double? = null,
    val fiftyTwoWeekHigh: Double? = null,
    val fiftyTwoWeekLow: Double? = null,
    val regularMarketVolume: Long? = null,
    val regularMarketTime: Long? = null,
    val exchangeTimezoneName: String? = null,
    val previousClose: Double? = null,
    val chartPreviousClose: Double? = null,
)

@Serializable
internal data class YahooIndicatorsDto(
    val quote: List<YahooQuoteSeriesDto>? = null,
)

@Serializable
internal data class YahooQuoteSeriesDto(
    val open: List<Double?>? = null,
    val close: List<Double?>? = null,
)

@Serializable
internal data class YahooSearchResponseDto(
    val quotes: List<YahooSearchQuoteDto>? = null,
)

@Serializable
internal data class YahooSearchQuoteDto(
    val symbol: String? = null,
    @SerialName("shortname") val shortName: String? = null,
    @SerialName("longname") val longName: String? = null,
    val quoteType: String? = null,
    @SerialName("exchDisp") val exchangeDisplay: String? = null,
    val exchange: String? = null,
)
