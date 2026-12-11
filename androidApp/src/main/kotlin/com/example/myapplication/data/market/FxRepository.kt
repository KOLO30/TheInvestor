package com.example.myapplication.data.market

import com.example.myapplication.data.net.NbpApi
import com.example.myapplication.data.settings.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable

/** NBP table A mid rates: PLN for 1 unit of a currency. */
@Serializable
data class FxRates(
    val plnPerUnit: Map<String, Double>,
    val date: String,
    val tableNo: String = "",
    val isFallback: Boolean = false,
    val fetchedAt: Long = 0,
) {
    private fun mid(code: String): Double? = when (code.uppercase()) {
        "PLN" -> 1.0
        else -> plnPerUnit[code.uppercase()]
    }

    /** Units of [to] for 1 unit of [from]. */
    fun rate(from: String, to: String): Double {
        if (from.equals(to, ignoreCase = true)) return 1.0
        val f = mid(from) ?: FALLBACK[from.uppercase()] ?: return 1.0
        val t = mid(to) ?: FALLBACK[to.uppercase()] ?: return 1.0
        return f / t
    }

    fun convert(amount: Double, from: String, to: String): Double = amount * rate(from, to)

    fun isKnown(code: String) = code.uppercase() == "PLN" || plnPerUnit.containsKey(code.uppercase())

    companion object {
        val FALLBACK = mapOf(
            "USD" to 3.88, "EUR" to 4.37, "GBP" to 5.17, "CHF" to 4.71, "DKK" to 0.585,
            "SEK" to 0.405, "NOK" to 0.38, "CZK" to 0.178, "HUF" to 0.012, "JPY" to 0.0246,
            "CAD" to 2.74, "AUD" to 2.70, "HKD" to 0.495,
        )
        val Fallback = FxRates(FALLBACK, date = "—", isFallback = true)
    }
}

class FxRepository(private val api: NbpApi, private val settings: SettingsStore) {

    private val _rates = MutableStateFlow(FxRates.Fallback)
    val rates: StateFlow<FxRates> = _rates.asStateFlow()
    private val mutex = Mutex()

    suspend fun init() {
        settings.cachedFx()?.let { _rates.value = it }
        refresh()
    }

    suspend fun refresh(force: Boolean = false): FxRates = mutex.withLock {
        val current = _rates.value
        val fresh = !current.isFallback && System.currentTimeMillis() - current.fetchedAt < 60 * 60 * 1000
        if (fresh && !force) return current
        runCatching {
            val table = api.tableA()
            FxRates(
                plnPerUnit = table.rates.associate { it.code.uppercase() to it.mid },
                date = table.effectiveDate,
                tableNo = table.no,
                fetchedAt = System.currentTimeMillis(),
            )
        }.onSuccess {
            _rates.value = it
            settings.saveFx(it)
        }
        _rates.value
    }
}
