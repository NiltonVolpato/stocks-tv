package to.volpa.stockstv.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import okhttp3.OkHttpClient
import to.volpa.stockstv.data.StockRepository
import to.volpa.stockstv.data.local.WatchlistStore
import to.volpa.stockstv.data.remote.YahooFinanceClient
import java.util.concurrent.TimeUnit

private val Context.watchlistDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stocks_tv_watchlist",
)

class AppContainer(context: Context) {
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    private val yahooFinanceClient = YahooFinanceClient(httpClient = okHttpClient)
    private val watchlistStore = WatchlistStore(dataStore = context.watchlistDataStore)

    val stockRepository: StockRepository = StockRepository(
        marketDataClient = yahooFinanceClient,
        watchlistStorage = watchlistStore,
    )
}
