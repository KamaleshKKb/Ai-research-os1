package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.AppConfig
import com.example.R
import com.example.services.GoogleAuthHelper
import com.example.services.PaymentRepository
import com.example.services.PremiumManager
import com.example.services.authStateFlow
import com.example.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PremiumScreen(
    onBack: () -> Unit,
    onContactToPay: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val auth = remember {
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAuth.getInstance()
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }
    val currentUser by remember(auth) {
        auth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf(null)
    }.collectAsState(initial = try { auth?.currentUser } catch (_: Throwable) { null })

    var isPremium by remember { mutableStateOf(PremiumManager.isPremium(context)) }
    var premiumUntilMillis by remember { mutableStateOf(PremiumManager.getPremiumUntil(context)) }

    // Observe user's Firestore document for remote approval -> local PremiumManager activation
    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            val repo = PaymentRepository(context)
            repo.ensureUserDocument()
            try {
                repo.observeUserDocument(context).collect {
                    isPremium = PremiumManager.isPremium(context)
                    premiumUntilMillis = PremiumManager.getPremiumUntil(context)
                }
            } catch (_: Exception) {
            }
        }
    }

    val formattedUntilDate = remember(premiumUntilMillis) {
        if (premiumUntilMillis > 0L) {
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(premiumUntilMillis))
        } else {
            "Unlimited"
        }
    }

    var selectedPaymentMethod by remember { mutableStateOf<String?>(null) }
    var transactionId by remember { mutableStateOf("") }
    var selectedScreenshotUri by remember { mutableStateOf<Uri?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        selectedScreenshotUri = uri
    }

    val features = listOf(
        stringResource(R.string.premium_feature_1),
        stringResource(R.string.premium_feature_2),
        stringResource(R.string.premium_feature_3),
        stringResource(R.string.premium_feature_4),
        stringResource(R.string.premium_feature_5)
    )

    // Modal dialog when user taps "Pay via Bkash" or "Pay via Nagad"
    selectedPaymentMethod?.let { method ->
        AlertDialog(
            onDismissRequest = {
                if (!isSubmitting) {
                    selectedPaymentMethod = null
                    transactionId = ""
                    selectedScreenshotUri = null
                }
            },
            title = {
                Text(
                    text = if (method == "BKASH") stringResource(R.string.premium_pay_bkash)
                    else stringResource(R.string.premium_pay_nagad),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentUser == null) {
                        Text(
                            text = "Please sign in with Google to link and verify your payment request.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberUncertainty
                        )
                        Button(
                            onClick = {
                                isSigningIn = true
                                val credentialManager = CredentialManager.create(context)
                                GoogleAuthHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = { isSigningIn = false },
                                    onAuthError = { err ->
                                        isSigningIn = false
                                        scope.launch { snackbarHostState.showSnackbar(err) }
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isSigningIn = false }
                                )
                            },
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            Icon(Icons.Default.AccountCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isSigningIn) "Signing in..." else "Sign in with Google")
                        }
                    }

                    OutlinedTextField(
                        value = transactionId,
                        onValueChange = { transactionId = it },
                        label = { Text(stringResource(R.string.payment_txn_id)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_txn_id_input")
                    )

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("payment_screenshot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedScreenshotUri != null) {
                                "Screenshot selected ✓"
                            } else {
                                stringResource(R.string.payment_screenshot)
                            }
                        )
                    }
                }
            },
            confirmButton = {
                val submittedMsg = stringResource(R.string.payment_submitted)
                Button(
                    onClick = {
                        if (transactionId.isBlank()) return@Button
                        if (currentUser == null) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Please sign in with Google first.")
                            }
                            return@Button
                        }
                        isSubmitting = true
                        scope.launch {
                            val repo = PaymentRepository(context)
                            val result = repo.submitPaymentRequest(
                                paymentMethod = method,
                                transactionId = transactionId.trim(),
                                screenshotUrl = selectedScreenshotUri?.toString(),
                                amount = PremiumManager.PREMIUM_PRICE_BDT
                            )
                            isSubmitting = false
                            if (result.isSuccess) {
                                // Clear the form
                                selectedPaymentMethod = null
                                transactionId = ""
                                selectedScreenshotUri = null
                                onContactToPay(method)
                                snackbarHostState.showSnackbar(
                                    message = submittedMsg,
                                    duration = SnackbarDuration.Long
                                )
                            } else {
                                snackbarHostState.showSnackbar(
                                    message = result.exceptionOrNull()?.localizedMessage
                                        ?: "Failed to submit payment request"
                                )
                            }
                        }
                    },
                    enabled = transactionId.isNotBlank() && !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldVerified,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("submit_payment_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(R.string.payment_submit))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedPaymentMethod = null
                        transactionId = ""
                        selectedScreenshotUri = null
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.testTag("cancel_payment_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .testTag("premium_screen"),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header: "Premium" / "প্রিমিয়াম" with back & close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("premium_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.premium_close),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = AmberUncertainty,
                        modifier = Modifier.size(24.dp)
                    )

                    Text(
                        text = stringResource(R.string.premium_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("premium_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.premium_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // If user is already premium, show green banner at the top
            if (isPremium) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = EmeraldVerifiedBg
                    ),
                    border = BorderStroke(1.dp, EmeraldVerified),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("premium_active_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = EmeraldVerified,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.premium_active),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldVerified
                                )
                            )
                            Text(
                                text = stringResource(R.string.premium_already_active),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.premium_active_until, formattedUntilDate),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldVerified
                                )
                            )
                        }
                    }
                }
            }

            // Hero text: "Unlock unlimited research and more"
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.premium_subtitle),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Pricing Card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                border = BorderStroke(1.5.dp, CyanAccent.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("premium_pricing_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Price Header
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.premium_upgrade).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                                color = CyanAccent
                            )
                        )
                        Text(
                            text = stringResource(R.string.premium_price),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("premium_price_text")
                        )
                    }

                    HorizontalDivider(color = SlateBorder)

                    // Feature list
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        features.forEach { feature ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldVerifiedBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = EmeraldVerified,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = feature,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // CTA Buttons: Bkash (green) & Nagad (orange)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        selectedPaymentMethod = "BKASH"
                        transactionId = ""
                        selectedScreenshotUri = null
                    },
                    enabled = !isPremium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldVerified,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pay_bkash_button")
                ) {
                    Text(
                        text = stringResource(R.string.premium_pay_bkash),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Button(
                    onClick = {
                        selectedPaymentMethod = "NAGAD"
                        transactionId = ""
                        selectedScreenshotUri = null
                    },
                    enabled = !isPremium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberUncertainty,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pay_nagad_button")
                ) {
                    Text(
                        text = stringResource(R.string.premium_pay_nagad),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // Contact number & Footer text
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Bkash: " + AppConfig.BKASH_NUMBER,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = CyanAccent
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Nagad: " + AppConfig.NAGAD_NUMBER,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = CyanAccent
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.premium_contact),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.premium_footer_text),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}
