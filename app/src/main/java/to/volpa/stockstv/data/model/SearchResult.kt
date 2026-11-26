package to.volpa.stockstv.data.model

data class SearchResult(
    val symbol: String,
    val name: String,
    val exchange: String?,
    val quoteType: String?,
)

data class MarketIndexDescriptor(
    val symbol: String,
    val shortLabel: String,
)
