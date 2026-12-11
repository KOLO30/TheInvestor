package com.example.myapplication.data.net

import kotlinx.serialization.Serializable

@Serializable
data class NbpTable(
    val table: String = "A",
    val no: String = "",
    val effectiveDate: String = "",
    val rates: List<NbpRate> = emptyList(),
)

@Serializable
data class NbpRate(val currency: String = "", val code: String, val mid: Double)

class NbpApi(private val http: Http) {
    suspend fun tableA(): NbpTable =
        AppJson.decodeFromString<List<NbpTable>>(
            http.get("https://api.nbp.pl/api/exchangerates/tables/A?format=json")
        ).first()
}
