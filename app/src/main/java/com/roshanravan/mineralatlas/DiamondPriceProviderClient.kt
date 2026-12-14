package com.roshanravan.mineralatlas

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

/**
 * MA-008 (Build 48) — Opt-in Live Subscriber Connectivity for Login to Rapaport (CSV Price Lists).
 *
 * Implements the verified Rapaport subscriber HTTPS POST CSV workflow:
 * - Round: POST https://technet.rapaport.com/HTTP/Prices/CSV2_Round.aspx
 * - Pear:  POST https://technet.rapaport.com/HTTP/Prices/CSV2_Pear.aspx
 *
 * Security & Compliance Guardrails:
 * - Strictly HTTPS-only; rejects unsafe cross-host or HTTP redirects (`instanceFollowRedirects = false`).
 * - Never transmits credentials unless the user explicitly invokes Login / Test Connection,
 *   Download / Update Price Lists, or explicitly enables opt-in Automatic Sync.
 * - Sanitized diagnostics expose only hostname/path, HTTP status, and error category — never
 *   usernames, passwords, tokens, raw headers, or proprietary pricing data.
 * - Pure Kotlin transport interface ([DiamondHttpTransport]) enables full simulated JVM testing.
 */

internal enum class DiamondAutoSyncFrequency(
    val key: String,
    val label: String,
    val intervalMs: Long,
) {
    Off("off", "Off (Default)", 0L),
    ManualOnly("manual", "Manual Update Only", 0L),
    EveryLaunch("every_launch", "Every Launch", 30L * 60L * 1000L), // 30-min dedup guard
    Daily("daily", "Daily", 24L * 3600L * 1000L),
    Weekly("weekly", "Weekly", 7L * 24L * 3600L * 1000L);

    companion object {
        fun fromKey(raw: String?): DiamondAutoSyncFrequency =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: Off
    }
}

internal enum class DiamondProviderErrorKind(val label: String) {
    None("OK"),
    InvalidCredentials("Invalid Credentials"),
    UnauthorizedSubscription("Subscription / Entitlement Required"),
    RateLimited("Rate Limit Reached"),
    NetworkUnavailable("Network Unavailable"),
    Timeout("Connection Timed Out"),
    UnsafeRedirect("Unsafe Redirect Rejected"),
    MalformedResponse("Malformed Server Response"),
    InvalidPriceList("Invalid Price List Payload"),
    ServerError("Provider Server Error"),
}

internal data class DiamondHttpRequest(
    val method: String, // "GET" or "POST"
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
)

internal data class DiamondHttpResponse(
    val statusCode: Int,
    val contentType: String = "",
    val body: String = "",
    val redirectLocation: String? = null,
    val errorKind: DiamondProviderErrorKind = DiamondProviderErrorKind.None,
    val errorMessage: String? = null,
)

internal interface DiamondHttpTransport {
    fun execute(request: DiamondHttpRequest): DiamondHttpResponse
}

internal data class DiamondConnectionDiagnostic(
    val endpointHostPath: String,
    val httpStatus: Int,
    val errorKind: DiamondProviderErrorKind,
    val summary: String,
) {
    fun formatCompact(): String =
        if (httpStatus > 0) "$endpointHostPath · HTTP $httpStatus (${errorKind.label})"
        else "$endpointHostPath · ${errorKind.label}"
}

internal data class DiamondConnectionTestResult(
    val success: Boolean,
    val provider: DiamondPriceProviderMode,
    val errorKind: DiamondProviderErrorKind = DiamondProviderErrorKind.None,
    val message: String,
    val diagnostic: DiamondConnectionDiagnostic? = null,
)

internal data class DiamondShapeDownloadOutcome(
    val shape: DiamondBenchmarkShape,
    val success: Boolean,
    val errorKind: DiamondProviderErrorKind = DiamondProviderErrorKind.None,
    val message: String,
    val preview: DiamondPriceImportPreview? = null,
    val rawChecksumSource: String = "",
    val sourceFormat: String = "CSV",
    val diagnostic: DiamondConnectionDiagnostic? = null,
)

internal data class DiamondDualDownloadResult(
    val provider: DiamondPriceProviderMode,
    val roundOutcome: DiamondShapeDownloadOutcome,
    val pearOutcome: DiamondShapeDownloadOutcome,
) {
    val anySuccess: Boolean get() = roundOutcome.success || pearOutcome.success
    val bothSuccess: Boolean get() = roundOutcome.success && pearOutcome.success
}

