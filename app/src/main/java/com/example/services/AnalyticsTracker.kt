package com.example.services

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

object AnalyticsTracker {
    private var analytics: FirebaseAnalytics? = null
    
    fun init(context: Context) {
        analytics = try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAnalytics.getInstance(context)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }
    
    fun logAppOpen() {
        try {
            analytics?.logEvent(FirebaseAnalytics.Event.APP_OPEN, null)
        } catch (_: Throwable) {}
    }
    
    fun logResearchStarted(query: String) {
        try {
            val bundle = Bundle().apply {
                putString("query", query.take(50))
            }
            analytics?.logEvent("research_started", bundle)
        } catch (_: Throwable) {}
    }
    
    fun logResearchCompleted() {
        try {
            analytics?.logEvent("research_completed", null)
        } catch (_: Throwable) {}
    }
    
    fun logPremiumPurchase(method: String, amount: Int) {
        try {
            val bundle = Bundle().apply {
                putString("payment_method", method)
                putString("amount", amount.toString())
            }
            analytics?.logEvent("premium_purchased", bundle)
        } catch (_: Throwable) {}
    }
    
    fun setUserProperty(isPremium: Boolean) {
        try {
            analytics?.setUserProperty("is_premium", isPremium.toString())
        } catch (_: Throwable) {}
    }
}
