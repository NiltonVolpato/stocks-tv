package to.volpa.stockstv.data.model

data class StockChartData(
    val quote: StockQuote,
    val timeRange: TimeRange,
    val baselinePrice: Double,
    val rangeChange: Double,
    val rangeChangePercent: Double,
    val points: List<PricePoint>,
) {
    val isRangePositive: Boolean get() = rangeChange >= 0.0
}