/**
 * Production Android HTTPS transport using [HttpsURLConnection] with strict TLS validation,
 * bounded timeouts, redirect blocking (preventing credential leakage across hosts), and zero secret logging.
 */
internal object HttpsDiamondTransport : DiamondHttpTransport {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 18_000

    override fun execute(request: DiamondHttpRequest): DiamondHttpResponse {
        if (!request.url.startsWith("https://", ignoreCase = true)) {
            return DiamondHttpResponse(
                statusCode = 0,
                errorKind = DiamondProviderErrorKind.UnsafeRedirect,
                errorMessage = "Only HTTPS endpoints are permitted.",
            )
        }
        var conn: HttpsURLConnection? = null
        return try {
            val url = URL(request.url)
            conn = (url.openConnection() as? HttpsURLConnection)
                ?: return DiamondHttpResponse(
                    statusCode = 0,
                    errorKind = DiamondProviderErrorKind.UnsafeRedirect,
                    errorMessage = "HTTPS connection required.",
                )
            conn.requestMethod = request.method
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            // Critical security guardrail: never auto-forward credentials across redirects!
            conn.instanceFollowRedirects = false
            conn.useCaches = false
            request.headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (request.method == "POST" && request.body != null) {
                conn.doOutput = true
                conn.outputStream.use { os ->
                    os.write(request.body.toByteArray(StandardCharsets.UTF_8))
                }
            }
            val code = conn.responseCode
            val contentType = conn.contentType.orEmpty()
            val location = conn.getHeaderField("Location")
            if (code in 300..399) {
                return DiamondHttpResponse(
                    statusCode = code,
                    contentType = contentType,
                    redirectLocation = location,
                    errorKind = DiamondProviderErrorKind.UnsafeRedirect,
                    errorMessage = "Rejected HTTP $code redirect to protect credentials.",
                )
            }
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { s ->
                BufferedReader(InputStreamReader(s, StandardCharsets.UTF_8)).readText()
            }.orEmpty()
            DiamondHttpResponse(statusCode = code, contentType = contentType, body = body)
        } catch (_: java.net.SocketTimeoutException) {
            DiamondHttpResponse(
                statusCode = 0,
                errorKind = DiamondProviderErrorKind.Timeout,
                errorMessage = "Connection timed out. Verify internet connectivity and retry.",
            )
        } catch (_: java.net.UnknownHostException) {
            DiamondHttpResponse(
                statusCode = 0,
                errorKind = DiamondProviderErrorKind.NetworkUnavailable,
                errorMessage = "Network unavailable or provider host unreachable. Offline manual pricing remains available.",
            )
        } catch (_: java.io.IOException) {
            DiamondHttpResponse(
                statusCode = 0,
                errorKind = DiamondProviderErrorKind.NetworkUnavailable,
                errorMessage = "Network error while contacting provider. Offline manual pricing remains available.",
            )
        } catch (_: Exception) {
            DiamondHttpResponse(
                statusCode = 0,
                errorKind = DiamondProviderErrorKind.ServerError,
                errorMessage = "Unexpected error during provider request.",
            )
        } finally {
            conn?.disconnect()
        }
    }
}

internal object DiamondPriceProviderClient {
    // Verified Rapaport subscriber CSV endpoints (HTTPS POST with application/x-www-form-urlencoded)
    const val RAPAPORT_ROUND_URL = "https://technet.rapaport.com/HTTP/Prices/CSV2_Round.aspx"
    const val RAPAPORT_PEAR_URL = "https://technet.rapaport.com/HTTP/Prices/CSV2_Pear.aspx"

    /**
     * Tests Rapaport subscriber login & Round CSV price-list entitlement without modifying local cache.
     */
    fun testConnection(
        provider: DiamondPriceProviderMode,
        username: String,
        password: String,
        transport: DiamondHttpTransport = HttpsDiamondTransport,
    ): DiamondConnectionTestResult = when (provider) {
        DiamondPriceProviderMode.RapaportLogin -> {
            val outcome = downloadRapaportCsvShape(
                shape = DiamondBenchmarkShape.Round,
                username = username,
                password = password,
                importedAtUtc = "Test",
                transport = transport,
            )
            if (outcome.success) {
                DiamondConnectionTestResult(
                    success = true,
                    provider = DiamondPriceProviderMode.RapaportLogin,
                    errorKind = DiamondProviderErrorKind.None,
                    message = "Rapaport login verified (${outcome.preview?.recordCount ?: 0} Round records validated; date: ${outcome.preview?.publicationDate ?: "Unknown"}).",
                    diagnostic = outcome.diagnostic,
                )
            } else {
                DiamondConnectionTestResult(
                    success = false,
                    provider = DiamondPriceProviderMode.RapaportLogin,
                    errorKind = outcome.errorKind,
                    message = outcome.message,
                    diagnostic = outcome.diagnostic,
                )
            }
        }
        else -> DiamondConnectionTestResult(
            success = false,
            provider = provider,
            errorKind = DiamondProviderErrorKind.None,
            message = "Selected provider (${provider.label}) operates locally and does not require remote authentication.",
        )
    }

