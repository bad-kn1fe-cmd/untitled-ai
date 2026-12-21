package com.example.ai.debug

import com.example.platform.appLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Headers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

data class GeminiChunkLog(
    val chunkIndex: Int,
    val timestampMs: Long,
    val byteSize: Int,
    val textPiece: String,
    val totalCharsSoFar: Int,
    val finishReason: String? = null,
    val tokensSoFar: Int? = null,
    val rawSnippet: String = ""
)

data class GeminiDebugSession(
    val requestId: String,
    val model: String,
    val isStreaming: Boolean,
    val startTimeMs: Long,
    val providerType: String = "GEMINI",
    var endpointUrl: String = "",
    var requestPayloadJson: String = "",
    var rawResponsePreview: String = "",
    var estimatedPromptTokens: Int = 0,
    var firstTokenTimeMs: Long? = null,
    var tokensPerSecond: Double? = null,
    var endTimeMs: Long? = null,
    var httpStatusCode: Int? = null,
    var httpHeaders: Map<String, String> = emptyMap(),
    var responseStartTimeMs: Long? = null,
    var streamEndTimeMs: Long? = null,
    var connectionClosedTimeMs: Long? = null,
    var chunksCount: Int = 0,
    var totalCharsReceived: Int = 0,
    var promptTokens: Int? = null,
    var candidatesTokens: Int? = null,
    var totalTokens: Int? = null,
    var finishReason: String? = null,
    var usageMetadata: String? = null,
    var connectionStatus: String = "CONNECTING", // CONNECTING, RESPONSE_RECEIVED, STREAMING, STREAM_ENDED, COMPLETED, FAILED, TIMEOUT, CLOSED
    var error: String? = null,
    var isTimeout: Boolean = false,
    var emptyResponseReason: String? = null,
    var finalText: String = "",
    var finalTextLength: Int = 0,
    val chunks: MutableList<GeminiChunkLog> = mutableListOf(),
    val logLines: MutableList<String> = mutableListOf()
) {
    val ttfbMs: Long?
        get() = (firstTokenTimeMs ?: responseStartTimeMs)?.let { it - startTimeMs }

    fun toFormattedLog(): String {
        val sb = StringBuilder()
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
        sb.appendLine("==================================================")
        sb.appendLine("       AI API DIAGNOSTIC REPORT: $requestId")
        sb.appendLine("==================================================")
        sb.appendLine("Request ID:           $requestId")
        sb.appendLine("Provider:             $providerType")
        sb.appendLine("Model:                $model")
        if (endpointUrl.isNotBlank()) {
            sb.appendLine("Endpoint:             $endpointUrl")
        }
        sb.appendLine("Streaming (SSE):      ${if (isStreaming) "YES" else "NO"}")
        sb.appendLine("Start Time:           ${sdf.format(Date(startTimeMs))}")
        if (endTimeMs != null) {
            sb.appendLine("End Time:             ${sdf.format(Date(endTimeMs!!))} (Total: ${endTimeMs!! - startTimeMs} ms)")
        }
        if (ttfbMs != null) {
            sb.appendLine("Time to First Byte:   ${ttfbMs} ms")
        }
        if (tokensPerSecond != null) {
            sb.appendLine("Generation Speed:     ${String.format(Locale.US, "%.1f", tokensPerSecond)} tok/s")
        }
        sb.appendLine("Est. Prompt Tokens:   ~$estimatedPromptTokens")
        sb.appendLine("Connection Status:    $connectionStatus")
        sb.appendLine("HTTP Status Code:     ${httpStatusCode ?: "N/A"}")
        sb.appendLine("Chunks Received:      $chunksCount")
        sb.appendLine("Total Characters:     $totalCharsReceived")
        sb.appendLine("Finish Reason:        ${finishReason ?: "Not specified"}")
        if (usageMetadata != null) {
            sb.appendLine("Usage Metadata:       $usageMetadata")
        }
        if (promptTokens != null || candidatesTokens != null || totalTokens != null) {
            sb.appendLine("Tokens:               Prompt=${promptTokens ?: 0}, Candidates=${candidatesTokens ?: 0}, Total=${totalTokens ?: 0}")
        }
        if (isTimeout) {
            sb.appendLine("Timeout Encountered:  YES (Check socket or read timeout)")
        }
        if (emptyResponseReason != null) {
            sb.appendLine("Empty/No-Answer Reason: $emptyResponseReason")
        }
        if (error != null) {
            sb.appendLine("Error Details:        $error")
        }

        if (httpHeaders.isNotEmpty()) {
            sb.appendLine("\n--- HTTP Response Headers (Sanitized, No Secrets) ---")
            httpHeaders.forEach { (name, value) ->
                sb.appendLine("  $name: $value")
            }
        }

        sb.appendLine("\n--- Final Assembled Text (Length: $finalTextLength chars) ---")
        if (finalText.isEmpty()) {
            sb.appendLine("[NO TEXT RECEIVED / ПУСТОЙ ТЕКСТ]")
        } else {
            sb.appendLine(finalText)
        }

        sb.appendLine("\n--- Lifecycle Events Log ---")
        logLines.forEach { line ->
            sb.appendLine(line)
        }

        if (chunks.isNotEmpty()) {
            sb.appendLine("\n--- Streaming Chunks Breakdown (${chunks.size} chunks) ---")
            chunks.forEach { c ->
                val timeOffset = c.timestampMs - startTimeMs
                val finishStr = if (c.finishReason != null) " [FinishReason=${c.finishReason}]" else ""
                val tokenStr = if (c.tokensSoFar != null) " [Tokens=${c.tokensSoFar}]" else ""
                val preview = c.textPiece.replace("\n", "\\n")
                sb.appendLine("#${c.chunkIndex} (+${timeOffset}ms) Size=${c.byteSize}b, CumulChars=${c.totalCharsSoFar}$finishStr$tokenStr -> \"$preview\"")
            }
        }

        sb.appendLine("==================================================")
        sb.appendLine("           END OF DIAGNOSTIC REPORT")
        sb.appendLine("==================================================")
        return sb.toString()
    }
}

