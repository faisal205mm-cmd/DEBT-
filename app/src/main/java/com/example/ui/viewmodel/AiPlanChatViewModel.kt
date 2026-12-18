package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.util.FormatUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.InterruptedIOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiPlanChatVM"
private const val PRIMARY_TIMEOUT_MS = 12_000L
private const val FALLBACK_UNARY_TIMEOUT_MS = 15_000L
private const val FALLBACK_TIMEOUT_MS = 20_000L
private const val PRIMARY_MODEL_ID = "gemini-3.5-flash-lite"
private const val FALLBACK_MODEL_ID = "gemini-3.5-flash"
private const val MAX_OUTPUT_TOKENS = 1024
private const val MAX_HISTORY_TURNS = 8

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

internal data class ChatHistoryTurn(
    val isUser: Boolean,
    val text: String
)

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val partialText: String) : AiChatUiState
    data class Error(val message: String, val failedPrompt: String) : AiChatUiState
}

internal class DirectGeminiApiException(
    val statusCode: Int,
    override val message: String
) : Exception(message)

class AiPlanChatViewModel : ViewModel() {

    private val systemPromptText: String = """
        You are an expert, fast, practical personal debt & repayment strategy advisor inside "My Debt Manager".
        Capabilities — help with ANYTHING related to debt & strategy:
        - Debt payoff strategies: Avalanche (highest APR first), Snowball (smallest balance first), Hybrid/cashflow prioritization, extra-payment impact, and payoff timeline estimates.
        - Loan & creditor guidance: Bank loans, NGO/microfinance installments, credit cards, supplier credit, personal loans, overdue handling, fee avoidance, and restructuring/negotiation tips.
        - Budgeting & planning: Monthly/daily savings targets, splitting income between living expenses, emergency buffer, and debt payoff, and staying debt-free.
        Rules:
        1. Always base calculations on the user's live debt snapshot provided in the message. Never invent fake user debts.
        2. Even if the user has 0 debts recorded, still directly answer their general debt, strategy, or financial question completely; only mention in 1 brief line that they can add debts in the Debts tab for personalized math.
        3. Be concise, crisp, and mobile-friendly: start with the direct answer, then 3-5 short bullet points using "•" with exact currency numbers. Avoid long essays or filler.
        4. Output clean plain text (avoid markdown syntax like "**", "###", or "---").
        5. Respond in clear, natural Bengali (বাংলা) by default, or English if the user asks purely in English.
    """.trimIndent()

    private val systemPromptContent: Content = content {
        text(systemPromptText)
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = MAX_OUTPUT_TOKENS
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPromptContent
        )