    /**
     * Downloads and validates authorized Round and Pear CSV price lists independently.
     * Never mixes corrupt or partial records; callers commit each valid shape transactionally.
     */
    fun downloadBothLists(
        provider: DiamondPriceProviderMode,
        username: String,
        password: String,
        importedAtUtc: String,
        transport: DiamondHttpTransport = HttpsDiamondTransport,
    ): DiamondDualDownloadResult = when (provider) {
        DiamondPriceProviderMode.RapaportLogin -> {
            val round = downloadRapaportCsvShape(DiamondBenchmarkShape.Round, username, password, importedAtUtc, transport)
            val pear = downloadRapaportCsvShape(DiamondBenchmarkShape.Pear, username, password, importedAtUtc, transport)
            DiamondDualDownloadResult(provider, round, pear)
        }
        else -> {
            val msg = "Provider '${provider.label}' does not perform remote downloads."
            DiamondDualDownloadResult(
                provider = provider,
                roundOutcome = DiamondShapeDownloadOutcome(DiamondBenchmarkShape.Round, false, DiamondProviderErrorKind.None, msg),
                pearOutcome = DiamondShapeDownloadOutcome(DiamondBenchmarkShape.Pear, false, DiamondProviderErrorKind.None, msg),
            )
        }
    }

    fun downloadRapaportCsvShape(
        shape: DiamondBenchmarkShape,
        username: String,
        password: String,
        importedAtUtc: String,
        transport: DiamondHttpTransport = HttpsDiamondTransport,
    ): DiamondShapeDownloadOutcome {
        val u = username.trim()
        val p = password.trim()
        val url = if (shape == DiamondBenchmarkShape.Round) RAPAPORT_ROUND_URL else RAPAPORT_PEAR_URL
        val hostPath = sanitizeHostPath(url)
        if (u.isEmpty() || p.isEmpty()) {
            val msg = "Enter both Rapaport Username and Password."
            return DiamondShapeDownloadOutcome(
                shape = shape,
                success = false,
                errorKind = DiamondProviderErrorKind.InvalidCredentials,
                message = msg,
                diagnostic = DiamondConnectionDiagnostic(hostPath, 0, DiamondProviderErrorKind.InvalidCredentials, msg),
            )
        }
        val formBody = "username=${URLEncoder.encode(u, "UTF-8")}&password=${URLEncoder.encode(p, "UTF-8")}"
        val resp = transport.execute(
            DiamondHttpRequest(
                method = "POST",
                url = url,
                headers = mapOf(
                    "Content-Type" to "application/x-www-form-urlencoded",
                    "Accept" to "text/csv,text/plain,*/*",
                ),
                body = formBody,
            ),
        )
        if (resp.errorKind != DiamondProviderErrorKind.None) {
            val msg = resp.errorMessage ?: resp.errorKind.label
            return DiamondShapeDownloadOutcome(
                shape = shape,
                success = false,
                errorKind = resp.errorKind,
                message = msg,
                diagnostic = DiamondConnectionDiagnostic(hostPath, resp.statusCode, resp.errorKind, msg),
            )
        }
        when (resp.statusCode) {
            401 -> {
                val msg = "Rapaport login rejected (HTTP 401). Verify your subscriber username and password."
                return DiamondShapeDownloadOutcome(
                    shape, false, DiamondProviderErrorKind.InvalidCredentials, msg,
                    diagnostic = DiamondConnectionDiagnostic(hostPath, 401, DiamondProviderErrorKind.InvalidCredentials, msg),
                )
            }
            403 -> {
                val msg = "Rapaport price-list access denied (HTTP 403). Verify active price-list subscription entitlement."
                return DiamondShapeDownloadOutcome(
                    shape, false, DiamondProviderErrorKind.UnauthorizedSubscription, msg,
                    diagnostic = DiamondConnectionDiagnostic(hostPath, 403, DiamondProviderErrorKind.UnauthorizedSubscription, msg),
                )
            }
            429 -> {
                val msg = "Provider rate limit reached (HTTP 429). Please wait before retrying."
                return DiamondShapeDownloadOutcome(
                    shape, false, DiamondProviderErrorKind.RateLimited, msg,
                    diagnostic = DiamondConnectionDiagnostic(hostPath, 429, DiamondProviderErrorKind.RateLimited, msg),
                )
            }
            !in 200..299 -> {
                val msg = "Rapaport endpoint returned HTTP ${resp.statusCode} for ${shape.key} list."
                return DiamondShapeDownloadOutcome(
                    shape, false, DiamondProviderErrorKind.ServerError, msg,
                    diagnostic = DiamondConnectionDiagnostic(hostPath, resp.statusCode, DiamondProviderErrorKind.ServerError, msg),
                )
            }
        }
        val body = resp.body.trim()
        if (body.isEmpty()) {
            val msg = "Empty response from Rapaport ${shape.key} endpoint."
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.MalformedResponse, msg,
                diagnostic = DiamondConnectionDiagnostic(hostPath, resp.statusCode, DiamondProviderErrorKind.MalformedResponse, msg),
            )
        }
        val lower = body.take(400).lowercase(Locale.US)
        if (lower.contains("invalid") && (lower.contains("login") || lower.contains("password") || lower.contains("user"))) {
            val msg = "Rapaport rejected the supplied username or password."
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.InvalidCredentials, msg,
                diagnostic = DiamondConnectionDiagnostic(hostPath, resp.statusCode, DiamondProviderErrorKind.InvalidCredentials, msg),
            )
        }
        if (lower.contains("not subscribed") || lower.contains("entitlement") || lower.contains("no permission") || lower.contains("unauthorized")) {
            val msg = "Account lacks active Rapaport CSV price-list subscription entitlement."
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.UnauthorizedSubscription, msg,
                diagnostic = DiamondConnectionDiagnostic(hostPath, resp.statusCode, DiamondProviderErrorKind.UnauthorizedSubscription, msg),
            )
        }
        if (looksLikeHtmlOrAuthError(body)) {
            val msg = "Rejected HTML login or error page from Rapaport endpoint."
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.MalformedResponse, msg,
                diagnostic = DiamondConnectionDiagnostic(hostPath, resp.statusCode, DiamondProviderErrorKind.MalformedResponse, msg),
            )
        }
        // Electronic Rapaport CSV lists return full USD/ct; pass explicitScale=null first to guard against 100x anomalies
        val inspect = DiamondPriceListParser.inspectAndParseCsv(
            rawText = body,
            priceListId = "rapaport_${shape.key.lowercase(Locale.US)}",
            sourceLabel = "Rapaport",
            importedAtUtc = importedAtUtc,
            explicitScale = null,
        )
        if (!inspect.valid) {
            val msg = inspect.errors.firstOrNull() ?: "Rapaport CSV validation failed for ${shape.key}."
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.InvalidPriceList, msg, preview = inspect,
                diagnostic = DiamondConnectionDiagnostic(hostPath, resp.statusCode, DiamondProviderErrorKind.InvalidPriceList, msg),
            )
        }
        if (inspect.needsUnitConfirmation) {
            val msg = "Rapaport ${shape.key} response median price (${inspect.rawMedianPrice?.toPlainString()}) appears to be in hundreds rather than full USD/ct — blocked to prevent 100× pricing error."
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.InvalidPriceList, msg, preview = inspect,
                diagnostic = DiamondConnectionDiagnostic(hostPath, resp.statusCode, DiamondProviderErrorKind.InvalidPriceList, msg),
            )
        }
        val shapeEntries = inspect.entries.filter { it.benchmarkShape == shape }
        if (shapeEntries.isEmpty()) {
            val msg = "Rapaport CSV did not contain valid ${shape.key} rows."
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.InvalidPriceList, msg, preview = inspect,
                diagnostic = DiamondConnectionDiagnostic(hostPath, resp.statusCode, DiamondProviderErrorKind.InvalidPriceList, msg),
            )
        }
        val okMsg = "${shape.key}: ${shapeEntries.size} records validated (date: ${inspect.publicationDate})"
        return DiamondShapeDownloadOutcome(
            shape = shape,
            success = true,
            errorKind = DiamondProviderErrorKind.None,
            message = okMsg,
            preview = inspect.copy(entries = shapeEntries, recordCount = shapeEntries.size),
            rawChecksumSource = body,
            sourceFormat = "CSV",
            diagnostic = DiamondConnectionDiagnostic(hostPath, resp.statusCode, DiamondProviderErrorKind.None, okMsg),
        )
    }

    fun shouldRunAutoSync(
        frequency: DiamondAutoSyncFrequency,
        autoSyncAuthorized: Boolean,
        lastAttemptEpochMs: Long,
        nowEpochMs: Long,
    ): Boolean {
        if (!autoSyncAuthorized) return false
        if (frequency == DiamondAutoSyncFrequency.Off || frequency == DiamondAutoSyncFrequency.ManualOnly) return false
        if (lastAttemptEpochMs <= 0L) return true
        return (nowEpochMs - lastAttemptEpochMs) >= frequency.intervalMs
    }

    /**
     * Optional free public ECB reference exchange rate lookup via Frankfurter API
     * (`https://api.frankfurter.dev/v1/latest?base=USD&symbols=...`, zero API key, HTTPS-only).
     * Never blocks offline use; fails gracefully so manual exchange rate entry always works.
     */
    data class ExchangeRateFetchResult(
        val success: Boolean,
        val currencyCode: String,
        val ratePerUsd: String? = null,
        val rateDate: String = "",
        val sourceLabel: String = "ECB (Frankfurter)",
        val message: String,
    )

    fun fetchUsdExchangeRate(
        targetCurrency: String,
        transport: DiamondHttpTransport = HttpsDiamondTransport,
    ): ExchangeRateFetchResult {
        val code = targetCurrency.trim().uppercase(Locale.US)
        if (code == "USD") {
            return ExchangeRateFetchResult(true, "USD", "1.0", "", "Base USD", "USD is the primary diamond pricing currency (1.0).")
        }
        if (!Regex("^[A-Z]{3}$").matches(code)) {
            return ExchangeRateFetchResult(false, code, message = "Enter a valid 3-letter ISO currency code (e.g. EUR, GBP, CAD).")
        }
        val url = "https://api.frankfurter.dev/v1/latest?base=USD&symbols=$code"
        val resp = transport.execute(
            DiamondHttpRequest(
                method = "GET",
                url = url,
                headers = mapOf("Accept" to "application/json"),
            ),
        )
        if (resp.errorKind != DiamondProviderErrorKind.None || resp.statusCode !in 200..299) {
            return ExchangeRateFetchResult(
                success = false,
                currencyCode = code,
                message = resp.errorMessage ?: "ECB exchange rate service unavailable (HTTP ${resp.statusCode}). Enter rate manually.",
            )
        }
        // Lightweight regex extraction (pure Kotlin / zero org.json JVM stub risk)
        val dateMatch = Regex(""""date"\s*:\s*"([^"]+)"""").find(resp.body)
        val rateMatch = Regex(""""$code"\s*:\s*([0-9]+(?:\.[0-9]+)?)""").find(resp.body)
        val rateVal = rateMatch?.groupValues?.getOrNull(1)
        if (rateVal == null || DiamondPriceEngine.parseDecimal(rateVal) == null) {
            return ExchangeRateFetchResult(
                success = false,
                currencyCode = code,
                message = "Currency $code is not published by ECB Frankfurter (e.g., AED/ILS/HKD may require manual rate entry).",
            )
        }
        val dateStr = dateMatch?.groupValues?.getOrNull(1).orEmpty()
        return ExchangeRateFetchResult(
            success = true,
            currencyCode = code,
            ratePerUsd = rateVal,
            rateDate = dateStr,
            sourceLabel = "ECB via Frankfurter ($dateStr)",
            message = "Updated 1 USD = $rateVal $code (ECB $dateStr).",
        )
    }

    private fun sanitizeHostPath(rawUrl: String): String = runCatching {
        val u = URL(rawUrl)
        "${u.host}${u.path}"
    }.getOrDefault("technet.rapaport.com")

    private fun looksLikeHtmlOrAuthError(body: String): Boolean {
        val head = body.take(400).lowercase(Locale.US)
        return listOf("<html", "<!doctype", "<form", "<head>", "access denied", "sign in").any { head.contains(it) }
    }
}
