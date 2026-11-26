package to.volpa.stockstv.data.model

data class StockQuote(
    val symbol: String,
    val displayName: String,
    val exchange: String?,
    val currency: String,
    val currentPrice: Double,
    val previousClose: Double,
    val change: Double,
    val changePercent: Double,
    val openPrice: Double?,
    val dayHigh: Double?,
    val dayLow: Double?,
    val fiftyTwoWeekHigh: Double?,
    val fiftyTwoWeekLow: Double?,
    val volume: Long?,
    val marketTimeSeconds: Long?,
    val timezoneId: String?,
) {
    val isPositive: Boolean get() = change >= 0.0
}
