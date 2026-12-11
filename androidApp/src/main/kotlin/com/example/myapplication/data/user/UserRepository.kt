package com.example.myapplication.data.user

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.myapplication.data.model.UserState
import com.example.myapplication.data.net.AppJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.userStore by preferencesDataStore(name = "user_state")

class UserRepository(private val context: Context) {

    private val key = stringPreferencesKey("state_json")
    private val mutex = Mutex()

    private val _state = MutableStateFlow<UserState?>(null)
    /** Null until loaded from disk. */
    val state: StateFlow<UserState?> = _state.asStateFlow()

    val current: UserState get() = _state.value ?: UserState()

    suspend fun load() {
        val json = context.userStore.data.first()[key]
        _state.value = json?.let { decode(it) } ?: UserState()
    }

    fun decode(json: String): UserState? = runCatching { AppJson.decodeFromString<UserState>(json) }.getOrNull()

    fun encode(state: UserState): String = AppJson.encodeToString(UserState.serializer(), state)

    /** Atomically transforms the state and persists it. Returns the new state. */
    suspend fun update(transform: (UserState) -> UserState): UserState = mutex.withLock {
        val before = _state.value ?: UserState()
        val after = trim(transform(before)).copy(updatedAt = System.currentTimeMillis())
        persist(after)
        after
    }

    /** Replaces the whole state (e.g. after downloading it from the cloud). */
    suspend fun replace(state: UserState) = mutex.withLock { persist(trim(state)) }

    private suspend fun persist(state: UserState) {
        _state.value = state
        context.userStore.edit { it[key] = encode(state) }
    }

    private fun trim(s: UserState): UserState = s.copy(
        transactions = s.transactions.takeLast(MAX_TX),
        equityHistory = s.equityHistory.takeLast(MAX_EQUITY_POINTS),
        game = s.game.copy(viewedSymbols = s.game.viewedSymbols.takeLast(200)),
    )

    companion object {
        const val MAX_TX = 1000
        const val MAX_EQUITY_POINTS = 730
    }
}