data class DevNetworkOverridesState(
    val forceDisableStreaming: Boolean = false,
    val overrideTimeoutSeconds: Int? = null,
    val simulatedErrorType: String? = null, // null, "HTTP_429", "HTTP_500", "TIMEOUT", "EMPTY_RESPONSE", "MOCK_OK"
    val mockResponseText: String = "[DEV MOCK] Тестовый ответ от оверрайда сети."
)

object DevTestOverrides {
    private val _state = MutableStateFlow(DevNetworkOverridesState())
    val state = _state.asStateFlow()

    fun update(transform: (DevNetworkOverridesState) -> DevNetworkOverridesState) {
        _state.value = transform(_state.value)
    }

    fun reset() {
        _state.value = DevNetworkOverridesState()
    }
}

object GeminiDebugLogger {
    private const val TAG = "GeminiDebug"
    private val counter = AtomicInteger(1)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    var isDebugModeGloballyEnabled: Boolean = false

    private val _sessions = MutableStateFlow<List<GeminiDebugSession>>(emptyList())
    val sessions = _sessions.asStateFlow()

    private val _activeSession = MutableStateFlow<GeminiDebugSession?>(null)
    val activeSession = _activeSession.asStateFlow()

    fun nextRequestId(prefix: String = "API"): String {
        val clean = prefix.uppercase(Locale.US).replace(Regex("[^A-Z0-9_-]"), "").ifBlank { "API" }
        return String.format(Locale.US, "%s-%03d", clean, counter.getAndIncrement())
    }

    fun estimateTokens(text: String): Int {
        if (text.isBlank()) return 0
        return (text.length / 3.5).toInt().coerceAtLeast(1)
    }

    private fun now(): String = timeFormat.format(Date())

    @Synchronized
    fun startSession(
        requestId: String,
        model: String,
        isStreaming: Boolean,
        providerType: String = "GEMINI",
        endpointUrl: String = "",
        requestPayloadJson: String = ""
    ): GeminiDebugSession {
        val estTokens = estimateTokens(requestPayloadJson)
        val session = GeminiDebugSession(
            requestId = requestId,
            model = model,
            isStreaming = isStreaming,
            startTimeMs = System.currentTimeMillis(),
            providerType = providerType,
            endpointUrl = sanitizeUrl(endpointUrl),
            requestPayloadJson = requestPayloadJson,
            estimatedPromptTokens = estTokens
        )
        val line = "[${now()}] [START] 1. Request started: ID=$requestId, Provider=$providerType, Model=$model, Streaming=$isStreaming, EstTokens=~$estTokens"
        session.logLines.add(line)
        appLog(TAG, "[$requestId] $line", false)
        com.example.util.AppLogCollector.log("DEBUG", "AI/$providerType", "Start $requestId model=$model stream=$isStreaming (~$estTokens tok)")

        _activeSession.value = session
        val currentList = _sessions.value.toMutableList()
        currentList.add(0, session)
        if (currentList.size > 25) {
            currentList.removeAt(currentList.lastIndex)
        }
        _sessions.value = currentList
        return session
    }

