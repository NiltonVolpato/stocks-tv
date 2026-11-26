package to.volpa.stockstv.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class WatchlistStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createStore(scope: TestScope, fileName: String): WatchlistStore {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { File(tempFolder.root, "$fileName.preferences_pb") },
        )
        return WatchlistStore(dataStore)
    }

    @Test
    fun freshStore_emitsDefaultStarterWatchlist() = runTest(UnconfinedTestDispatcher()) {
        val store = createStore(this, "fresh")

        assertEquals(WatchlistStore.DEFAULT_WATCHLIST_SYMBOLS, store.symbols.first())
    }

    @Test
    fun add_normalizesCaseDeduplicatesAndPreservesOrder() = runTest(UnconfinedTestDispatcher()) {
        val store = createStore(this, "add")

        store.add("  pltr ")
        store.add("aapl") // already in defaults
        store.add("PLTR") // duplicate of newly added

        val symbols = store.symbols.first()
        assertEquals(WatchlistStore.DEFAULT_WATCHLIST_SYMBOLS + "PLTR", symbols)
    }

    @Test
    fun removeAll_keepsWatchlistEmptyWithoutReseedingDefaults() = runTest(UnconfinedTestDispatcher()) {
        val store = createStore(this, "empty")

        WatchlistStore.DEFAULT_WATCHLIST_SYMBOLS.forEach { symbol ->
            store.remove(symbol)
        }

        assertTrue(store.symbols.first().isEmpty())
    }

    @Test
    fun toggle_addsAbsentSymbolAndRemovesPresentSymbol() = runTest(UnconfinedTestDispatcher()) {
        val store = createStore(this, "toggle")

        store.toggle("SPY")
        assertTrue(store.symbols.first().contains("SPY"))

        store.toggle("spy")
        assertTrue(!store.symbols.first().contains("SPY"))
    }
}
