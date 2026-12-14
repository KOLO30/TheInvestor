package com.example.myapplication.di

import android.app.Application
import android.content.Context
import com.example.myapplication.data.cloud.CloudService
import com.example.myapplication.data.market.FundamentalsRepository
import com.example.myapplication.data.market.FxRepository
import com.example.myapplication.data.market.MarketRepository
import com.example.myapplication.data.net.FinnhubApi
import com.example.myapplication.data.net.Http
import com.example.myapplication.data.net.NbpApi
import com.example.myapplication.data.net.YahooApi
import com.example.myapplication.data.settings.SettingsStore
import com.example.myapplication.data.user.UserRepository
import com.example.myapplication.domain.game.GameEngine
import com.example.myapplication.domain.trading.TradingEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val http = Http()
    private val yahoo = YahooApi(http)
    private val nbp = NbpApi(http)
    private val finnhub = FinnhubApi(http)

    val settings = SettingsStore(context)
    val fx = FxRepository(nbp, settings)
    val market = MarketRepository(yahoo)
    val fundamentals = FundamentalsRepository(yahoo, finnhub, settings)
    val users = UserRepository(context)
    val game = GameEngine(users, fx)
    val trading = TradingEngine(users, fx, game)
    val cloud: CloudService = CloudService.create(context)
    val session = SessionManager(this)
}

class InvestApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.session.start()
    }
}
