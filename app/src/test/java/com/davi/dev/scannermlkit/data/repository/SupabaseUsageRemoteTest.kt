package com.davi.dev.scannermlkit.data.repository

import com.davi.dev.scannermlkit.domain.model.Feature
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseUsageRemoteTest {
    private val requests = mutableListOf<Pair<HttpRequestData, String>>()

    private fun remote(
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String,
    ): SupabaseUsageRemote {
        val client: SupabaseClient =
            createSupabaseClient("https://example.supabase.co", "anon-key") {
                httpEngine =
                    MockEngine { request ->
                        val sent =
                            when (val content = request.body) {
                                is TextContent -> content.text
                                is OutgoingContent.ByteArrayContent -> content.bytes().decodeToString()
                                else -> ""
                            }
                        requests += request to sent
                        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                    }
                install(Postgrest)
            }
        return SupabaseUsageRemote { client }
    }

    @Test
    fun register_callsTheRpcWithTheFeatureAndAmountAndReadsTheNewTotal() = runBlocking {
        val total = remote(body = "3").register(Feature.WATERMARK, 1)
        assertEquals(3, total)
        val (request, body) = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/rest/v1/rpc/register_usage", request.url.encodedPath)
        assertTrue(body, body.contains("\"p_feature\":\"WATERMARK\"") && body.contains("\"p_amount\":1"))
    }

    @Test
    fun fetchAll_readsTheUsageTableAndIgnoresFeaturesThisVersionDoesNotKnow() = runBlocking {
        val result = remote(body = """[{"feature":"WATERMARK","used":2},{"feature":"SIGNATURE","used":1},{"feature":"FUTURE","used":9}]""").fetchAll()
        assertEquals(mapOf(Feature.WATERMARK to 2, Feature.SIGNATURE to 1), result)
        val request = requests.single().first
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/rest/v1/usage", request.url.encodedPath)
    }

    @Test
    fun fetchAll_isEmptyWhenTheUserHasNeverUsedAFeature() = runBlocking {
        assertEquals(emptyMap<Feature, Int>(), remote(body = "[]").fetchAll())
    }

    @Test
    fun aServerErrorIsThrownSoTheRepositoryKeepsItsCache() {
        val failing = remote(HttpStatusCode.Unauthorized, """{"message":"JWT expired","code":"PGRST301"}""")
        assertThrows(Exception::class.java) { runBlocking { failing.register(Feature.WATERMARK, 1) } }
    }
}
