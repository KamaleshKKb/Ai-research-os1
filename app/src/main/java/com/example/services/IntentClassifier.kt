package com.example.services

import com.example.ai.GeminiClient
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class IntentClassificationResult(
    val intent: String,
    val confidence: Float,
    val reason: String
)

class IntentClassifier(
    private val geminiClient: GeminiClient = GeminiClient()
) {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(IntentClassificationResult::class.java)

    companion object {
        val VALID_INTENTS = setOf(
            "greeting",
            "meta",
            "smalltalk",
            "followup",
            "research",
            "decision",
            "monitoring",
            "monitor_query",
            "alert_action"
        )
    }

    suspend fun classifyIntent(
        query: String,
        recentMessages: List<String>? = null
    ): IntentClassificationResult {
        val fallback = IntentClassificationResult(
            intent = "research",
            confidence = 0.5f,
            reason = "Defaulted to research due to classification ambiguity or network fallback."
        )

        if (query.isBlank()) {
            return IntentClassificationResult(
                intent = "greeting",
                confidence = 0.8f,
                reason = "Blank input."
            )
        }

        val contextBlock = if (!recentMessages.isNullOrEmpty()) {
            "\nRecent Conversation History:\n" + recentMessages.joinToString("\n") { "- $it" } + "\n"
        } else {
            ""
        }

        val prompt = """
            You are a strict intent classifier for an AI Research Operating System.
            Classify the user's latest query into EXACTLY ONE of the following valid intents:
            - greeting (e.g., standalone "hi", "hello", "hey", "assalamu alaikum", "kemon achen", "nomoshkar")
            - meta (e.g., asking about system capabilities, what can you do, who built you, version, model architecture)
            - smalltalk (e.g., pleasantries, jokes, "thank you", "nice work", personal chatter not asking for research)
            - followup (e.g., "tell me more about point 2", "can you clarify that", referencing preceding conversation turns)
            - research (e.g., inquiries about markets, technologies, evidence, facts, literature, data synthesis)
            - decision (e.g., formulating strategic trade-offs, making decisions, evaluating options, recording hypotheses)
            - monitoring (e.g., creating surveillance topics, setup alerts, scheduled checks, watch competitor/policy)
            - monitor_query (e.g., checking status of existing surveillance, asking what was monitored, asking what changed)
            - alert_action (e.g., dismiss alert, acknowledge notification, mark alert as read, act on detected drift)

            STRICT RULES:
            1. Substring Rule: The substring "hi" inside another word (such as "history", "this", "which", "machine", "shield") is NEVER a greeting. Only standalone greetings ("hi", "hello", etc.) qualify.
            2. Multilingual Rule: Full support for English, Bangla (বাংলা script), and Banglish (phonetic Bangla written in Latin script, e.g., "kemon acho", "notun kono khobor ache?", "market research koro").
            3. Fallback Rule: If uncertain, ambiguous, or the query could fall into multiple buckets, return:
               {"intent": "research", "confidence": 0.5, "reason": "Ambiguous or uncertain query defaulted to research."}

            Output Format:
            Return JSON ONLY. No markdown wrapping, no backticks.
            {"intent": "...", "confidence": 0.0-1.0, "reason": "..."}

            $contextBlock
            User Query: "${query.trim()}"
        """.trimIndent()

        val responseResult = geminiClient.generateText(prompt, model = "gemini-3.5-flash")
        val rawText = responseResult.getOrNull()?.trim() ?: return fallback

        return try {
            val cleaned = rawText
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val parsed = adapter.fromJson(cleaned)
            if (parsed != null && VALID_INTENTS.contains(parsed.intent)) {
                parsed.copy(confidence = parsed.confidence.coerceIn(0.0f, 1.0f))
            } else {
                fallback
            }
        } catch (e: Exception) {
            fallback
        }
    }
}
