package to.volpa.stockstv.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import to.volpa.stockstv.data.StockRepository
import to.volpa.stockstv.data.model.SearchResult
import java.util.Locale

data class SearchUiState(
    val query: String = "",
    val results: List<SearchResult> = emptyList(),
    val watchlistSymbols: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val hasSearched: Boolean = false,
)

class SearchViewModel(
    private val repository: StockRepository,
    private val debounceMillis: Long = DEFAULT_DEBOUNCE_MS,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.watchlistSymbols.collect { symbols ->
                val normalized = symbols.map { it.uppercase(Locale.US) }.toSet()
                _uiState.update { it.copy(watchlistSymbols = normalized) }
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery, errorMessage = null) }
        searchJob?.cancel()

        val trimmed = newQuery.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(
                    results = emptyList(),
                    isLoading = false,
                    errorMessage = null,
                    hasSearched = false,
                )
            }
            return
        }

        searchJob = viewModelScope.launch {
            if (debounceMillis > 0L) {
                delay(debounceMillis)
            }
            executeSearch(trimmed)
        }
    }

    fun submitSearch() {
        val trimmed = _uiState.value.query.trim()
        searchJob?.cancel()
        if (trimmed.isEmpty()) return
        searchJob = viewModelScope.launch {
            executeSearch(trimmed)
        }
    }

    fun onToggleWatchlist(symbol: String) {
        viewModelScope.launch {
            repository.toggleWatchlist(symbol)
        }
    }

    private suspend fun executeSearch(query: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        val result = repository.search(query)
        result.fold(
            onSuccess = { matches ->
                _uiState.update {
                    it.copy(
                        results = matches,
                        isLoading = false,
                        errorMessage = null,
                        hasSearched = true,
                    )
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        results = emptyList(),
                        isLoading = false,
                        errorMessage = error.message ?: "Unable to search Yahoo Finance",
                        hasSearched = true,
                    )
                }
            },
        )
    }

    class Factory(
        private val repository: StockRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SearchViewModel(repository = repository) as T
        }
    }

    companion object {
        private const val DEFAULT_DEBOUNCE_MS = 350L
    }
}
