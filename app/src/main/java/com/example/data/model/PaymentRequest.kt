package com.example.data.model

data class PaymentRequest(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val amount: Int = 99,
    val paymentMethod: String = "",  // "BKASH" or "NAGAD"
    val transactionId: String = "",
    val screenshotUrl: String? = null,
    val status: String = "PENDING",  // PENDING, APPROVED, REJECTED
    val submittedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null,
    val reviewerNote: String? = null
)
