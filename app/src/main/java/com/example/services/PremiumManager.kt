package com.example.services

import android.content.Context
import android.content.SharedPreferences

object PremiumManager {
    private const val PREFS = "premium_prefs"
    private const val KEY_IS_PREMIUM = "is_premium"
    private const val KEY_PREMIUM_UNTIL = "premium_until"
    private const val KEY_DAILY_RESEARCH_COUNT = "daily_count"
    private const val KEY_LAST_COUNT_DATE = "last_count_date"
    private const val KEY_LAST_PAYMENT_ID = "last_payment_id"
    
    const val FREE_DAILY_LIMIT = 5
    const val PREMIUM_PRICE_BDT = 99
    
    fun isPremium(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val isPremium = prefs.getBoolean(KEY_IS_PREMIUM, false)
        val until = prefs.getLong(KEY_PREMIUM_UNTIL, 0L)
        if (!isPremium) return false
        return until == 0L || System.currentTimeMillis() < until
    }
    
    fun activatePremium(context: Context, daysValid: Int = 30, paymentId: String = "", method: String = "manual") {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val until = System.currentTimeMillis() + (daysValid * 24L * 60L * 60L * 1000L)
        prefs.edit()
            .putBoolean(KEY_IS_PREMIUM, true)
            .putLong(KEY_PREMIUM_UNTIL, until)
            .putString(KEY_LAST_PAYMENT_ID, paymentId)
            .apply()
        AnalyticsTracker.logPremiumPurchase(method, 99)
        AnalyticsTracker.setUserProperty(true)
    }
    
    fun deactivatePremium(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_IS_PREMIUM, false).apply()
    }
    
    fun getPremiumUntil(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_PREMIUM_UNTIL, 0L)
    }
    
    fun getLastPaymentId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_PAYMENT_ID, "") ?: ""
    }
    
    /**
     * Check if the user can perform a research request.
     * Returns true if allowed, false if the daily limit is reached.
     */
    fun canRunResearch(context: Context): Boolean {
        if (isPremium(context)) return true
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = todayString()
        val lastDate = prefs.getString(KEY_LAST_COUNT_DATE, "")
        val count = if (lastDate == today) prefs.getInt(KEY_DAILY_RESEARCH_COUNT, 0) else 0
        return count < FREE_DAILY_LIMIT
    }
    
    /**
     * Increment the daily research counter. Call this AFTER a research 
     * is successfully started.
     */
    fun incrementResearchCount(context: Context) {
        if (isPremium(context)) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = todayString()
        val lastDate = prefs.getString(KEY_LAST_COUNT_DATE, "")
        val currentCount = if (lastDate == today) 
            prefs.getInt(KEY_DAILY_RESEARCH_COUNT, 0) else 0
        prefs.edit()
            .putString(KEY_LAST_COUNT_DATE, today)
            .putInt(KEY_DAILY_RESEARCH_COUNT, currentCount + 1)
            .apply()
    }
    
    fun getRemainingFreeResearch(context: Context): Int {
        if (isPremium(context)) return -1  // -1 means unlimited
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = todayString()
        val lastDate = prefs.getString(KEY_LAST_COUNT_DATE, "")
        val count = if (lastDate == today) prefs.getInt(KEY_DAILY_RESEARCH_COUNT, 0) else 0
        return (FREE_DAILY_LIMIT - count).coerceAtLeast(0)
    }
    
    private fun todayString(): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        return sdf.format(java.util.Date())
    }
}
