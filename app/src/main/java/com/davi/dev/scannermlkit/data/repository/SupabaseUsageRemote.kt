package com.davi.dev.scannermlkit.data.repository

import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.repository.UsageRemote
import com.davi.dev.scannermlkit.supabase
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseUsageRemote(
    private val client: () -> SupabaseClient = { supabase },
) : UsageRemote {
    @Serializable
    private data class Row(
        val feature: String,
        val used: Int,
    )

    override suspend fun fetchAll(): Map<Feature, Int> = client()
        .from("usage")
        .select()
        .decodeList<Row>()
        .mapNotNull { row -> Feature.entries.firstOrNull { it.name == row.feature }?.let { it to row.used } }
        .toMap()

    override suspend fun register(
        feature: Feature,
        amount: Int,
    ): Int = client()
        .postgrest
        .rpc(
            "register_usage",
            buildJsonObject {
                put("p_feature", feature.name)
                put("p_amount", amount)
            },
        ).decodeAs<Int>()
}
