package com.example.myapplication.di

import com.example.myapplication.data.cloud.CloudUser
import com.example.myapplication.data.cloud.LeaderboardEntry
import com.example.myapplication.data.model.UserState
import com.example.myapplication.domain.game.GameEvent
import com.example.myapplication.domain.game.Levels
import com.example.myapplication.domain.trading.PortfolioValuation
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** Coordinates startup, cloud sync and periodic portfolio valuation. */
class SessionManager(private val c: AppContainer) {

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val syncMutex = Mutex()

    @OptIn(FlowPreview::class)
    fun start() {
        c.appScope.launch {
            c.users.load()
            launch { c.fx.init() }
            val initialUser = c.cloud.user.value
            if (initialUser != null) {
                withTimeoutOrNull(6_000) { adoptUser(initialUser) }
            }
            _ready.value = true

            launch {
                c.cloud.user.distinctUntilChangedBy { it?.uid }.collect { u -> if (u != null) adoptUser(u) }
            }
            launch {
                c.users.state.filterNotNull().debounce(3_000).collect { upload(it) }
            }
        }
    }

    private suspend fun adoptUser(user: CloudUser) = syncMutex.withLock {
        _syncing.value = true
        try {
            val local = c.users.current
            val remote = c.cloud.download(user.uid)?.let { c.users.decode(it) }
            when {
                remote != null && (local.ownerUid != user.uid || remote.updatedAt > local.updatedAt) ->
                    c.users.replace(remote.copy(ownerUid = user.uid))
                local.ownerUid == user.uid -> Unit
                local.ownerUid == null -> c.users.update {
                    it.copy(ownerUid = user.uid, nickname = it.nickname.ifBlank { user.displayName.orEmpty() })
                }
                else -> c.users.replace(UserState(ownerUid = user.uid, nickname = user.displayName.orEmpty()))
            }
        } finally {
            _syncing.value = false
        }
    }

    @Volatile
    private var deleting = false

    private suspend fun upload(state: UserState) {
        if (deleting) return
        val user = c.cloud.user.value ?: return
        if (state.ownerUid != user.uid) return
        val entry = if (state.isOnboarded && state.nickname.isNotBlank()) {
            val summary = PortfolioValuation.compute(state, c.market.quotes.value, c.fx.rates.value)
            LeaderboardEntry(
                uid = user.uid,
                nickname = state.nickname,
                returnPct = summary.totalReturn,
                level = Levels.of(state.game.xp).number,
                xp = state.game.xp,
                badges = state.game.achievements.size,
                currency = state.currency,
            )
        } else null
        c.cloud.upload(user.uid, c.users.encode(state), entry)
    }

    /** Called periodically while the UI is visible. */
    suspend fun refreshPortfolio() {
        val state = c.users.current
        if (!state.isOnboarded) return
        c.fx.refresh()
        val quotes = c.market.quotes(state.positions.map { it.symbol }, maxAgeMs = 45_000)
        val all = c.market.quotes.value + quotes
        val summary = PortfolioValuation.compute(c.users.current, all, c.fx.rates.value)
        c.trading.recordEquity(summary)
    }

    suspend fun onAppForeground() {
        c.game.dispatch(GameEvent.AppOpened)
    }

    suspend fun signOut() {
        upload(c.users.current)
        c.cloud.signOut()
        c.settings.setLocalGuest(false)
        c.settings.setBrowseOnly(false)
        c.users.replace(UserState())
    }

    /** Permanently removes the cloud account (if any) and every piece of local data. */
    suspend fun deleteAccount(password: String?): Result<Unit> {
        deleting = true
        try {
            val r = c.cloud.deleteAccount(password)
            if (r.isFailure) return r
            c.cloud.signOut()
            c.users.replace(UserState())
            c.settings.clearAll()
            return Result.success(Unit)
        } finally {
            deleting = false
        }
    }
}
