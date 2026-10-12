package com.example.services

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

object AnalyticsTracker {
    private var analytics: FirebaseAnalytics? = null
    
    fun init(context: Context) {
        analytics = try {
            FirebaseAnalytics.getInstance(context)
        } catch (_: Throwable) {
            null
        }
    }
    
    fun logAppOpen() {
        analytics?.logEvent(FirebaseAnalytics.Event.APP_OPEN, null)
    }
    
    fun logResearchStarted(query: String) {
        val bundle = Bundle().apply {
            putString("query", query.take(50))
        }
        analytics?.logEvent("research_started", bundle)
    }
    
    fun logResearchCompleted() {
        analytics?.logEvent("research_completed", null)
    }
    
    fun logPremiumPurchase(method: String, amount: Int) {
        val bundle = Bundle().apply {
            putString("payment_method", method)
            putString("amount", amount.toString())
        }
        analytics?.logEvent("premium_purchased", bundle)
    }
    
    fun setUserProperty(isPremium: Boolean) {
        analytics?.setUserProperty("is_premium", isPremium.toString())
    }
}