    @Synchronized
    fun recordResponseStart(
        requestId: String,
        statusCode: Int,
        headers: Headers
    ) {
        val session = findSession(requestId) ?: return
        val sanitized = sanitizeHeaders(headers)
        session.httpStatusCode = statusCode
        session.httpHeaders = sanitized
        session.responseStartTimeMs = System.currentTimeMillis()
        session.connectionStatus = "RESPONSE_RECEIVED"

        val ttfb = session.responseStartTimeMs!! - session.startTimeMs
        val line1 = "[${now()}] [HTTP_STATUS] 3. HTTP status code: $statusCode (TTFB: ${ttfb}ms)"
        val line2 = "[${now()}] [HTTP_HEADERS] 4. Headers: ${sanitized.entries.joinToString("; ") { "${it.key}=${it.value}" }}"
        val line3 = "[${now()}] [STREAM_START] 5. Beginning of receiving response stream"
        session.logLines.add(line1)
        session.logLines.add(line2)
        session.logLines.add(line3)
        appLog(TAG, "[$requestId] $line1", false)
        appLog(TAG, "[$requestId] $line2", false)
        appLog(TAG, "[$requestId] $line3", false)
        notifySessionUpdated(session)
    }

    @Synchronized
    fun recordChunk(
        requestId: String,
        chunkIndex: Int,
        byteSize: Int,
        textPiece: String,
        finishReason: String?,
        promptTokens: Int?,
        candidatesTokens: Int?,
        totalTokens: Int?,
        usageMetadataStr: String?,
        rawSnippet: String
    ) {
        val session = findSession(requestId) ?: return
        if (session.firstTokenTimeMs == null && textPiece.isNotEmpty()) {
            session.firstTokenTimeMs = System.currentTimeMillis()
        }
        session.chunksCount++
        session.totalCharsReceived += textPiece.length
        session.connectionStatus = "STREAMING"

        if (finishReason != null && finishReason.isNotBlank()) {
            session.finishReason = finishReason
        }
        if (usageMetadataStr != null) {
            session.usageMetadata = usageMetadataStr
        }
        if (promptTokens != null) session.promptTokens = promptTokens
        if (candidatesTokens != null) session.candidatesTokens = candidatesTokens
        if (totalTokens != null) session.totalTokens = totalTokens

        val chunkLog = GeminiChunkLog(
            chunkIndex = chunkIndex,
            timestampMs = System.currentTimeMillis(),
            byteSize = byteSize,
            textPiece = textPiece,
            totalCharsSoFar = session.totalCharsReceived,
            finishReason = finishReason,
            tokensSoFar = candidatesTokens ?: totalTokens,
            rawSnippet = rawSnippet
        )
        session.chunks.add(chunkLog)

        val cleanPreview = textPiece.replace("\n", "\\n")
        val finishInfo = if (!finishReason.isNullOrBlank()) ", finishReason=$finishReason" else ""
        val tokenInfo = if (totalTokens != null) ", totalTokens=$totalTokens" else ""
        val line = "[${now()}] [CHUNK #$chunkIndex] 6,7,8,9. Chunk size: $byteSize bytes, piece: \"$cleanPreview\", cumulChars: ${session.totalCharsReceived}$tokenInfo$finishInfo"
        session.logLines.add(line)
        appLog(TAG, "[$requestId] $line", false)
        notifySessionUpdated(session)
    }

    @Synchronized
    fun recordStreamEnd(requestId: String) {
        val session = findSession(requestId) ?: return
        session.streamEndTimeMs = System.currentTimeMillis()
        if (session.connectionStatus == "STREAMING" || session.connectionStatus == "RESPONSE_RECEIVED") {
            session.connectionStatus = "STREAM_ENDED"
        }
        val line = "[${now()}] [STREAM_END] 12. Streaming finished normally. Total chunks: ${session.chunksCount}, Total chars: ${session.totalCharsReceived}"
        session.logLines.add(line)
        appLog(TAG, "[$requestId] $line", false)
        notifySessionUpdated(session)
    }

    @Synchronized
    fun recordConnectionClosed(requestId: String) {
        val session = findSession(requestId) ?: return
        session.connectionClosedTimeMs = System.currentTimeMillis()
        val line = "[${now()}] [HTTP_CLOSE] 13. HTTP connection closed"
        session.logLines.add(line)
        appLog(TAG, "[$requestId] $line", false)
        notifySessionUpdated(session)
    }

    @Synchronized
    fun recordRawResponse(requestId: String, rawBody: String, promptTokens: Int? = null, completionTokens: Int? = null, totalTokens: Int? = null, finishReason: String? = null) {
        val session = findSession(requestId) ?: return
        session.rawResponsePreview = rawBody.take(4000)
        if (promptTokens != null) session.promptTokens = promptTokens
        if (completionTokens != null) session.candidatesTokens = completionTokens
        if (totalTokens != null) session.totalTokens = totalTokens
        if (!finishReason.isNullOrBlank()) session.finishReason = finishReason
        notifySessionUpdated(session)
    }

