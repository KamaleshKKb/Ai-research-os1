package com.example.services

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class PaymentRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun submitPaymentRequest_authenticatedUser_createsPendingDocument() = runBlocking {
        signInTestUser("alice_${UUID.randomUUID()}@test.com")
        val repository = PaymentRepository(firestore, auth)

        val result = withTimeout(5000L) {
            repository.submitPaymentRequest(
                paymentMethod = "BKASH",
                transactionId = "TXN_${UUID.randomUUID()}",
                screenshotUrl = "content://media/picker/0/123"
            )
        }
        assertTrue(result.isSuccess)
        val created = result.getOrNull()
        assertNotNull(created)
        assertEquals("PENDING", created?.status)
        assertEquals("BKASH", created?.paymentMethod)
    }

    @Test
    fun observeUserPaymentRequests_authenticatedOwner_returnsOwnRequests() = runBlocking {
        signInTestUser("bob_${UUID.randomUUID()}@test.com")
        val repository = PaymentRepository(firestore, auth)
        val created = withTimeout(5000L) {
            repository.submitPaymentRequest(
                paymentMethod = "NAGAD",
                transactionId = "TXN_NAGAD_123"
            ).getOrThrow()
        }

        val emitted = withTimeout(3000L) {
            repository.observeUserPaymentRequests().first { list -> list.any { it.id == created.id } }
        }
        assertTrue(emitted.any { it.id == created.id })
    }

    @Test
    fun getPaymentRequest_crossUserAccess_failsWithPermissionDenied() = runBlocking {
        signInTestUser("alice_${UUID.randomUUID()}@test.com")
        val aliceRepo = PaymentRepository(firestore, auth)
        val created = withTimeout(5000L) {
            aliceRepo.submitPaymentRequest(
                paymentMethod = "BKASH",
                transactionId = "TXN_ALICE"
            ).getOrThrow()
        }

        signInTestUser("charlie_${UUID.randomUUID()}@test.com")
        var caughtException: FirebaseFirestoreException? = null
        try {
            withTimeout(5000L) {
                firestore.collection("payment_requests").document(created.id).get().await()
            }
        } catch (e: FirebaseFirestoreException) {
            caughtException = e
        }
        assertNotNull(caughtException)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, caughtException?.code)
    }

    @Test
    fun queryPaymentRequests_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        var caughtException: FirebaseFirestoreException? = null
        try {
            withTimeout(5000L) {
                firestore.collection("payment_requests").whereEqualTo("status", "PENDING").get().await()
            }
        } catch (e: FirebaseFirestoreException) {
            caughtException = e
        }
        assertNotNull(caughtException)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, caughtException?.code)
    }
}
