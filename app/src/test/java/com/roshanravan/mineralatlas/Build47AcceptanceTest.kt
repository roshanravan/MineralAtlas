package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * Simulated JVM regression & provider validation suite for MineralAtlas v1.0.0 Build 47.
 *
 * NOTE: All network/provider tests below use simulated [DiamondHttpTransport] stubs with strictly
 * fictional prices. Actual live subscriber validation with authorized credentials remains a
 * physical owner acceptance step on-device.
 */
class Build47AcceptanceTest {

    private val fictionalModernRoundJson = """
        [
          {"shape":"Round","low_size":0.90,"high_size":0.99,"color":"F","clarity":"VS1","caratprice":"6500.00","date":"2026-12-11"},
          {"shape":"Round","low_size":1.00,"high_size":1.49,"color":"F","clarity":"VS1","caratprice":"8500.00","date":"2026-12-11"},
          {"shape":"Round","low_size":1.50,"high_size":1.99,"color":"F","clarity":"VS1","caratprice":"10000.00","date":"2026-12-11"}
        ]
    """.trimIndent()

    private val fictionalModernPearJson = """
        [
          {"shape":"Pear","low_size":1.50,"high_size":1.99,"color":"F","clarity":"VS1","caratprice":"8500.00","date":"2026-12-11"}
        ]
    """.trimIndent()

    private val fictionalLegacyRoundCsv = """
        BR,VS1,F,0.90,0.99,6500,2026-12-11
        BR,VS1,F,1.00,1.49,8500,2026-12-11
        BR,VS1,F,1.50,1.99,10000,2026-12-11
    """.trimIndent()

    private val fictionalLegacyPearCsv = """
        PS,VS1,F,1.50,1.99,8500,2026-12-11
    """.trimIndent()

    @Test
    fun providerOrderAndFactoryDefaultMatchBuild47Spec() {
        val modes = DiamondPriceProviderMode.entries
        assertEquals(
            listOf(
                DiamondPriceProviderMode.ModernApi,
                DiamondPriceProviderMode.LegacyApi,
                DiamondPriceProviderMode.Manual,
                DiamondPriceProviderMode.AuthorizedCsv,
                DiamondPriceProviderMode.FictionalFixture,
            ),
            modes,
        )
        assertEquals(DiamondPriceProviderMode.ModernApi, DiamondSyncMetadata().activeProvider)
        assertEquals(DiamondAutoSyncFrequency.Off, DiamondCalculatorSettings().autoSyncFrequency)
        assertFalse(DiamondCalculatorSettings().connectionAuthorized)
        // Unified 19-shape selector keeps commonly traded Round first and all 19 shapes accessible
        assertEquals(19, DiamondCalcShape.entries.size)
        assertEquals(DiamondCalcShape.Round, DiamondCalcShape.entries.first())
    }

