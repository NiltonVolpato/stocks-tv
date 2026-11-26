package to.volpa.stockstv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import to.volpa.stockstv.ui.navigation.StocksNavHost
import to.volpa.stockstv.ui.theme.StocksTvTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as StocksTvApplication).appContainer.stockRepository

        setContent {
            StocksTvTheme {
                StocksNavHost(repository = repository)
            }
        }
    }
}
