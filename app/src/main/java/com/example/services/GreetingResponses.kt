package com.example.services

import android.content.Context
import java.util.Locale

object GreetingResponses {

    /**
     * Returns the appropriate response for the given intent in the 
     * currently selected language.
     */
    fun replyFor(intent: IntentType, context: Context? = null): String {
        val isEnglish = isEnglishLanguage(context)
        
        return when (intent) {
            IntentType.GREETING -> if (isEnglish) {
                "Hello! I am AI Research OS. Ask me anything to research — for example: \"What is the AI education market in Bangladesh?\""
            } else {
                "হ্যালো! আমি AI Research OS। যেকোনো বিষয়ে রিসার্চ করতে বলুন — যেমন \"বাংলাদেশে AI education market কেমন?\"।"
            }

            IntentType.META -> if (isEnglish) {
                "I am AI Research OS — an AI Research and Decision Support Assistant created by Kamalesh Barman. My job is to deeply research your questions with evidence, remember your previous research, and help you make better decisions."
            } else {
                "আমি AI Research OS — Kamalesh Barman-এর তৈরি একটি AI রিসার্চ এবং ডিসিশন সাপোর্ট অ্যাসিস্ট্যান্ট। আমার কাজ হলো আপনার প্রশ্নের গভীর রিসার্চ করে evidence-সহ উত্তর দেওয়া, এবং আপনার আগের রিসার্চ মনে রাখা।"
            }

            IntentType.SMALLTALK -> if (isEnglish) {
                "Okay! Let me know if you want to research something new."
            } else {
                "ঠিক আছে! নতুন কিছু রিসার্চ করতে চাইলে জানান।"
            }

            IntentType.FOLLOWUP -> if (isEnglish) {
                "Which part of the previous answer would you like me to elaborate on? Please be specific so I can help better."
            } else {
                "আগের উত্তরের কোন অংশটি আরও বিশদভাবে জানতে চান? নির্দিষ্ট করে বললে সাহায্য করতে পারব।"
            }

            else -> if (isEnglish) {
                "I'm listening. Please ask your question."
            } else {
                "আমি শুনছি। আপনার প্রশ্নটি বলুন।"
            }
        }
    }

    /**
     * Determines if the user has chosen English as their language.
     */
    private fun isEnglishLanguage(context: Context?): Boolean {
        if (context == null) return false
        
        val lang = LanguageManager.getLanguage(context)
        return when (lang) {
            "en" -> true
            "bn" -> false
            "system" -> {
                val systemLang = Locale.getDefault().language
                systemLang != "bn"
            }
            else -> false
        }
    }
}