    @Synchronized
    fun recordSuccess(requestId: String, finalText: String) {
        val session = findSession(requestId) ?: return
        val nowMs = System.currentTimeMillis()
        session.endTimeMs = nowMs
        if (session.firstTokenTimeMs == null) {
            session.firstTokenTimeMs = session.responseStartTimeMs ?: nowMs
        }
        session.finalText = finalText
        session.finalTextLength = finalText.length
        session.connectionStatus = "COMPLETED"

        val outTokens = session.candidatesTokens ?: estimateTokens(finalText)
        val genDurationMs = (nowMs - (session.firstTokenTimeMs ?: session.startTimeMs)).coerceAtLeast(100L)
        if (outTokens > 0) {
            session.tokensPerSecond = outTokens / (genDurationMs / 1000.0)
        }

        val duration = nowMs - session.startTimeMs
        val tpsStr = session.tokensPerSecond?.let { String.format(Locale.US, ", %.1f tok/s", it) } ?: ""
        val line = "[${now()}] [SUCCESS] 16. Final assembled text received (length: ${finalText.length} chars, total time: ${duration}ms$tpsStr)"
        session.logLines.add(line)
        appLog(TAG, "[$requestId] $line", false)
        com.example.util.AppLogCollector.log("INFO", "AI/${session.providerType}", "OK $requestId HTTP=${session.httpStatusCode ?: 200} TTFB=${session.ttfbMs ?: duration}ms total=${duration}ms$tpsStr")
        notifySessionUpdated(session)
    }

    @Synchronized
    fun recordFailure(
        requestId: String,
        errorMsg: String,
        isTimeout: Boolean,
        emptyReason: String?,
        exception: Throwable?
    ) {
        val session = findSession(requestId) ?: return
        session.endTimeMs = System.currentTimeMillis()
        session.error = errorMsg
        session.isTimeout = isTimeout
        session.emptyResponseReason = emptyReason
        session.connectionStatus = if (isTimeout) "TIMEOUT" else "FAILED"

        val excClass = exception?.javaClass?.simpleName ?: "None"
        val line1 = "[${now()}] [ERROR] 14. Exception: $excClass - $errorMsg"
        session.logLines.add(line1)
        appLog(TAG, "[$requestId] $line1 (${exception?.message ?: ""})", true)
        com.example.util.AppLogCollector.logError("AI/${session.providerType}", "FAIL $requestId HTTP=${session.httpStatusCode ?: "-"} $errorMsg", exception)

        if (isTimeout) {
            val lineTimeout = "[${now()}] [TIMEOUT] 15. Request timed out while waiting for response / chunks"
            session.logLines.add(lineTimeout)
            appLog(TAG, "[$requestId] $lineTimeout", true)
        }

        if (emptyReason != null) {
            val lineReason = "[${now()}] [EMPTY_DECISION] 17. Reason app decided empty response: $emptyReason"
            session.logLines.add(lineReason)
            appLog(TAG, "[$requestId] $lineReason", true)
        }

        notifySessionUpdated(session)
    }

    @Synchronized
    fun logEvent(requestId: String, eventName: String, details: String) {
        val session = findSession(requestId) ?: return
        val line = "[${now()}] [$eventName] $details"
        session.logLines.add(line)
        appLog(TAG, "[$requestId] $line", false)
        notifySessionUpdated(session)
    }

    private fun findSession(requestId: String): GeminiDebugSession? {
        return _sessions.value.find { it.requestId == requestId }
    }

    private fun notifySessionUpdated(session: GeminiDebugSession) {
        if (_activeSession.value?.requestId == session.requestId) {
            _activeSession.value = session.copy(
                chunks = ArrayList(session.chunks),
                logLines = ArrayList(session.logLines)
            )
        }
        val current = _sessions.value.toMutableList()
        val index = current.indexOfFirst { it.requestId == session.requestId }
        if (index >= 0) {
            current[index] = session.copy(
                chunks = ArrayList(session.chunks),
                logLines = ArrayList(session.logLines)
            )
            _sessions.value = current
        }
    }

    fun sanitizeHeaders(headers: Headers): Map<String, String> {
        val sanitized = mutableMapOf<String, String>()
        for (i in 0 until headers.size) {
            val name = headers.name(i)
            val lower = name.lowercase(Locale.ROOT)
            if (lower.contains("key") ||
                lower.contains("auth") ||
                lower.contains("token") ||
                lower.contains("secret") ||
                lower.contains("cookie") ||
                lower.contains("credential")
            ) {
                sanitized[name] = "[REDACTED]"
            } else {
                sanitized[name] = headers.value(i)
            }
        }
        return sanitized
    }

    fun sanitizeUrl(url: String): String {
        return url.replace(Regex("key=[^&]+", RegexOption.IGNORE_CASE), "key=[REDACTED]")
    }

    fun clearHistory() {
        _sessions.value = emptyList()
        _activeSession.value = null
    }
}
