package com.example.services

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Intent Classifier for AI Research OS
 *
 * এই ফাইলটি ব্যবহারকারীর লেখা প্রশ্নটি পড়ে বোঝে সেটি greeting, research,
 * monitoring, নাকি অন্য কিছু। এর ভিত্তিতে অ্যাপ সিদ্ধান্ত নেয় যে
 * রিসার্চ পাইপলাইন চালাবে, নাকি সাধারণ উত্তর দেবে।
 */

enum class IntentType {
    GREETING,
    META,
    SMALLTALK,
    FOLLOWUP,
    RESEARCH,
    DECISION,
    MONITORING,
    MONITOR_QUERY,
    ALERT_ACTION
}

data class IntentResult(
    val intent: IntentType,
    val confidence: Double,
    val reason: String
)

object IntentClassifier {

    // পূর্ণ শব্দ হিসেবেই মেলানো হবে, substring হিসেবে নয়।
    // উদাহরণ: "hi" মিলবে, কিন্তু "history" বা "this" মিলবে না।
    private val greetingWords = setOf(
        // English greetings
        "hi", "hii", "hiii", "hiiii", "hello", "helo", "helloo",
        "hey", "heyy", "heyyy", "yo", "sup", "wassup",
        
        // Arabic/Islamic greetings
        "salam", "salaam", "assalamu alaikum", "assalamualaikum",
        "asalamualaikum", "walaikum assalam",
        
        // Bangla greetings
        "হ্যালো", "হাই", "সালাম", "আসসালামু আলাইকুম",
        "নমস্কার", "নমস्कার", "প্রণাম",
        "সুপ্রভাত", "শুভ সকাল", "শুভ সন্ধ্যা", "শুভ রাত্রি",
        
        // Hindi/Sanskrit greetings
        "namaste", "namaskar", "namaskaram", "pranam",
        
        // Time-of-day greetings (single word)
        "morning", "afternoon", "evening", "night"
    )

    private val multiWordGreetings = listOf(
        // English multi-word
        "good morning", "good afternoon", "good evening", "good night",
        "good day", "how are you", "how do you do", "how are you doing",
        "how's it going", "hows it going", "how is it going",
        "nice to meet you", "long time no see", "what's up", "whats up",
        "how have you been",
        
        // Bangla multi-word
        "শুভ সকাল", "শুভ সন্ধ্যা", "শুভ রাত্রি", "শুভ দিন",
        "কেমন আছো", "কেমন আছেন", "কেমন আছ", "কেমন চলছে",
        "কি খবর", "কী খবর", "কিছু খবর", "কোথায় আছো",
        "অনেক দিন পর দেখা", "ভালো আছো",
        
        // Banglish multi-word
        "kemon acho", "kemon achen", "kemon achho", "kemon aso",
        "ki khobor", "ki obostha", "ki koro", "kothay acho"
    )

    private val smalltalkWords = setOf(
        // English acknowledgments
        "thanks", "thank", "thnx", "thx", "ty", "tysm",
        "ok", "okay", "k", "kk", "alright", "fine",
        "got", "gotcha", "understood", "noted",
        "cool", "nice", "great", "awesome", "sure",
        "yep", "yeah", "yes", "ya", "no", "nope", "nah",
        "bye", "goodbye", "cya", "farewell",
        
        // Bangla acknowledgments
        "ধন্যবাদ", "ওকে", "ঠিক আছে", "আচ্ছা", "বুঝেছি",
        "হুম", "হ্যাঁ", "হা", "না", "নাহ",
        "বিদায়", "ভালো", "দারুণ", "চমৎকার", "মনে হলো",
        "একদম ঠিক", "বুঝলাম", "পেয়েছি",
        
        // Banglish
        "dhanyabad", "dhonnobad", "thik ache", "thik acce",
        "bujhlam", "bujhte parlam", "hae", "haan"
    )

    private val multiWordSmalltalk = listOf(
        // English multi-word
        "thank you", "thank you so much", "thanks a lot",
        "thank you very much", "thanks a ton", "many thanks",
        "you are welcome", "you're welcome", "no problem",
        "no worries", "my pleasure", "not at all",
        "see you later", "see you soon", "see you tomorrow",
        "take care", "have a nice day", "have a good day",
        "see ya", "talk to you later", "catch you later",
        "good bye", "all the best", "best of luck",
        
        // Bangla multi-word
        "অনেক ধন্যবাদ", "আবার দেখা হবে", "ভালো থাকবেন",
        "ভালো থেকো", "দেখা হবে", "শুভেচ্ছা",
        "শুভ কামনা", "আল্লাহ হাফেজ", "খোদা হাফেজ",
        "আমি বুঝেছি", "বুঝতে পারলাম", "ঠিক আছে ভাই",
        
        // Banglish multi-word
        "onek dhonnobad", "abar dekha hobe", "bhalo theko",
        "bhalo thakben", "allah hafez", "khoda hafez"
    )

