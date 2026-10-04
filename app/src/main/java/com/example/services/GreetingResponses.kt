package com.example.services

object GreetingResponses {

    fun replyFor(intent: IntentType): String {
        return when (intent) {
            IntentType.GREETING ->
                "হ্যালো! আমি AI Research OS। যেকোনো বিষয়ে রিসার্চ করতে বলুন — যেমন \"বাংলাদেশে AI education market কেমন?\"।"

            IntentType.META ->
                "আমি AI Research OS — Kamalesh Barman-এর তৈরি একটি AI রিসার্চ এবং ডিসিশন সাপোর্ট অ্যাসিস্ট্যান্ট। আমার কাজ হলো আপনার প্রশ্নের গভীর রিসার্চ করে evidence-সহ উত্তর দেওয়া, এবং আপনার আগের রিসার্চ মনে রাখা।"

            IntentType.SMALLTALK ->
                "ঠিক আছে! নতুন কিছু রিসার্চ করতে চাইলে জানান।"

            IntentType.FOLLOWUP ->
                "আগের উত্তরের কোন অংশটি আরও বিশদভাবে জানতে চান? নির্দিষ্ট করে বললে সাহায্য করতে পারব।"

            else ->
                "আমি শুনছি। আপনার প্রশ্নটি বলুন।"
        }
    }
}