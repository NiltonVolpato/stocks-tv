package to.volpa.stockstv

import android.app.Application
import to.volpa.stockstv.di.AppContainer

class StocksTvApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(applicationContext)
    }
}