    private val metaPhrases = listOf(
        // English - who made you
        "who made you", "who created you", "who built you",
        "who developed you", "who designed you",
        "who is your developer", "who is your creator",
        "who is your maker", "who is your owner",
        "who is behind you", "who programmed you",
        
        // English - your name
        "what is your name", "your name", "whats your name",
        "what's your name", "what are you called",
        
        // English - what are you
        "what are you", "what model are you", "which model are you",
        "what ai are you", "are you an ai", "are you human",
        "where are you from", "how old are you",
        "what can you do", "what do you do",
        "tell me about yourself", "introduce yourself",
        
        // Bangla
        "তুমি কে", "তোমার নাম কি", "তোমার নাম কী",
        "তোমাকে কে বানিয়েছে", "তোমাকে কে তৈরি করেছে",
        "তোমার নির্মাতা কে", "কে তোমাকে বানিয়েছে",
        "তুমি কি", "তুমি কেমন", "তুমি কি এআই",
        "তোমার ডেভেলপার কে", "তোমার মালিক কে",
        "তুমি কে তৈরি করেছ", "তোমার পরিচয় দাও",
        "তোমার সম্পর্কে বলো", "তুমি কি মানুষের মতো",
        
        // Banglish
        "tomake ke baniyeche", "tomar nam ki", "tumi ke",
        "tomar namta ki", "tomar developer ke",
        "tomar creator ke", "tumi ki ai", "tumi ki manush",
        "tomar somporke bolo", "nijer porichoy dao"
    )

    private val capabilityQuestions = listOf(
        // English - capability queries
        "can you hack", "can you hack know", "can you hack now",
        "can you code", "can you write code", "can you program",
        "can you speak", "can you talk", "can you understand",
        "can you help", "can you remember", "can you forget",
        "can you translate", "can you search", "can you browse",
        "can you feel", "can you think", "can you lie",
        "can you lie to me", "can you be wrong", "can you make mistakes",
        "are you human", "are you real", "are you alive", "are you a bot",
        "are you an ai", "are you safe", "are you free",
        "what can you do", "what can you not do",
        "what are your limitations", "what are your capabilities",
        "how do you work", "how do you function", "how were you made",
        
        // Bangla
        "তুমি কি হ্যাক করতে পারো", "তুমি কি কোড লিখতে পারো",
        "তুমি কি বাংলা বলতে পারো", "তুমি কি কথা বলতে পারো",
        "তুমি কি মনে রাখতে পারো", "তুমি কি ভুল করতে পারো",
        "তুমি কি মিথ্যা বলতে পারো", "তুমি কি সাহায্য করতে পারো",
        "তুমি কি মানুষ", "তুমি কি এআই", "তুমি কি জীবিত",
        "তুমি কি করতে পারো", "তোমার কী কী সীমাবদ্ধতা আছে",
        
        // Banglish
        "tumi ki hack korte paro", "tumi ki code likhte paro",
        "tumi ki bangla bolte paro", "tumi ki kotha bolte paro",
        "tumi ki sahajjo korte paro", "tumi ki manush",
        "tumi ki ai", "tumi ki korte paro"
    )

    // সাধারণ প্রশ্ন যা সরাসরি উত্তর পাওয়া উচিত, রিসার্চ লাগবে না
    private val commonQueries = listOf(
        // Time
        "what time is it", "what is the time", "whats the time",
        "what's the time", "current time", "tell me the time",
        "ekhon somoy koto", "ekhon koto baje", "somoy koto",
        "এখন সময় কত", "এখন কতটা বাজে", "সময় কত", "এখন কয়টা বাজে",
        
        // Date
        "what is today's date", "what is the date today",
        "todays date", "today's date", "what date is it",
        "aj ki tarikh", "aj koto tarikh", "ajker tarikh",
        "আজকের তারিখ", "আজ কি তারিখ", "আজ কত তারিখ",
        
        // Day
        "what day is it", "what day is today", "which day is today",
        "aj ki bar", "aj kon bar", "ajker bar",
        "আজ কি বার", "আজ কোন বার", "আজকের বার",
        
        // Weather (common in small talk)
        "what is the weather", "how is the weather",
        "weather kemon", "weather kemon ache",
        "আবহাওয়া কেমন", "আজকের আবহাওয়া",

        // Single-word common queries (English)
        "time", "date", "day", "weather", "today", "tomorrow", "yesterday",

        // Single-word common queries (Bangla)
        "সময়", "তারিখ", "বার", "আবহাওয়া", "আজ", "কাল", "আগামীকাল", "গতকাল",

        // Single-word common queries (Banglish)
        "somoy", "tarikh", "bar", "abohawa", "aj", "kal", "agami kal", "goto kal"
    )

