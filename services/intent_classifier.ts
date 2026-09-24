/**
 * Intent Classification Service
 * 
 * Uses Gemini Flash to classify user queries into structured operational intents:
 * - greeting
 * - meta
 * - smalltalk
 * - followup
 * - research
 * - decision
 * - monitoring
 * - monitor_query
 * - alert_action
 */

export interface IntentClassificationResult {
  intent:
    | "greeting"
    | "meta"
    | "smalltalk"
    | "followup"
    | "research"
    | "decision"
    | "monitoring"
    | "monitor_query"
    | "alert_action";
  confidence: number;
  reason: string;
}

export interface MessageContext {
  role?: string;
  content?: string;
  text?: string;
}

/**
 * Classifies a user query into exactly one predefined intent using Gemini Flash.
 *
 * @param query - The user's input query or message text.
 * @param recentMessages - Optional preceding conversation context.
 * @returns Parsed IntentClassificationResult JSON object.
 */
export async function classifyIntent(
  query: string,
  recentMessages?: Array<MessageContext | string>
): Promise<IntentClassificationResult> {
  const fallbackResult: IntentClassificationResult = {
    intent: "research",
    confidence: 0.5,
    reason: "Fallback triggered due to classification uncertainty or missing response.",
  };

  if (!query || typeof query !== "string" || !query.trim()) {
    return {
      intent: "greeting",
      confidence: 0.8,
      reason: "Empty or whitespace-only query.",
    };
  }

  // Format context if provided
  let contextBlock = "";
  if (recentMessages && recentMessages.length > 0) {
    const formatted = recentMessages
      .map((msg, index) => {
        if (typeof msg === "string") return `Message ${index + 1}: ${msg}`;
        return `${msg.role || "User"}: ${msg.content || msg.text || ""}`;
      })
      .join("\n");
    contextBlock = `\nRecent Conversation History:\n${formatted}\n`;
  }

  const prompt = `You are a strict intent classifier for an AI Research Operating System.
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
3. Fallback Rule: If uncertain, ambiguous, or the query could fall into multiple buckets, default to:
   {"intent": "research", "confidence": 0.5, "reason": "Ambiguous or uncertain query defaulted to research."}

Output Format:
Return JSON ONLY. No markdown wrapping, no explanation outside JSON, no backticks.
JSON Schema:
{"intent": "greeting"|"meta"|"smalltalk"|"followup"|"research"|"decision"|"monitoring"|"monitor_query"|"alert_action", "confidence": 0.0-1.0, "reason": "concise explanation"}

${contextBlock}
User Query: "${query.trim()}"`;

  try {
    const apiKey = process.env.GEMINI_API_KEY || "";
    if (!apiKey) {
      return fallbackResult;
    }

    const response = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [{ parts: [{ text: prompt }] }],
          generationConfig: {
            temperature: 0.1,
            responseMimeType: "application/json",
          },
        }),
      }
    );

    if (!response.ok) {
      return fallbackResult;
    }

    const data = await response.json();
    const rawText = data?.candidates?.[0]?.content?.parts?.[0]?.text?.trim() || "";
    
    // Clean potential markdown blocks if present
    const cleanedJson = rawText.replace(/^```json\s*/i, "").replace(/```$/i, "").trim();
    const parsed = JSON.parse(cleanedJson);

    const validIntents = new Set([
      "greeting",
      "meta",
      "smalltalk",
      "followup",
      "research",
      "decision",
      "monitoring",
      "monitor_query",
      "alert_action",
    ]);

    if (parsed && typeof parsed.intent === "string" && validIntents.has(parsed.intent)) {
      return {
        intent: parsed.intent,
        confidence: typeof parsed.confidence === "number" ? Math.max(0.0, Math.min(1.0, parsed.confidence)) : 0.5,
        reason: typeof parsed.reason === "string" ? parsed.reason : "Classified by Gemini Flash",
      };
    }

    return fallbackResult;
  } catch {
    return fallbackResult;
  }
}
