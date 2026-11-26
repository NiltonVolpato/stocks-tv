package to.volpa.stockstv.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import to.volpa.stockstv.data.model.MarketIndexDescriptor
import java.util.Locale

interface WatchlistStorage {
    val symbols: Flow<List<String>>
    suspend fun add(symbol: String)
    suspend fun remove(symbol: String)
    suspend fun toggle(symbol: String)
}

class WatchlistStore(
    private val dataStore: DataStore<Preferences>,
) : WatchlistStorage {

    override val symbols: Flow<List<String>> = dataStore.data.map { preferences ->
        val initialized = preferences[KEY_INITIALIZED] ?: false
        if (!initialized) {
            DEFAULT_WATCHLIST_SYMBOLS
        } else {
            decodeSymbols(preferences[KEY_SYMBOLS].orEmpty())
        }
    }

    override suspend fun add(symbol: String) {
        val normalized = normalizeSymbol(symbol) ?: return
        dataStore.edit { preferences ->
            val current = readCurrentSymbols(preferences)
            if (current.none { it.equals(normalized, ignoreCase = true) }) {
                val updated = current + normalized
                preferences[KEY_INITIALIZED] = true
                preferences[KEY_SYMBOLS] = encodeSymbols(updated)
            } else if (preferences[KEY_INITIALIZED] != true) {
                preferences[KEY_INITIALIZED] = true
                preferences[KEY_SYMBOLS] = encodeSymbols(current)
            }
        }
    }

    override suspend fun remove(symbol: String) {
        val normalized = normalizeSymbol(symbol) ?: return
        dataStore.edit { preferences ->
            val current = readCurrentSymbols(preferences)
            val updated = current.filterNot { it.equals(normalized, ignoreCase = true) }
            preferences[KEY_INITIALIZED] = true
            preferences[KEY_SYMBOLS] = encodeSymbols(updated)
        }
    }

    override suspend fun toggle(symbol: String) {
        val normalized = normalizeSymbol(symbol) ?: return
        dataStore.edit { preferences ->
            val current = readCurrentSymbols(preferences)
            val updated = if (current.any { it.equals(normalized, ignoreCase = true) }) {
                current.filterNot { it.equals(normalized, ignoreCase = true) }
            } else {
                current + normalized
            }
            preferences[KEY_INITIALIZED] = true
            preferences[KEY_SYMBOLS] = encodeSymbols(updated)
        }
    }

    private fun readCurrentSymbols(preferences: Preferences): List<String> {
        val initialized = preferences[KEY_INITIALIZED] ?: false
        return if (!initialized) {
            DEFAULT_WATCHLIST_SYMBOLS
        } else {
            decodeSymbols(preferences[KEY_SYMBOLS].orEmpty())
        }
    }

    private fun normalizeSymbol(raw: String): String? {
        val trimmed = raw.trim().uppercase(Locale.US)
        return trimmed.takeIf { it.isNotEmpty() && !it.contains(DELIMITER) }
    }

    private fun encodeSymbols(symbols: List<String>): String =
        symbols.joinToString(separator = DELIMITER.toString())

    private fun decodeSymbols(encoded: String): List<String> {
        if (encoded.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        return encoded
            .split(DELIMITER)
            .mapNotNull { normalizeSymbol(it) }
            .filter { seen.add(it) }
    }

    companion object {
        private const val DELIMITER = ','
        private val KEY_INITIALIZED = booleanPreferencesKey("watchlist_initialized")
        private val KEY_SYMBOLS = stringPreferencesKey("watchlist_symbols")

        val DEFAULT_WATCHLIST_SYMBOLS: List<String> = listOf(
            "AAPL",
            "MSFT",
            "NVDA",
            "GOOGL",
            "AMZN",
            "TSLA",
            "META",
            "BRK-B",
        )

        val DEFAULT_MARKET_INDICES: List<MarketIndexDescriptor> = listOf(
            MarketIndexDescriptor(symbol = "^GSPC", shortLabel = "S&P 500"),
            MarketIndexDescriptor(symbol = "^DJI", shortLabel = "Dow"),
            MarketIndexDescriptor(symbol = "^IXIC", shortLabel = "Nasdaq"),
            MarketIndexDescriptor(symbol = "^RUT", shortLabel = "Russell"),
        )
    }
}
