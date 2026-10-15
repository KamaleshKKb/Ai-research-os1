package com.example.services

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.model.PaymentRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Exception, operationType: OperationType, path: String?): String {
    val auth = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", exception.message ?: exception.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class PaymentRepository(
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = null
) {
    constructor(context: Context) : this(
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                val dbId = try {
                    context.applicationContext.getString(R.string.firestore_database_id)
                } catch (_: Throwable) {
                    "(default)"
                }
                if (dbId.isNotBlank() && dbId != "(default)") {
                    FirebaseFirestore.getInstance(dbId)
                } else {
                    FirebaseFirestore.getInstance()
                }
            } else {
                null
            }
        } catch (e: Throwable) {
            android.util.Log.e("PaymentRepository", "Firestore init failed", e)
            null
        },
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAuth.getInstance()
            } else {
                null
            }
        } catch (e: Throwable) {
            android.util.Log.e("PaymentRepository", "Auth init failed", e)
            null
        }
    )

    private fun requireUser(): FirebaseUser {
        return auth?.currentUser
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun requireUserId(): String = requireUser().uid

    suspend fun ensureUserDocument(isBootstrappedAdminEmail: Boolean = false): Result<Boolean> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore is not initialized"))
        return try {
            val user = requireUser()
            val uid = user.uid
            val email = user.email ?: ""
            val displayName = user.displayName ?: email.substringBefore("@").ifEmpty { "User" }
            val userDocRef = firestore.collection("users").document(uid)
            val snapshot = userDocRef.get().await()
            if (snapshot.exists()) {
                val isAdmin = snapshot.getBoolean("isAdmin") ?: false
                Result.success(isAdmin)
            } else {
                val initialAdmin = isBootstrappedAdminEmail || (email == "rkamalesh016@gmail.com" && user.isEmailVerified)
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "isAdmin" to initialAdmin,
                    "isPremium" to false
                )
                userDocRef.set(payload).await()
                Result.success(initialAdmin)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth?.currentUser?.uid}")
            Result.failure(e)
        }
    }

    fun observeUserDocument(context: Context): Flow<Boolean> = flow {
        val firestore = db ?: return@flow
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            firestore.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        val isPremium = snapshot.getBoolean("isPremium") ?: false
                        val daysValid = (snapshot.getLong("premiumDaysValid") ?: 30L).toInt()
                        val txnId = snapshot.getString("premiumTransactionId") ?: ""
                        if (isPremium && txnId.isNotEmpty() && PremiumManager.getLastPaymentId(context) != txnId) {
                            PremiumManager.activatePremium(context, daysValid, txnId)
                        }
                        snapshot.getBoolean("isAdmin") ?: false
                    } else {
                        false
                    }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun submitPaymentRequest(
        paymentMethod: String,
        transactionId: String,
        screenshotUrl: String? = null,
        amount: Int = 99
    ): Result<PaymentRequest> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore is not initialized"))
        return try {
            val user = requireUser()
            val docRef = firestore.collection("payment_requests").document()
            val normalizedMethod = paymentMethod.uppercase()
            val submittedAt = System.currentTimeMillis()
            val request = PaymentRequest(
                id = docRef.id,
                userId = user.uid,
                userName = user.displayName ?: user.email?.substringBefore("@") ?: "User",
                userEmail = user.email ?: "",
                amount = amount,
                paymentMethod = normalizedMethod,
                transactionId = transactionId.trim(),
                screenshotUrl = screenshotUrl?.takeIf { it.isNotBlank() },
                status = "PENDING",
                submittedAt = submittedAt,
                reviewedAt = null,
                reviewerNote = null
            )

            val payload = mutableMapOf<String, Any>(
                "id" to request.id,
                "userId" to request.userId,
                "userName" to request.userName,
                "userEmail" to request.userEmail,
                "amount" to request.amount,
                "paymentMethod" to request.paymentMethod,
                "transactionId" to request.transactionId,
                "status" to request.status,
                "submittedAt" to request.submittedAt
            )
            request.screenshotUrl?.let { payload["screenshotUrl"] = it }

            docRef.set(payload).await()
            Result.success(request)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "payment_requests")
            Result.failure(e)
        }
    }

    fun observePendingPaymentRequests(): Flow<List<PaymentRequest>> = flow {
        val firestore = db ?: return@flow
        requireUserId()
        val path = "payment_requests"
        emitAll(
            firestore.collection(path)
                .whereEqualTo("status", "PENDING")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        PaymentRequest(
                            id = doc.getString("id") ?: doc.id,
                            userId = doc.getString("userId") ?: "",
                            userName = doc.getString("userName") ?: "",
                            userEmail = doc.getString("userEmail") ?: "",
                            amount = (doc.getLong("amount") ?: 99L).toInt(),
                            paymentMethod = doc.getString("paymentMethod") ?: "",
                            transactionId = doc.getString("transactionId") ?: "",
                            screenshotUrl = doc.getString("screenshotUrl"),
                            status = doc.getString("status") ?: "PENDING",
                            submittedAt = doc.getLong("submittedAt") ?: 0L,
                            reviewedAt = doc.getLong("reviewedAt"),
                            reviewerNote = doc.getString("reviewerNote")
                        )
                    }.sortedByDescending { it.submittedAt }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeUserPaymentRequests(): Flow<List<PaymentRequest>> = flow {
        val firestore = db ?: return@flow
        val uid = requireUserId()
        val path = "payment_requests"
        emitAll(
            firestore.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        PaymentRequest(
                            id = doc.getString("id") ?: doc.id,
                            userId = doc.getString("userId") ?: "",
                            userName = doc.getString("userName") ?: "",
                            userEmail = doc.getString("userEmail") ?: "",
                            amount = (doc.getLong("amount") ?: 99L).toInt(),
                            paymentMethod = doc.getString("paymentMethod") ?: "",
                            transactionId = doc.getString("transactionId") ?: "",
                            screenshotUrl = doc.getString("screenshotUrl"),
                            status = doc.getString("status") ?: "PENDING",
                            submittedAt = doc.getLong("submittedAt") ?: 0L,
                            reviewedAt = doc.getLong("reviewedAt"),
                            reviewerNote = doc.getString("reviewerNote")
                        )
                    }.sortedByDescending { it.submittedAt }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun approvePaymentRequest(
        context: Context,
        request: PaymentRequest
    ): Result<Unit> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore is not initialized"))
        return try {
            requireUserId()
            val now = System.currentTimeMillis()
            val reqRef = firestore.collection("payment_requests").document(request.id)
            reqRef.update(
                mapOf(
                    "status" to "APPROVED",
                    "reviewedAt" to now
                )
            ).await()

            val userRef = firestore.collection("users").document(request.userId)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                userRef.update(
                    mapOf(
                        "isPremium" to true,
                        "premiumDaysValid" to 30,
                        "premiumTransactionId" to request.transactionId,
                        "premiumActivatedAt" to now
                    )
                ).await()
            } else {
                userRef.set(
                    mapOf(
                        "uid" to request.userId,
                        "displayName" to request.userName,
                        "email" to request.userEmail,
                        "isAdmin" to false,
                        "isPremium" to true,
                        "premiumDaysValid" to 30,
                        "premiumTransactionId" to request.transactionId,
                        "premiumActivatedAt" to now
                    ),
                    SetOptions.merge()
                ).await()
            }

            if (auth?.currentUser?.uid == request.userId) {
                PremiumManager.activatePremium(context, 30, request.transactionId)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "payment_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun rejectPaymentRequest(
        request: PaymentRequest,
        reason: String
    ): Result<Unit> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore is not initialized"))
        return try {
            requireUserId()
            val now = System.currentTimeMillis()
            val reqRef = firestore.collection("payment_requests").document(request.id)
            reqRef.update(
                mapOf(
                    "status" to "REJECTED",
                    "reviewedAt" to now,
                    "reviewerNote" to reason.trim().ifEmpty { "Rejected by admin" }
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "payment_requests/${request.id}")
            Result.failure(e)
        }
    }
}

object GoogleAuthHelper {
    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        val currentUser = try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                auth.currentUser
            } else {
                null
            }
        } catch (e: Throwable) {
            android.util.Log.e("GoogleAuthHelper", "Auto sign-in check failed", e)
            null
        }
        if (currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            onUnauthenticated()
            return
        }
        if (clientId.isBlank()) {
            onUnauthenticated()
            return
        }

        val googleIdOption = try {
            GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
        } catch (e: Exception) {
            onUnauthenticated()
            return
        }

        val request = try {
            GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
        } catch (e: Exception) {
            onUnauthenticated()
            return
        }

        scope.launch {
            try {
                val result = credentialManager.getCredential(context, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    val auth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
                    if (auth != null) {
                        auth.signInWithCredential(authCredential).await()
                        PaymentRepository(context).ensureUserDocument()
                        onAuthSuccess()
                    } else {
                        onUnauthenticated()
                    }
                } else {
                    onUnauthenticated()
                }
            } catch (e: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: () -> Unit = {}
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }
        if (clientId.isBlank()) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not configured")
            return
        }

        val signInOption = try {
            GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        } catch (e: Exception) {
            onAuthError("Failed to initialize Google Sign-In options: ${e.message}")
            return
        }
        val request = try {
            GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
        } catch (e: Exception) {
            onAuthError("Failed to build credential request: ${e.message}")
            return
        }

        scope.launch {
            try {
                val activity = context as? Activity ?: run {
                    onAuthError("Activity context required for Google Sign-In")
                    return@launch
                }
                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    val auth = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
                    if (auth != null) {
                        auth.signInWithCredential(authCredential).await()
                        PaymentRepository(context).ensureUserDocument()
                        onAuthSuccess()
                    } else {
                        onAuthError("Firebase Auth is not available")
                    }
                } else {
                    onAuthError("Unexpected credential type")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Sign in failed")
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        onSignOutComplete: () -> Unit,
        scope: CoroutineScope
    ) {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (e: Exception) {
            Log.e("GoogleAuthHelper", "Sign out failed", e)
        }
        scope.launch {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.e("Auth", "Failed to clear credential state", e)
            } finally {
                onSignOutComplete()
            }
        }
    }
}
