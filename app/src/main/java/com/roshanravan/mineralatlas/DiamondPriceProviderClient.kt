package com.roshanravan.mineralatlas

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

/**
 * MA-008 (Build 47) — Opt-in Live Subscriber Connectivity for Professional Diamond Pricing.
 *
 * Implements the exact documented endpoints from Appendix A without inventing parameters or
 * bypassing authentication/entitlements:
 * - Legacy CSV:
 *     POST https://technet.rapaport.com/HTTP/Prices/CSV2_Round.aspx
 *     POST https://technet.rapaport.com/HTTP/Prices/CSV2_Pear.aspx
 * - Modern API:
 *     POST https://authztoken.api.rapaport.com/api/get
 *     GET  https://technet.rapnetapis.com/pricelist/api/Prices/list?shape=Round&csvnormalized=true
 *     GET  https://technet.rapnetapis.com/pricelist/api/Prices/list?shape=Pear&csvnormalized=true
 *
 * Security & Compliance Guardrails:
 * - Strictly HTTPS-only; rejects unsafe cross-host or HTTP redirects (`instanceFollowRedirects = false`).
 * - Never transmits credentials unless the user explicitly invokes Test Connection, Connect,
 *   Download/Update, or explicitly enables opt-in Automatic Sync.
 * - Never logs secrets, tokens, credentials, or raw server responses.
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
    ExpiredAuth("Authentication Expired"),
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

internal data class DiamondAuthToken(
    val accessToken: String,
    val issuedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs >= (expiresAtEpochMs - 60_000L)
}

internal data class DiamondConnectionTestResult(
    val success: Boolean,
    val provider: DiamondPriceProviderMode,
    val errorKind: DiamondProviderErrorKind = DiamondProviderErrorKind.None,
    val message: String,
    val authToken: DiamondAuthToken? = null,
)

internal data class DiamondShapeDownloadOutcome(
    val shape: DiamondBenchmarkShape,
    val success: Boolean,
    val errorKind: DiamondProviderErrorKind = DiamondProviderErrorKind.None,
    val message: String,
    val preview: DiamondPriceImportPreview? = null,
    val rawChecksumSource: String = "",
    val sourceFormat: String = "JSON",
)

internal data class DiamondDualDownloadResult(
    val provider: DiamondPriceProviderMode,
    val roundOutcome: DiamondShapeDownloadOutcome,
    val pearOutcome: DiamondShapeDownloadOutcome,
    val authToken: DiamondAuthToken? = null,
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
    // Exact Appendix A documented endpoints (zero invented paths!)
    const val LEGACY_ROUND_URL = "https://technet.rapaport.com/HTTP/Prices/CSV2_Round.aspx"
    const val LEGACY_PEAR_URL = "https://technet.rapaport.com/HTTP/Prices/CSV2_Pear.aspx"
    const val MODERN_AUTH_URL = "https://authztoken.api.rapaport.com/api/get"
    const val MODERN_ROUND_LIST_URL = "https://technet.rapnetapis.com/pricelist/api/Prices/list?shape=Round&csvnormalized=true"
    const val MODERN_PEAR_LIST_URL = "https://technet.rapnetapis.com/pricelist/api/Prices/list?shape=Pear&csvnormalized=true"

    private const val DEFAULT_TOKEN_TTL_MS = 8L * 3600L * 1000L

    /**
     * Authenticates with the Modern API token endpoint using subscriber-supplied
     * `client_id` and `client_secret`.
     */
    fun authenticateModern(
        clientId: String,
        clientSecret: String,
        transport: DiamondHttpTransport = HttpsDiamondTransport,
        nowMs: Long = System.currentTimeMillis(),
    ): DiamondConnectionTestResult {
        val cid = clientId.trim()
        val sec = clientSecret.trim()
        if (cid.isEmpty() || sec.isEmpty()) {
            return DiamondConnectionTestResult(
                success = false,
                provider = DiamondPriceProviderMode.ModernApi,
                errorKind = DiamondProviderErrorKind.InvalidCredentials,
                message = "Enter both Client ID and Client Secret.",
            )
        }
        fun jsonEsc(s: String): String = s
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
        val payload = """{"client_id":"${jsonEsc(cid)}","client_secret":"${jsonEsc(sec)}"}"""
        val resp = transport.execute(
            DiamondHttpRequest(
                method = "POST",
                url = MODERN_AUTH_URL,
                headers = mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                ),
                body = payload,
            ),
        )
        classifyTransportFailure(resp, DiamondPriceProviderMode.ModernApi)?.let { return it }

        val parsedToken = extractModernToken(resp.body, nowMs)
            ?: return DiamondConnectionTestResult(
                success = false,
                provider = DiamondPriceProviderMode.ModernApi,
                errorKind = DiamondProviderErrorKind.MalformedResponse,
                message = "Authentication endpoint returned an unrecognized token payload (HTTP ${resp.statusCode}).",
            )

        return DiamondConnectionTestResult(
            success = true,
            provider = DiamondPriceProviderMode.ModernApi,
            errorKind = DiamondProviderErrorKind.None,
            message = "Modern API authenticated cleanly (Bearer token acquired; ready to download Round & Pear lists).",
            authToken = parsedToken,
        )
    }

    /**
     * Tests connectivity & credentials for the active provider without modifying cached lists.
     */
    fun testConnection(
        provider: DiamondPriceProviderMode,
        primaryId: String,
        secret: String,
        transport: DiamondHttpTransport = HttpsDiamondTransport,
        nowMs: Long = System.currentTimeMillis(),
    ): DiamondConnectionTestResult = when (provider) {
        DiamondPriceProviderMode.ModernApi -> authenticateModern(primaryId, secret, transport, nowMs)
        DiamondPriceProviderMode.LegacyApi -> {
            val outcome = downloadLegacyShape(
                shape = DiamondBenchmarkShape.Round,
                username = primaryId,
                password = secret,
                importedAtUtc = "Test",
                transport = transport,
            )
            if (outcome.success) {
                DiamondConnectionTestResult(
                    success = true,
                    provider = DiamondPriceProviderMode.LegacyApi,
                    errorKind = DiamondProviderErrorKind.None,
                    message = "Legacy CSV endpoint verified (${outcome.preview?.recordCount ?: 0} Round records validated; date: ${outcome.preview?.publicationDate ?: "Unknown"}).",
                )
            } else {
                DiamondConnectionTestResult(
                    success = false,
                    provider = DiamondPriceProviderMode.LegacyApi,
                    errorKind = outcome.errorKind,
                    message = outcome.message,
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
     * Downloads and validates Round and Pear price lists independently for Modern API or Legacy CSV.
     * Never mixes corrupt or partial records; callers commit each valid shape transactionally.
     */
    fun downloadBothLists(
        provider: DiamondPriceProviderMode,
        primaryId: String,
        secret: String,
        importedAtUtc: String,
        existingToken: DiamondAuthToken? = null,
        transport: DiamondHttpTransport = HttpsDiamondTransport,
        nowMs: Long = System.currentTimeMillis(),
    ): DiamondDualDownloadResult = when (provider) {
        DiamondPriceProviderMode.ModernApi -> {
            val token = if (existingToken != null && !existingToken.isExpired(nowMs)) {
                existingToken
            } else {
                val auth = authenticateModern(primaryId, secret, transport, nowMs)
                if (!auth.success || auth.authToken == null) {
                    val failRound = DiamondShapeDownloadOutcome(
                        shape = DiamondBenchmarkShape.Round,
                        success = false,
                        errorKind = auth.errorKind,
                        message = auth.message,
                    )
                    val failPear = DiamondShapeDownloadOutcome(
                        shape = DiamondBenchmarkShape.Pear,
                        success = false,
                        errorKind = auth.errorKind,
                        message = auth.message,
                    )
                    return DiamondDualDownloadResult(provider, failRound, failPear, null)
                }
                auth.authToken
            }
            var round = downloadModernShape(DiamondBenchmarkShape.Round, token, importedAtUtc, transport)
            var activeToken = token
            // If cached token expired server-side (401), re-authenticate ONCE and retry cleanly
            if (!round.success && round.errorKind == DiamondProviderErrorKind.ExpiredAuth && existingToken != null) {
                val reauth = authenticateModern(primaryId, secret, transport, nowMs)
                if (reauth.success && reauth.authToken != null) {
                    activeToken = reauth.authToken
                    round = downloadModernShape(DiamondBenchmarkShape.Round, activeToken, importedAtUtc, transport)
                }
            }
            val pear = downloadModernShape(DiamondBenchmarkShape.Pear, activeToken, importedAtUtc, transport)
            DiamondDualDownloadResult(provider, round, pear, activeToken)
        }

        DiamondPriceProviderMode.LegacyApi -> {
            val round = downloadLegacyShape(DiamondBenchmarkShape.Round, primaryId, secret, importedAtUtc, transport)
            val pear = downloadLegacyShape(DiamondBenchmarkShape.Pear, primaryId, secret, importedAtUtc, transport)
            DiamondDualDownloadResult(provider, round, pear, null)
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

    fun downloadModernShape(
        shape: DiamondBenchmarkShape,
        token: DiamondAuthToken,
        importedAtUtc: String,
        transport: DiamondHttpTransport = HttpsDiamondTransport,
    ): DiamondShapeDownloadOutcome {
        val url = if (shape == DiamondBenchmarkShape.Round) MODERN_ROUND_LIST_URL else MODERN_PEAR_LIST_URL
        val resp = transport.execute(
            DiamondHttpRequest(
                method = "GET",
                url = url,
                headers = mapOf(
                    "Authorization" to "Bearer ${token.accessToken}",
                    "Accept" to "application/json",
                ),
            ),
        )
        if (resp.errorKind != DiamondProviderErrorKind.None) {
            return DiamondShapeDownloadOutcome(shape, false, resp.errorKind, resp.errorMessage ?: resp.errorKind.label)
        }
        when (resp.statusCode) {
            401 -> return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.ExpiredAuth,
                "Modern API authentication expired or unauthorized (HTTP 401). Reconnect with valid credentials.",
            )
            403 -> return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.UnauthorizedSubscription,
                "Subscription does not include Modern API ${shape.key} Price List access (HTTP 403).",
            )
            429 -> return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.RateLimited,
                "Provider rate limit reached (HTTP 429). Please wait before retrying.",
            )
            !in 200..299 -> return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.ServerError,
                "Modern API returned HTTP ${resp.statusCode} for ${shape.key} list.",
            )
        }
        val body = resp.body.trim()
        if (body.isEmpty()) {
            return DiamondShapeDownloadOutcome(shape, false, DiamondProviderErrorKind.MalformedResponse, "Empty ${shape.key} response from Modern API.")
        }
        if (looksLikeHtmlOrAuthError(body)) {
            return DiamondShapeDownloadOutcome(shape, false, DiamondProviderErrorKind.MalformedResponse, "Rejected HTML/auth error response for ${shape.key} list.")
        }
        // Parse as JSON first (documented Modern API schema), falling back to CSV only if non-JSON tabular
        val isJson = body.startsWith("[") || body.startsWith("{")
        val preview = if (isJson) {
            DiamondPriceListParser.inspectAndParseModernJson(
                rawJson = body,
                priceListId = "modern_${shape.key.lowercase(Locale.US)}",
                sourceLabel = "Modern API",
                importedAtUtc = importedAtUtc,
                explicitScale = PriceUnitScaleMode.FullDollars,
            )
        } else {
            DiamondPriceListParser.inspectAndParseCsv(
                rawText = body,
                priceListId = "modern_${shape.key.lowercase(Locale.US)}",
                sourceLabel = "Modern API",
                importedAtUtc = importedAtUtc,
                explicitScale = PriceUnitScaleMode.FullDollars,
            )
        }
        val shapeEntries = preview.entries.filter { it.benchmarkShape == shape }
        if (!preview.valid || shapeEntries.isEmpty()) {
            val detail = preview.errors.firstOrNull() ?: "No valid ${shape.key} pricing rows found in response."
            return DiamondShapeDownloadOutcome(shape, false, DiamondProviderErrorKind.InvalidPriceList, detail, preview = preview)
        }
        return DiamondShapeDownloadOutcome(
            shape = shape,
            success = true,
            errorKind = DiamondProviderErrorKind.None,
            message = "${shape.key}: ${shapeEntries.size} records validated (date: ${preview.publicationDate})",
            preview = preview.copy(entries = shapeEntries, recordCount = shapeEntries.size),
            rawChecksumSource = body,
            sourceFormat = if (isJson) "JSON" else "CSV",
        )
    }

    fun downloadLegacyShape(
        shape: DiamondBenchmarkShape,
        username: String,
        password: String,
        importedAtUtc: String,
        transport: DiamondHttpTransport = HttpsDiamondTransport,
    ): DiamondShapeDownloadOutcome {
        val u = username.trim()
        val p = password.trim()
        if (u.isEmpty() || p.isEmpty()) {
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.InvalidCredentials,
                "Enter both Legacy Username and Password.",
            )
        }
        val url = if (shape == DiamondBenchmarkShape.Round) LEGACY_ROUND_URL else LEGACY_PEAR_URL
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
            return DiamondShapeDownloadOutcome(shape, false, resp.errorKind, resp.errorMessage ?: resp.errorKind.label)
        }
        when (resp.statusCode) {
            401 -> return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.InvalidCredentials,
                "Legacy CSV authentication rejected (HTTP 401). Verify username and password.",
            )
            403 -> return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.UnauthorizedSubscription,
                "Legacy CSV access denied (HTTP 403). Verify active price-list subscription entitlement.",
            )
            429 -> return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.RateLimited,
                "Provider rate limit reached (HTTP 429). Please wait before retrying.",
            )
            !in 200..299 -> return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.ServerError,
                "Legacy CSV endpoint returned HTTP ${resp.statusCode} for ${shape.key} list.",
            )
        }
        val body = resp.body.trim()
        if (body.isEmpty()) {
            return DiamondShapeDownloadOutcome(shape, false, DiamondProviderErrorKind.MalformedResponse, "Empty response from Legacy CSV endpoint.")
        }
        val lower = body.take(400).lowercase(Locale.US)
        if (lower.contains("invalid") && (lower.contains("login") || lower.contains("password") || lower.contains("user"))) {
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.InvalidCredentials,
                "Legacy CSV endpoint rejected credentials.",
            )
        }
        if (lower.contains("not subscribed") || lower.contains("entitlement") || lower.contains("no permission") || lower.contains("unauthorized")) {
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.UnauthorizedSubscription,
                "Account lacks Legacy CSV price-list subscription entitlement.",
            )
        }
        if (looksLikeHtmlOrAuthError(body)) {
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.MalformedResponse,
                "Rejected HTML login/error page from Legacy CSV endpoint.",
            )
        }
        // Electronic Legacy CSV lists return full USD/ct; pass null explicitScale first to catch 100x anomalies safely
        val inspect = DiamondPriceListParser.inspectAndParseCsv(
            rawText = body,
            priceListId = "legacy_${shape.key.lowercase(Locale.US)}",
            sourceLabel = "Legacy CSV",
            importedAtUtc = importedAtUtc,
            explicitScale = null,
        )
        if (!inspect.valid) {
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.InvalidPriceList,
                inspect.errors.firstOrNull() ?: "Legacy CSV validation failed for ${shape.key}.",
                preview = inspect,
            )
        }
        if (inspect.needsUnitConfirmation) {
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.InvalidPriceList,
                "Legacy ${shape.key} response median price (${inspect.rawMedianPrice?.toPlainString()}) appears to be in hundreds rather than full USD/ct — blocked to prevent 100× pricing error.",
                preview = inspect,
            )
        }
        val shapeEntries = inspect.entries.filter { it.benchmarkShape == shape }
        if (shapeEntries.isEmpty()) {
            return DiamondShapeDownloadOutcome(
                shape, false, DiamondProviderErrorKind.InvalidPriceList,
                "Legacy CSV did not contain valid ${shape.key} rows.",
                preview = inspect,
            )
        }
        return DiamondShapeDownloadOutcome(
            shape = shape,
            success = true,
            errorKind = DiamondProviderErrorKind.None,
            message = "${shape.key}: ${shapeEntries.size} records validated (date: ${inspect.publicationDate})",
            preview = inspect.copy(entries = shapeEntries, recordCount = shapeEntries.size),
            rawChecksumSource = body,
            sourceFormat = "CSV",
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

    private fun classifyTransportFailure(
        resp: DiamondHttpResponse,
        provider: DiamondPriceProviderMode,
    ): DiamondConnectionTestResult? {
        if (resp.errorKind != DiamondProviderErrorKind.None) {
            return DiamondConnectionTestResult(false, provider, resp.errorKind, resp.errorMessage ?: resp.errorKind.label)
        }
        return when (resp.statusCode) {
            in 200..299 -> null
            401 -> DiamondConnectionTestResult(
                false, provider, DiamondProviderErrorKind.InvalidCredentials,
                "Authentication failed (HTTP 401). Verify your Client ID and Client Secret.",
            )
            403 -> DiamondConnectionTestResult(
                false, provider, DiamondProviderErrorKind.UnauthorizedSubscription,
                "Access denied (HTTP 403). Your account may not have API price-list entitlement.",
            )
            429 -> DiamondConnectionTestResult(
                false, provider, DiamondProviderErrorKind.RateLimited,
                "Too many requests (HTTP 429). Respect provider rate limits and retry later.",
            )
            else -> DiamondConnectionTestResult(
                false, provider, DiamondProviderErrorKind.ServerError,
                "Provider authentication endpoint returned HTTP ${resp.statusCode}.",
            )
        }
    }

    private fun looksLikeHtmlOrAuthError(body: String): Boolean {
        val head = body.take(400).lowercase(Locale.US)
        return listOf("<html", "<!doctype", "<form", "<head>", "access denied", "sign in").any { head.contains(it) }
    }

    private fun extractModernToken(rawBody: String, nowMs: Long): DiamondAuthToken? {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty() || looksLikeHtmlOrAuthError(trimmed)) return null
        // Pure Kotlin regex extraction (JVM-safe without Android org.json stubs)
        if (trimmed.startsWith("{")) {
            val tokenRegex = Regex(""""(?:access_token|token|id_token|jwt)"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
            val tok = tokenRegex.find(trimmed)?.groupValues?.get(1)?.trim()
            if (!tok.isNullOrBlank()) {
                val expSec = Regex(""""expires_in"\s*:\s*(\d+)""", RegexOption.IGNORE_CASE)
                    .find(trimmed)?.groupValues?.get(1)?.toLongOrNull()
                val ttlMs = if (expSec != null && expSec in 60L..172800L) expSec * 1000L else DEFAULT_TOKEN_TTL_MS
                return DiamondAuthToken(tok, nowMs, nowMs + ttlMs)
            }
            return null
        }
        // Some token endpoints return a plain JSON string `"eyJ..."`
        val unquoted = trimmed.removeSurrounding("\"").trim()
        if (unquoted.length >= 20 && !unquoted.contains(' ') && !unquoted.contains('<')) {
            return DiamondAuthToken(unquoted, nowMs, nowMs + DEFAULT_TOKEN_TTL_MS)
        }
        return null
    }
}