    @Test
    fun simulatedModernApiAuthAndDualRoundPearDownloadSucceeds() {
        val transport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest): DiamondHttpResponse = when (request.url) {
                DiamondPriceProviderClient.MODERN_AUTH_URL ->
                    DiamondHttpResponse(200, "application/json", """{"access_token":"SIMULATED_BEARER_TOKEN_123456","expires_in":28800}""")
                DiamondPriceProviderClient.MODERN_ROUND_LIST_URL ->
                    DiamondHttpResponse(200, "application/json", fictionalModernRoundJson)
                DiamondPriceProviderClient.MODERN_PEAR_LIST_URL ->
                    DiamondHttpResponse(200, "application/json", fictionalModernPearJson)
                else -> DiamondHttpResponse(404)
            }
        }

        val testRes = DiamondPriceProviderClient.testConnection(
            DiamondPriceProviderMode.ModernApi, "sim_client_id", "sim_client_secret", transport,
        )
        assertTrue(testRes.success)
        assertNotNull(testRes.authToken)

        val dual = DiamondPriceProviderClient.downloadBothLists(
            provider = DiamondPriceProviderMode.ModernApi,
            primaryId = "sim_client_id",
            secret = "sim_client_secret",
            importedAtUtc = "2026-12-13 00:00 UTC",
            existingToken = testRes.authToken,
            transport = transport,
        )
        assertTrue(dual.bothSuccess)
        assertEquals(3, dual.roundOutcome.preview?.recordCount)
        assertEquals(1, dual.pearOutcome.preview?.recordCount)
        assertEquals(DiamondBenchmarkShape.Round, dual.roundOutcome.preview?.entries?.first()?.benchmarkShape)
        assertEquals(DiamondBenchmarkShape.Pear, dual.pearOutcome.preview?.entries?.first()?.benchmarkShape)
        assertEquals(0, BigDecimal("10000.00").compareTo(dual.roundOutcome.preview?.entries?.last()?.pricePerCarat))
    }

    @Test
    fun simulatedModernApiHandlesInvalidCredsExpiredTokenUnauthorizedNetworkTimeoutAndPartialFailure() {
        // 1. Invalid credentials (401 on auth)
        val invalidTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) = DiamondHttpResponse(401, "application/json", """{"error":"invalid_client"}""")
        }
        val invalidRes = DiamondPriceProviderClient.testConnection(
            DiamondPriceProviderMode.ModernApi, "bad_id", "bad_secret", invalidTransport,
        )
        assertFalse(invalidRes.success)
        assertEquals(DiamondProviderErrorKind.InvalidCredentials, invalidRes.errorKind)

        // 2. Unauthorized subscription (403 on list)
        val forbiddenTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) = when (request.url) {
                DiamondPriceProviderClient.MODERN_AUTH_URL ->
                    DiamondHttpResponse(200, "application/json", """{"access_token":"TOK_12345678901234567890"}""")
                else -> DiamondHttpResponse(403, "application/json", """{"error":"no_entitlement"}""")
            }
        }
        val forbiddenDual = DiamondPriceProviderClient.downloadBothLists(
            DiamondPriceProviderMode.ModernApi, "id", "sec", "2026-12-13", transport = forbiddenTransport,
        )
        assertFalse(forbiddenDual.anySuccess)
        assertEquals(DiamondProviderErrorKind.UnauthorizedSubscription, forbiddenDual.roundOutcome.errorKind)

        // 3. Expired token automatically re-authenticates once cleanly
        var authCalls = 0
        var roundCalls = 0
        val expiredRetryTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest): DiamondHttpResponse = when (request.url) {
                DiamondPriceProviderClient.MODERN_AUTH_URL -> {
                    authCalls++
                    DiamondHttpResponse(200, "application/json", """{"access_token":"FRESH_TOKEN_12345678901234"}""")
                }
                DiamondPriceProviderClient.MODERN_ROUND_LIST_URL -> {
                    roundCalls++
                    if (roundCalls == 1) DiamondHttpResponse(401)
                    else DiamondHttpResponse(200, "application/json", fictionalModernRoundJson)
                }
                DiamondPriceProviderClient.MODERN_PEAR_LIST_URL ->
                    DiamondHttpResponse(200, "application/json", fictionalModernPearJson)
                else -> DiamondHttpResponse(404)
            }
        }
        val staleToken = DiamondAuthToken("OLD_TOK", 0L, System.currentTimeMillis() + 3600_000L)
        val retryDual = DiamondPriceProviderClient.downloadBothLists(
            DiamondPriceProviderMode.ModernApi, "id", "sec", "2026-12-13",
            existingToken = staleToken, transport = expiredRetryTransport,
        )
        assertTrue(retryDual.bothSuccess)
        assertEquals(1, authCalls)
        assertEquals(2, roundCalls)

        // 4. Partial failure (Round succeeds, Pear fails with 500 — Round preserved independently!)
        val partialTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) = when (request.url) {
                DiamondPriceProviderClient.MODERN_AUTH_URL ->
                    DiamondHttpResponse(200, "application/json", """{"access_token":"PARTIAL_TOKEN_123456789012"}""")
                DiamondPriceProviderClient.MODERN_ROUND_LIST_URL ->
                    DiamondHttpResponse(200, "application/json", fictionalModernRoundJson)
                else -> DiamondHttpResponse(500)
            }
        }
        val partialDual = DiamondPriceProviderClient.downloadBothLists(
            DiamondPriceProviderMode.ModernApi, "id", "sec", "2026-12-13", transport = partialTransport,
        )
        assertTrue(partialDual.roundOutcome.success)
        assertFalse(partialDual.pearOutcome.success)
        assertEquals(DiamondProviderErrorKind.ServerError, partialDual.pearOutcome.errorKind)

        // 5. Network unavailable & Timeout
        val offlineTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) =
                DiamondHttpResponse(0, errorKind = DiamondProviderErrorKind.NetworkUnavailable, errorMessage = "Offline")
        }
        val offlineRes = DiamondPriceProviderClient.testConnection(DiamondPriceProviderMode.ModernApi, "id", "sec", offlineTransport)
        assertEquals(DiamondProviderErrorKind.NetworkUnavailable, offlineRes.errorKind)

        val timeoutTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) =
                DiamondHttpResponse(0, errorKind = DiamondProviderErrorKind.Timeout, errorMessage = "Timeout")
        }
        val timeoutRes = DiamondPriceProviderClient.testConnection(DiamondPriceProviderMode.ModernApi, "id", "sec", timeoutTransport)
        assertEquals(DiamondProviderErrorKind.Timeout, timeoutRes.errorKind)
    }

    @Test
    fun simulatedLegacyCsvValidatesRoundPearRejectsHtmlAndBlocks100xAnomalies() {
        val okLegacy = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) = when (request.url) {
                DiamondPriceProviderClient.LEGACY_ROUND_URL -> DiamondHttpResponse(200, "text/csv", fictionalLegacyRoundCsv)
                DiamondPriceProviderClient.LEGACY_PEAR_URL -> DiamondHttpResponse(200, "text/csv", fictionalLegacyPearCsv)
                else -> DiamondHttpResponse(404)
            }
        }
        val dual = DiamondPriceProviderClient.downloadBothLists(
            DiamondPriceProviderMode.LegacyApi, "user", "pass", "2026-12-13", transport = okLegacy,
        )
        assertTrue(dual.bothSuccess)
        assertEquals(3, dual.roundOutcome.preview?.recordCount)
        assertEquals(1, dual.pearOutcome.preview?.recordCount)

        // HTML login page returned with HTTP 200 MUST be rejected!
        val htmlLogin = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) =
                DiamondHttpResponse(200, "text/html", "<!DOCTYPE html><html><body>Please Sign In</body></html>")
        }
        val htmlRes = DiamondPriceProviderClient.testConnection(DiamondPriceProviderMode.LegacyApi, "u", "p", htmlLogin)
        assertFalse(htmlRes.success)
        assertEquals(DiamondProviderErrorKind.MalformedResponse, htmlRes.errorKind)

        // 100x unit anomaly protection (hundreds values instead of full USD/ct blocked on live auto-parse!)
        val hundredsTrap = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) =
                DiamondHttpResponse(200, "text/csv", "BR,VS1,F,1.50,1.99,100,2026-12-11\n")
        }
        val hundredsRes = DiamondPriceProviderClient.testConnection(DiamondPriceProviderMode.LegacyApi, "u", "p", hundredsTrap)
        assertFalse(hundredsRes.success)
        assertEquals(DiamondProviderErrorKind.InvalidPriceList, hundredsRes.errorKind)
        assertTrue(hundredsRes.message.contains("100×"))

        // Unsafe HTTP redirect blocked by HttpsDiamondTransport
        val unsafeHttp = HttpsDiamondTransport.execute(DiamondHttpRequest("POST", "http://insecure.example.com/list"))
        assertEquals(DiamondProviderErrorKind.UnsafeRedirect, unsafeHttp.errorKind)
    }

    @Test
    fun optionalAutoSyncRequiresExplicitAuthorizationAndRespectsIntervals() {
        val now = 1_750_000_000_000L
        assertFalse(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.Off, true, 0L, now))
        assertFalse(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.ManualOnly, true, 0L, now))
        assertFalse(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.Daily, false, 0L, now))
        assertTrue(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.Daily, true, 0L, now))
        assertFalse(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.Daily, true, now - 3600_000L, now))
        assertTrue(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.Daily, true, now - 25L * 3600_000L, now))
    }
}
