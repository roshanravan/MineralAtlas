package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * Simulated JVM regression & provider validation suite for MineralAtlas v1.0.0 Build 48.
 *
 * NOTE: All network/provider tests below use simulated [DiamondHttpTransport] stubs with strictly
 * fictional prices.
 */
class Build47AcceptanceTest {

    private val fictionalRapaportRoundCsv = """
        BR,VS1,F,0.90,0.99,6500,2026-12-11
        BR,VS1,F,1.00,1.49,8500,2026-12-11
        BR,VS1,F,1.50,1.99,10000,2026-12-11
    """.trimIndent()

    private val fictionalRapaportPearCsv = """
        PS,VS1,F,1.50,1.99,8500,2026-12-11
    """.trimIndent()

    @Test
    fun providerOrderAndFactoryDefaultMatchV100FinalSpec() {
        val modes = DiamondPriceProviderMode.entries
        assertEquals(
            listOf(
                DiamondPriceProviderMode.RapaportLogin,
                DiamondPriceProviderMode.Manual,
                DiamondPriceProviderMode.AuthorizedCsv,
                DiamondPriceProviderMode.FictionalFixture,
            ),
            modes,
        )
        assertEquals("Login to Rapaport", DiamondPriceProviderMode.RapaportLogin.label)
        assertEquals("Manual Pricing", DiamondPriceProviderMode.Manual.label)
        assertEquals("CSV Import", DiamondPriceProviderMode.AuthorizedCsv.label)
        assertEquals("Demo Pricing", DiamondPriceProviderMode.FictionalFixture.label)
        assertEquals(DiamondPriceProviderMode.RapaportLogin, DiamondSyncMetadata().activeProvider)
        // Legacy persisted modern_api keys migrate cleanly to RapaportLogin
        assertEquals(DiamondPriceProviderMode.RapaportLogin, DiamondPriceProviderMode.fromKey("modern_api"))
        assertEquals(DiamondPriceProviderMode.RapaportLogin, DiamondPriceProviderMode.fromKey("legacy_api"))
        assertEquals(DiamondAutoSyncFrequency.Off, DiamondCalculatorSettings().autoSyncFrequency)
        assertFalse(DiamondCalculatorSettings().connectionAuthorized)
        // Unified 19-shape selector keeps commonly traded Round first and all 19 shapes accessible
        assertEquals(19, DiamondCalcShape.entries.size)
        assertEquals(DiamondCalcShape.Round, DiamondCalcShape.entries.first())
    }

