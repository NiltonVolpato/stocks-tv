package to.volpa.stockstv.data.model

/**
 * Selectable historical chart windows mapped to Yahoo Finance chart API query parameters.
 */
enum class TimeRange(
    val label: String,
    val apiRange: String,
    val apiInterval: String,
) {
    ONE_DAY(label = "1D", apiRange = "1d", apiInterval = "5m"),
    FIVE_DAYS(label = "5D", apiRange = "5d", apiInterval = "15m"),
    ONE_MONTH(label = "1M", apiRange = "1mo", apiInterval = "1d"),
    SIX_MONTHS(label = "6M", apiRange = "6mo", apiInterval = "1d"),
    YEAR_TO_DATE(label = "YTD", apiRange = "ytd", apiInterval = "1d"),
    ONE_YEAR(label = "1Y", apiRange = "1y", apiInterval = "1wk"),
    FIVE_YEARS(label = "5Y", apiRange = "5y", apiInterval = "1wk"),
}