    /**
     * মূল ফাংশন। প্রশ্ন পড়ে intent ফিরিয়ে দেয়।
     * প্রক্রিয়া:
     *   ১. প্রথমে দ্রুত regex/keyword দিয়ে obvious কেস ধরবে।
     *   ২. না মিললে ডিফল্টভাবে RESEARCH ধরে নেবে।
     *
     * (আপাতত LLM কল বাদ দেওয়া হয়েছে যাতে MVP-তে দ্রুত ও সস্তা হয়।
     *  ভবিষ্যতে চাইলে এখানে Gemini API কল যোগ করা যাবে।)
     */
    fun classify(query: String): IntentResult {
        val trimmed = query.trim()
        val lower = trimmed.lowercase()

        // ১. খালি প্রশ্ন
        if (trimmed.isEmpty()) {
            return IntentResult(
                intent = IntentType.GREETING,
                confidence = 0.5,
                reason = "Empty input"
            )
        }

        // ২. পূর্ণ শব্দ মেলানো — "hi" মিলবে, "history" মিলবে না
        val words = lower
            .replace(Regex("[.,!?;:]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .toSet()

        // ─── ১. Multi-word greeting চেক (সবচেয়ে আগে) ───
        for (phrase in multiWordGreetings) {
            if (lower.contains(phrase)) {
                return IntentResult(
                    intent = IntentType.GREETING,
                    confidence = 0.95,
                    reason = "Multi-word greeting: $phrase"
                )
            }
        }

        // ─── ২. Multi-word smalltalk চেক ───
        for (phrase in multiWordSmalltalk) {
            if (lower.contains(phrase)) {
                return IntentResult(
                    intent = IntentType.SMALLTALK,
                    confidence = 0.9,
                    reason = "Multi-word smalltalk: $phrase"
                )
            }
        }

        // ─── ৩. Single-word greeting চেক ───
        if (words.any { it in greetingWords }) {
            return IntentResult(
                intent = IntentType.GREETING,
                confidence = 0.95,
                reason = "Exact greeting word match"
            )
        }

        // ─── ৪. Single-word smalltalk চেক ───
        if (words.any { it in smalltalkWords }) {
            return IntentResult(
                intent = IntentType.SMALLTALK,
                confidence = 0.9,
                reason = "Smalltalk word match"
            )
        }

        // ─── ৫. Common queries চেক (সময়, তারিখ, আবহাওয়া) ───
        for (phrase in commonQueries) {
            if (phrase.contains(" ") && lower.contains(phrase)) {
                return IntentResult(
                    intent = IntentType.SMALLTALK,
                    confidence = 0.9,
                    reason = "Common query: $phrase"
                )
            }
        }

        // ৫খ. Single-word common queries (exact match only)
        for (phrase in commonQueries) {
            if (!phrase.contains(" ") && lower == phrase) {
                return IntentResult(
                    intent = IntentType.SMALLTALK,
                    confidence = 0.85,
                    reason = "Single-word common query: $phrase"
                )
            }
        }

        // ৪. meta (who made you ইত্যাদি) — বাক্যাংশ হিসেবে মেলানো
        for (phrase in metaPhrases) {
            if (lower.contains(phrase)) {
                return IntentResult(
                    intent = IntentType.META,
                    confidence = 0.9,
                    reason = "Meta phrase match: $phrase"
                )
            }
        }

        // Capability questions - এগুলো Meta হিসেবেই treat করা হবে
        for (phrase in capabilityQuestions) {
            if (lower.contains(phrase)) {
                return IntentResult(
                    intent = IntentType.META,
                    confidence = 0.9,
                    reason = "Capability question: $phrase"
                )
            }
        }

        // ৫. followup (explain more, why, আরও বলো)
        val followupPhrases = listOf(
            "explain more", "tell me more", "go on", "continue",
            "why", "how so", "elaborate", "আরও বলো", "বুঝিয়ে বলো"
        )
        for (phrase in followupPhrases) {
            if (lower == phrase || lower.startsWith("$phrase ") || lower.endsWith(" $phrase")) {
                return IntentResult(
                    intent = IntentType.FOLLOWUP,
                    confidence = 0.8,
                    reason = "Followup phrase match: $phrase"
                )
            }
        }

        // ৬. monitoring (monitor করো, track করো)
        val monitoringPhrases = listOf(
            "monitor ", "track ", "watch ", "keep an eye on",
            "মনিটর করো", "নজরে রাখো"
        )
        for (phrase in monitoringPhrases) {
            if (lower.startsWith(phrase) || lower.contains(" $phrase")) {
                return IntentResult(
                    intent = IntentType.MONITORING,
                    confidence = 0.85,
                    reason = "Monitoring phrase match: $phrase"
                )
            }
        }

        // ৭. decision (should I, is it worth)
        val decisionPhrases = listOf(
            "should i", "is it worth", "which is better",
            "which should", "what should i", "recommend",
            "আমি কি করব", "কোনটা ভালো"
        )
        for (phrase in decisionPhrases) {
            if (lower.startsWith(phrase) || lower.contains(phrase)) {
                return IntentResult(
                    intent = IntentType.DECISION,
                    confidence = 0.8,
                    reason = "Decision phrase match: $phrase"
                )
            }
        }

        // Single-word common queries - only if the whole query is just that word
        for (phrase in commonQueries) {
            if (lower == phrase || lower.trim() == phrase) {
                return IntentResult(
                    intent = IntentType.SMALLTALK,
                    confidence = 0.85,
                    reason = "Single-word common query: $phrase"
                )
            }
        }

        // ৮. default → RESEARCH
        return IntentResult(
            intent = IntentType.RESEARCH,
            confidence = 0.6,
            reason = "Default fallback to research"
        )
    }
}