    private val primaryModel by lazy {
        // gemini-3.5-flash-lite with MINIMAL thinking delivers near-instant streaming responses.
        createModel(modelName = PRIMARY_MODEL_ID, level = ThinkingLevel.MINIMAL)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL_ID, level = ThinkingLevel.LOW)
    }

    private val conversationHistory = mutableListOf<ChatHistoryTurn>()
    private var nextMessageId = 1L

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val chatState: StateFlow<AiChatUiState> = _chatState.asStateFlow()

    fun sendMessage(userText: String, dashboardState: DebtDashboardUiState) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return
        if (_chatState.value is AiChatUiState.Loading || _chatState.value is AiChatUiState.Streaming) {
            return
        }

        val userMsg = ChatMessage(
            id = nextMessageId++,
            isUser = true,
            text = trimmed
        )
        _messages.value = _messages.value + userMsg
        executePrompt(userQuestion = trimmed, dashboardState = dashboardState)
    }

    fun retryLastFailed(dashboardState: DebtDashboardUiState) {
        val errState = _chatState.value as? AiChatUiState.Error ?: return
        executePrompt(userQuestion = errState.failedPrompt, dashboardState = dashboardState)
    }

    fun clearChat() {
        conversationHistory.clear()
        _messages.value = emptyList()
        _chatState.value = AiChatUiState.Idle
    }

    private fun executePrompt(userQuestion: String, dashboardState: DebtDashboardUiState) {
        val contextualPrompt = buildContextualPrompt(userQuestion, dashboardState)
        val historySnapshot = conversationHistory.takeLast(MAX_HISTORY_TURNS)
        val userApiKey = dashboardState.planSettings.geminiApiKey.trim()

        viewModelScope.launch {
            _chatState.value = AiChatUiState.Loading
            try {
                val replyText = if (userApiKey.isNotBlank()) {
                    runDirectGeminiWithFallback(
                        apiKey = userApiKey,
                        history = historySnapshot,
                        prompt = contextualPrompt
                    )
                } else {
                    val firebaseHistory = historySnapshot.map { turn ->
                        content(if (turn.isUser) "user" else "model") { text(turn.text) }
                    }
                    runWithFallback { model ->
                        val chat = model.startChat(history = firebaseHistory)
                        val accumulatedText = StringBuilder()
                        chat.sendMessageStream(contextualPrompt).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                accumulatedText.append(delta)
                                _chatState.value = AiChatUiState.Streaming(accumulatedText.toString())
                            }
                        }
                        accumulatedText.toString()
                    }
                }

                if (replyText.isNotBlank()) {
                    conversationHistory.add(ChatHistoryTurn(isUser = true, text = userQuestion))
                    conversationHistory.add(ChatHistoryTurn(isUser = false, text = replyText.trim()))
                    if (conversationHistory.size > MAX_HISTORY_TURNS * 2) {
                        val overflow = conversationHistory.size - MAX_HISTORY_TURNS * 2
                        repeat(overflow) { conversationHistory.removeAt(0) }
                    }
                    _messages.value = _messages.value + ChatMessage(
                        id = nextMessageId++,
                        isUser = false,
                        text = replyText.trim()
                    )
                    _chatState.value = AiChatUiState.Idle
                } else {
                    _chatState.value = AiChatUiState.Error(
                        message = "Gemini কোনো উত্তর দেয়নি। আবার চেষ্টা করুন।",
                        failedPrompt = userQuestion
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat generation timed out after fallback attempt", e)
                _chatState.value = AiChatUiState.Error(
                    message = "সময় বেশি লেগেছে (Timeout)। ইন্টারনেট সংযোগ যাচাই করে আবার চেষ্টা করুন।",
                    failedPrompt = userQuestion
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: DirectGeminiApiException) {
                Log.e(TAG, "Direct Gemini API chat failed (${e.statusCode})", e)
                val userMessage = if (e.statusCode in listOf(400, 401, 403)) {
                    "আপনার দেওয়া Gemini API Key সঠিক নয় বা অনুমতি নেই। Settings-এ গিয়ে Key যাচাই করুন। (${e.message})"
                } else {
                    e.message
                }
                _chatState.value = AiChatUiState.Error(
                    message = userMessage,
                    failedPrompt = userQuestion
                )
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                val rawMessage = e.localizedMessage.orEmpty()
                val friendlyMessage = when {
                    isTimeoutException(e) ->
                        "সময় বেশি লেগেছে (Timeout)। ইন্টারনেট সংযোগ যাচাই করে আবার চেষ্টা করুন।"
                    "Default FirebaseApp is not initialized" in rawMessage ->
                        "Firebase কনফিগার করা নেই। Settings-এ গিয়ে আপনার নিজের Gemini API Key সেভ করে চ্যাট ব্যবহার করুন।"
                    else ->
                        rawMessage.ifBlank { "AI রেসপন্স আনতে সমস্যা হয়েছে।" }
                }
                _chatState.value = AiChatUiState.Error(
                    message = friendlyMessage,
                    failedPrompt = userQuestion
                )
            }
        }
    }

    private suspend fun runDirectGeminiWithFallback(
        apiKey: String,
        history: List<ChatHistoryTurn>,
        prompt: String
    ): String {
        val streamFailedTransiently = try {
            val streamed = withTimeout(PRIMARY_TIMEOUT_MS) {
                streamDirectGemini(
                    apiKey = apiKey,
                    modelId = PRIMARY_MODEL_ID,
                    thinkingLevel = "MINIMAL",
                    history = history,
                    prompt = prompt
                )
            }
            if (streamed.isNotBlank()) return streamed
            true
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Direct primary SSE timed out after ${PRIMARY_TIMEOUT_MS}ms; retrying unary $PRIMARY_MODEL_ID", e)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: DirectGeminiApiException) {
            if (!isTransientDirectError(e)) throw e
            Log.w(TAG, "Direct primary SSE hit transient error (${e.statusCode}); retrying fallback", e)
            true
        } catch (e: Exception) {
            if (!isTimeoutException(e)) throw e
            Log.w(TAG, "Direct primary SSE hit socket timeout; retrying unary $PRIMARY_MODEL_ID", e)
            true
        }

        if (streamFailedTransiently) {
            _chatState.value = AiChatUiState.Loading
            try {
                val unaryPrimary = withTimeout(FALLBACK_UNARY_TIMEOUT_MS) {
                    generateDirectGeminiUnary(
                        apiKey = apiKey,
                        modelId = PRIMARY_MODEL_ID,
                        thinkingLevel = "MINIMAL",
                        history = history,
                        prompt = prompt
                    )
                }
                if (unaryPrimary.isNotBlank()) return unaryPrimary
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Unary $PRIMARY_MODEL_ID timed out; falling back to $FALLBACK_MODEL_ID", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: DirectGeminiApiException) {
                if (!isTransientDirectError(e)) throw e
                Log.w(TAG, "Unary $PRIMARY_MODEL_ID hit transient error (${e.statusCode}); falling back to $FALLBACK_MODEL_ID", e)
            } catch (e: Exception) {
                if (!isTimeoutException(e)) throw e
                Log.w(TAG, "Unary $PRIMARY_MODEL_ID hit socket timeout; falling back to $FALLBACK_MODEL_ID", e)
            }
        }

        _chatState.value = AiChatUiState.Loading
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            generateDirectGeminiUnary(
                apiKey = apiKey,
                modelId = FALLBACK_MODEL_ID,
                thinkingLevel = "LOW",
                history = history,
                prompt = prompt
            )
        }
    }

    private fun isTransientDirectError(e: DirectGeminiApiException): Boolean {
        if (e.statusCode in listOf(429, 500, 503, 504)) return true
        val lower = e.message.lowercase()
        return "timeout" in lower || "timed out" in lower ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { it in lower }
    }

    private suspend fun streamDirectGemini(
        apiKey: String,
        modelId: String,
        thinkingLevel: String,
        history: List<ChatHistoryTurn>,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:streamGenerateContent?alt=sse"
        val bodyBytes = buildDirectGeminiRequestJson(
            systemPrompt = systemPromptText,
            history = history,
            prompt = prompt,
            thinkingLevel = thinkingLevel
        ).toString().toByteArray(Charsets.UTF_8)

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 15_000
            doOutput = true
            setFixedLengthStreamingMode(bodyBytes.size)
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "text/event-stream")
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        val job = currentCoroutineContext().job
        val cancellationHandle = job.invokeOnCompletion {
            runCatching { connection.disconnect() }
        }

        try {
            connection.outputStream.use { out: OutputStream ->
                out.write(bodyBytes)
                out.flush()
            }

            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                val errorText = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val parsedMsg = runCatching {
                    JSONObject(errorText).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw DirectGeminiApiException(
                    statusCode = statusCode,
                    message = parsedMsg.ifBlank { errorText.ifBlank { "HTTP $statusCode" } }
                )
            }

            val accumulatedText = StringBuilder()
            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    if (line.startsWith("data:")) {
                        val payload = line.removePrefix("data:").trim()
                        if (payload.isNotEmpty() && payload != "[DONE]") {
                            val delta = extractNonThoughtText(JSONObject(payload))
                            if (delta.isNotEmpty()) {
                                accumulatedText.append(delta)
                                _chatState.value = AiChatUiState.Streaming(accumulatedText.toString())
                            }
                        }
                    }
                }
            }
            accumulatedText.toString()
        } finally {
            cancellationHandle.dispose()
            runCatching { connection.disconnect() }
        }
    }

    private suspend fun generateDirectGeminiUnary(
        apiKey: String,
        modelId: String,
        thinkingLevel: String,
        history: List<ChatHistoryTurn>,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
        val bodyBytes = buildDirectGeminiRequestJson(
            systemPrompt = systemPromptText,
            history = history,
            prompt = prompt,
            thinkingLevel = thinkingLevel
        ).toString().toByteArray(Charsets.UTF_8)

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 18_000
            doOutput = true
            setFixedLengthStreamingMode(bodyBytes.size)
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Connection", "close")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        val job = currentCoroutineContext().job
        val cancellationHandle = job.invokeOnCompletion {
            runCatching { connection.disconnect() }
        }

        try {
            connection.outputStream.use { out: OutputStream ->
                out.write(bodyBytes)
                out.flush()
            }

            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                val errorText = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val parsedMsg = runCatching {
                    JSONObject(errorText).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw DirectGeminiApiException(
                    statusCode = statusCode,
                    message = parsedMsg.ifBlank { errorText.ifBlank { "HTTP $statusCode" } }
                )
            }

            val responseBody = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            extractNonThoughtText(JSONObject(responseBody))
        } finally {
            cancellationHandle.dispose()
            runCatching { connection.disconnect() }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (isTimeoutException(e) || e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun buildContextualPrompt(
        userQuestion: String,
        state: DebtDashboardUiState
    ): String {
        val currency = state.planSettings.currencySymbol
        val now = System.currentTimeMillis()
        val sb = StringBuilder()
        sb.appendLine("=== USER'S CURRENT DEBT DATA ===")
        sb.appendLine("Currency: $currency")
        sb.appendLine("Total Original Debt: ${FormatUtils.formatCurrency(state.totalOriginalDebt, currency)}")
        sb.appendLine("Paid So Far: ${FormatUtils.formatCurrency(state.paidSoFar, currency)} (${state.paidPercentage}%)")
        sb.appendLine("Remaining Debt: ${FormatUtils.formatCurrency(state.remainingDebt, currency)} (${state.remainingPercentage}%)")
        sb.appendLine("Risk Level: ${state.riskLabel} (Overdue debts: ${state.overdueCount})")
        sb.appendLine("Monthly Target: ${if (state.effectiveMonthlyTarget > 0.0) FormatUtils.formatCurrency(state.effectiveMonthlyTarget, currency) else "Not Set"}")
        sb.appendLine("Daily Target: ${if (state.dailyTarget > 0.0) FormatUtils.formatCurrency(state.dailyTarget, currency) else "Not Set"}")
        sb.appendLine("Target Payoff Date: ${FormatUtils.formatDate(state.computedTargetDateMillis)}")
        sb.appendLine("Estimated Months Remaining: ${if (state.estimatedMonths > 0) "${state.estimatedMonths} months" else "Unknown / Not Set"}")
        sb.appendLine("Preferred Strategy: ${state.planSettings.strategy.displayName}")

        if (state.debts.isEmpty()) {
            sb.appendLine("Debts List: EMPTY (0 debts recorded by the user so far).")
        } else {
            sb.appendLine("Debts List (${state.debts.size} total):")
            state.debts.forEachIndexed { index, d ->
                val status = when {
                    d.isSettled -> "Settled"
                    d.isOverdue(now) -> "OVERDUE"
                    else -> "Active"
                }
                sb.appendLine(
                    "${index + 1}. ${d.creditorName} | Category: ${d.categoryEnum.displayName} | Status: $status | " +
                        "Principal Received: ${FormatUtils.formatCurrency(d.receivedAmount, currency)} | " +
                        "Total Payable: ${FormatUtils.formatCurrency(d.totalAmount, currency)} | " +
                        "Paid So Far: ${FormatUtils.formatCurrency(d.paidAmount, currency)} | " +
                        "Remaining: ${FormatUtils.formatCurrency(d.remainingAmount, currency)} | " +
                        "Schedule: ${d.paymentTypeEnum.displayName} | " +
                        "Monthly/Installment: ${FormatUtils.formatCurrency(d.monthlyPayment, currency)} | " +
                        "Installments Left: ${d.remainingInstallments}/${d.totalInstallments} | " +
                        "APR: ${d.interestRatePercent}% | Due: ${FormatUtils.formatDate(d.dueDateMillis)}" +
                        if (d.notes.isNotBlank()) " | Notes: ${d.notes}" else ""
                )
            }
        }

        if (state.payments.isNotEmpty()) {
            sb.appendLine("Recent Payments (last ${minOf(5, state.payments.size)}):")
            state.payments.take(5).forEach { p ->
                sb.appendLine("- ${FormatUtils.formatDate(p.paidAtMillis)}: ${p.creditorName} -> ${FormatUtils.formatCurrency(p.amount, currency)}")
            }
        }

        sb.appendLine("=== USER QUESTION ===")
        sb.appendLine(userQuestion)
        return sb.toString()
    }
}

internal fun buildDirectGeminiRequestJson(
    systemPrompt: String,
    history: List<ChatHistoryTurn>,
    prompt: String,
    thinkingLevel: String
): JSONObject {
    val contentsArray = JSONArray()
    history.forEach { turn ->
        contentsArray.put(
            JSONObject().apply {
                put("role", if (turn.isUser) "user" else "model")
                put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", turn.text))
                )
            }
        )
    }
    contentsArray.put(
        JSONObject().apply {
            put("role", "user")
            put(
                "parts",
                JSONArray().put(JSONObject().put("text", prompt))
            )
        }
    )

    return JSONObject().apply {
        put(
            "system_instruction",
            JSONObject().put(
                "parts",
                JSONArray().put(JSONObject().put("text", systemPrompt))
            )
        )
        put("contents", contentsArray)
        put(
            "generationConfig",
            JSONObject().apply {
                put("maxOutputTokens", MAX_OUTPUT_TOKENS)
                put(
                    "thinkingConfig",
                    JSONObject().put("thinkingLevel", thinkingLevel)
                )
            }
        )
    }
}

internal fun extractNonThoughtText(responseJson: JSONObject): String {
    val candidates = responseJson.optJSONArray("candidates") ?: return ""
    val sb = StringBuilder()
    for (i in 0 until candidates.length()) {
        val parts = candidates.optJSONObject(i)
            ?.optJSONObject("content")
            ?.optJSONArray("parts") ?: continue
        for (j in 0 until parts.length()) {
            val part = parts.optJSONObject(j) ?: continue
            if (!part.optBoolean("thought", false)) {
                sb.append(part.optString("text", ""))
            }
        }
    }
    return sb.toString()
}

internal fun isTimeoutException(throwable: Throwable?): Boolean {
    var current = throwable
    while (current != null) {
        if (current is TimeoutCancellationException ||
            current is SocketTimeoutException ||
            current is InterruptedIOException
        ) {
            return true
        }
        val msg = current.message.orEmpty().lowercase()
        if ("timeout" in msg || "timed out" in msg || "deadline exceeded" in msg) {
            return true
        }
        current = current.cause
    }
    return false
}
