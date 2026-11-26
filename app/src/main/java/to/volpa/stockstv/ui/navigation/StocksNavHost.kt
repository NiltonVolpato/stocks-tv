package to.volpa.stockstv.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import to.volpa.stockstv.data.StockRepository
import to.volpa.stockstv.ui.dashboard.DashboardScreen
import to.volpa.stockstv.ui.dashboard.DashboardViewModel
import to.volpa.stockstv.ui.detail.DetailScreen
import to.volpa.stockstv.ui.detail.DetailViewModel
import to.volpa.stockstv.ui.search.SearchScreen
import to.volpa.stockstv.ui.search.SearchViewModel

@Serializable
private data object DashboardRoute

@Serializable
private data object SearchRoute

@Serializable
private data class DetailRoute(val symbol: String)

@Composable
fun StocksNavHost(
    repository: StockRepository,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = DashboardRoute,
    ) {
        composable<DashboardRoute> {
            val viewModel: DashboardViewModel = viewModel(
                factory = DashboardViewModel.Factory(repository = repository),
            )
            DashboardScreen(
                viewModel = viewModel,
                onOpenSearch = { navController.navigate(SearchRoute) },
                onOpenDetail = { symbol -> navController.navigate(DetailRoute(symbol = symbol)) },
            )
        }

        composable<SearchRoute> {
            val viewModel: SearchViewModel = viewModel(
                factory = SearchViewModel.Factory(repository = repository),
            )
            SearchScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenDetail = { symbol -> navController.navigate(DetailRoute(symbol = symbol)) },
            )
        }

        composable<DetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<DetailRoute>()
            val viewModel: DetailViewModel = viewModel(
                key = "detail_${route.symbol}",
                factory = DetailViewModel.Factory(
                    symbol = route.symbol,
                    repository = repository,
                ),
            )
            DetailScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
