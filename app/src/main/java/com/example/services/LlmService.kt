package com.example.services

import android.util.Log
import com.example.AppConfig
import com.example.ai.GeminiClient
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ChatMessage(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>
)

@JsonClass(generateAdapter = true)
data class ChatChoice(
    val message: ChatMessage?
)

@JsonClass(generateAdapter = true)
data class ChatCompletionResponse(
    val choices: List<ChatChoice>?
)

object LlmService {
    private const val TAG = "LlmService"
    private const val FALLBACK_ERROR_MESSAGE = "All AI services are currently unavailable. Please try again later."

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(AppConfig.LLM_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(AppConfig.LLM_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(AppConfig.LLM_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    private val requestAdapter by lazy { moshi.adapter(ChatCompletionRequest::class.java) }
    private val responseAdapter by lazy { moshi.adapter(ChatCompletionResponse::class.java) }
    private val geminiClient by lazy { GeminiClient() }

    suspend fun callLlm(prompt: String): String = withContext(Dispatchers.IO) {
        val providers = buildProviderPriorityList()

        for (provider in providers) {
            try {
                val responseText = withTimeout(AppConfig.LLM_TIMEOUT_SECONDS * 1000L) {
                    when (provider) {
                        "GEMINI" -> callGemini(prompt)
                        "DEEPSEEK" -> callDeepSeek(prompt)
                        "OPENAI" -> callOpenAi(prompt)
                        else -> null
                    }
                }
                if (!responseText.isNullOrBlank()) {
                    Log.d(TAG, "Used LLM provider: $provider")
                    return@withContext responseText
                }
            } catch (e: Exception) {
                Log.d(TAG, "Provider $provider failed: ${e.message}")
            }
        }

        Log.d(TAG, "All LLM providers failed. Returning fallback message.")
        FALLBACK_ERROR_MESSAGE
    }

    internal fun buildProviderPriorityList(): List<String> {
        val ordered = mutableListOf<String>()
        val primary = AppConfig.PRIMARY_PROVIDER.uppercase().trim()
        if (primary in listOf("GEMINI", "DEEPSEEK", "OPENAI")) {
            ordered.add(primary)
        }

        val candidates = listOf("GEMINI", "DEEPSEEK", "OPENAI")
        for (candidate in candidates) {
            if (candidate !in ordered && isProviderConfigured(candidate)) {
                ordered.add(candidate)
            }
        }
        return ordered
    }

    private fun isProviderConfigured(provider: String): Boolean {
        return when (provider) {
            "GEMINI" -> {
                val key = try {
                    com.example.BuildConfig.GEMINI_API_KEY
                } catch (_: Throwable) {
                    ""
                }
                key.isNotBlank() && key != "MY_GEMINI_API_KEY"
            }
            "DEEPSEEK" -> AppConfig.DEEPSEEK_API_KEY.isNotBlank()
            "OPENAI" -> AppConfig.OPENAI_API_KEY.isNotBlank()
            else -> false
        }
    }

    private suspend fun callGemini(prompt: String): String? {
        val result = geminiClient.generateText(prompt, model = AppConfig.GEMINI_MODEL)
        return result.getOrThrow()
    }

    private fun callDeepSeek(prompt: String): String? {
        if (AppConfig.DEEPSEEK_API_KEY.isBlank()) {
            throw IllegalStateException("DeepSeek API key is empty")
        }
        return callOpenAiCompatible(
            url = "https://api.deepseek.com/v1/chat/completions",
            apiKey = AppConfig.DEEPSEEK_API_KEY,
            model = AppConfig.DEEPSEEK_MODEL,
            prompt = prompt
        )
    }

    private fun callOpenAi(prompt: String): String? {
        if (AppConfig.OPENAI_API_KEY.isBlank()) {
            throw IllegalStateException("OpenAI API key is empty")
        }
        return callOpenAiCompatible(
            url = "https://api.openai.com/v1/chat/completions",
            apiKey = AppConfig.OPENAI_API_KEY,
            model = AppConfig.OPENAI_MODEL,
            prompt = prompt
        )
    }

    private fun callOpenAiCompatible(
        url: String,
        apiKey: String,
        model: String,
        prompt: String
    ): String? {
        val requestPayload = ChatCompletionRequest(
            model = model,
            messages = listOf(ChatMessage(role = "user", content = prompt))
        )
        val jsonBody = requestAdapter.toJson(requestPayload)
        val body = jsonBody.toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val responseBody = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                throw Exception("HTTP ${response.code}: $responseBody")
            }
            val parsed = responseAdapter.fromJson(responseBody)
            val content = parsed?.choices?.firstOrNull()?.message?.content
            if (!content.isNullOrBlank()) {
                return content
            } else {
                throw Exception("Empty response content")
            }
        }
    }
}