    @Test
    fun simulatedRapaportLoginAndDualRoundPearCsvDownloadSucceeds() {
        val requests = mutableListOf<DiamondHttpRequest>()
        val transport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest): DiamondHttpResponse {
                requests += request
                return when (request.url) {
                    DiamondPriceProviderClient.RAPAPORT_ROUND_URL ->
                        DiamondHttpResponse(200, "text/csv", fictionalRapaportRoundCsv)
                    DiamondPriceProviderClient.RAPAPORT_PEAR_URL ->
                        DiamondHttpResponse(200, "text/csv", fictionalRapaportPearCsv)
                    else -> DiamondHttpResponse(404)
                }
            }
        }

        val testRes = DiamondPriceProviderClient.testConnection(
            DiamondPriceProviderMode.RapaportLogin, "sim_user", "sim_pass#1", transport,
        )
        assertTrue(testRes.success)
        assertNotNull(testRes.diagnostic)
        assertEquals("technet.rapaport.com/HTTP/Prices/CSV2_Round.aspx", testRes.diagnostic?.endpointHostPath)
        assertEquals(200, testRes.diagnostic?.httpStatus)
        assertEquals("POST", requests.first().method)
        assertEquals("application/x-www-form-urlencoded", requests.first().headers["Content-Type"])
        assertTrue(requests.first().body.orEmpty().contains("username=sim_user"))
        assertTrue(requests.first().body.orEmpty().contains("password=sim_pass%231"))

        val dual = DiamondPriceProviderClient.downloadBothLists(
            provider = DiamondPriceProviderMode.RapaportLogin,
            username = "sim_user",
            password = "sim_pass#1",
            importedAtUtc = "2026-12-13 00:00 UTC",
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
    fun simulatedRapaportLoginHandlesErrorsRedirectsHtmlAnd100xProtectionWithSanitizedDiagnostics() {
        // 1. Invalid credentials (HTTP 401) — diagnostics never expose secret
        val invalidTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) = DiamondHttpResponse(401, "text/html", "")
        }
        val invalidRes = DiamondPriceProviderClient.testConnection(
            DiamondPriceProviderMode.RapaportLogin, "secret_user_123", "ultra_secret_pw_999", invalidTransport,
        )
        assertFalse(invalidRes.success)
        assertEquals(DiamondProviderErrorKind.InvalidCredentials, invalidRes.errorKind)
        assertFalse(invalidRes.message.contains("ultra_secret_pw_999"))
        assertFalse(invalidRes.diagnostic?.formatCompact().orEmpty().contains("ultra_secret_pw_999"))

        // 2. Missing subscription entitlement (HTTP 403)
        val forbiddenTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) = DiamondHttpResponse(403, "text/plain", "Forbidden")
        }
        val forbiddenRes = DiamondPriceProviderClient.testConnection(
            DiamondPriceProviderMode.RapaportLogin, "user", "pass", forbiddenTransport,
        )
        assertFalse(forbiddenRes.success)
        assertEquals(DiamondProviderErrorKind.UnauthorizedSubscription, forbiddenRes.errorKind)

        // 3. Partial failure (Round succeeds, Pear fails with HTTP 500 — Round preserved independently!)
        val partialTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) = when (request.url) {
                DiamondPriceProviderClient.RAPAPORT_ROUND_URL ->
                    DiamondHttpResponse(200, "text/csv", fictionalRapaportRoundCsv)
                DiamondPriceProviderClient.RAPAPORT_PEAR_URL ->
                    DiamondHttpResponse(500, "text/plain", "Server error")
                else -> DiamondHttpResponse(404)
            }
        }
        val partialDual = DiamondPriceProviderClient.downloadBothLists(
            DiamondPriceProviderMode.RapaportLogin, "user", "pass", "2026-12-13", transport = partialTransport,
        )
        assertTrue(partialDual.roundOutcome.success)
        assertFalse(partialDual.pearOutcome.success)
        assertEquals(DiamondProviderErrorKind.ServerError, partialDual.pearOutcome.errorKind)

        // 4. HTML login page returned with HTTP 200 rejected
        val htmlTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) =
                DiamondHttpResponse(200, "text/html", "<html><body>Please Sign In</body></html>")
        }
        val htmlRes = DiamondPriceProviderClient.downloadRapaportCsvShape(
            DiamondBenchmarkShape.Round, "u", "p", "2026-12-13", htmlTransport,
        )
        assertFalse(htmlRes.success)
        assertEquals(DiamondProviderErrorKind.MalformedResponse, htmlRes.errorKind)

        // 5. 100x anomaly protection (hundreds-scaled prices rejected instead of silently multiplying!)
        val hundredsTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) =
                DiamondHttpResponse(200, "text/csv", "BR,VS1,F,1.50,1.99,100,2026-12-11\n")
        }
        val hundredsRes = DiamondPriceProviderClient.downloadRapaportCsvShape(
            DiamondBenchmarkShape.Round, "u", "p", "2026-12-13", hundredsTransport,
        )
        assertFalse(hundredsRes.success)
        assertEquals(DiamondProviderErrorKind.InvalidPriceList, hundredsRes.errorKind)
        assertTrue(hundredsRes.message.contains("100×"))

        // 6. Network timeout & unsafe HTTP redirect rejection
        val timeoutTransport = object : DiamondHttpTransport {
            override fun execute(request: DiamondHttpRequest) = DiamondHttpResponse(
                statusCode = 0, errorKind = DiamondProviderErrorKind.Timeout, errorMessage = "Timed out",
            )
        }
        val timeoutRes = DiamondPriceProviderClient.testConnection(
            DiamondPriceProviderMode.RapaportLogin, "u", "p", timeoutTransport,
        )
        assertFalse(timeoutRes.success)
        assertEquals(DiamondProviderErrorKind.Timeout, timeoutRes.errorKind)

        val httpReject = HttpsDiamondTransport.execute(
            DiamondHttpRequest("POST", "http://technet.rapaport.com/HTTP/Prices/CSV2_Round.aspx"),
        )
        assertEquals(DiamondProviderErrorKind.UnsafeRedirect, httpReject.errorKind)
    }

    @Test
    fun autoSyncDefaultsOffAndRespectsAuthorizationAndInterval() {
        val now = 1_800_000_000_000L
        assertFalse(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.Off, true, 0L, now))
        assertFalse(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.ManualOnly, true, 0L, now))
        assertFalse(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.Daily, false, 0L, now))
        assertTrue(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.Daily, true, 0L, now))
        assertFalse(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.Daily, true, now - 3600_000L, now))
        assertTrue(DiamondPriceProviderClient.shouldRunAutoSync(DiamondAutoSyncFrequency.Daily, true, now - 25L * 3600_000L, now))
    }

    @Test
    fun inclusionPlotterFactoryDefaultsAndFreshnessLabels() {
        val diamondBuiltIn = InclusionPlotterEngine.factoryDefaultTemplate(PlotterMode.Diamond, emptyList())
        assertEquals("round_brilliant", diamondBuiltIn.builtInId)
        assertFalse(diamondBuiltIn.displayLabel.contains("Large Culet", ignoreCase = true))

        val coloredBuiltIn = InclusionPlotterEngine.factoryDefaultTemplate(PlotterMode.ColoredGemstone, emptyList())
        assertEquals("cushion", coloredBuiltIn.builtInId)

        assertEquals("No Active List", DiamondPriceStore.evaluateFreshnessLabel("None"))
        assertEquals("Fictional Demo", DiamondPriceStore.evaluateFreshnessLabel(DiamondFictionalFixtures.FIXTURE_DATE))
    }
}
