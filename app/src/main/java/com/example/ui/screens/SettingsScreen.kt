package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.UserProfileEntity
import com.example.services.GoogleAuthHelper
import com.example.services.LanguageManager
import com.example.services.PaymentRepository
import com.example.services.authStateFlow
import com.example.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    profile: UserProfileEntity?,
    onUpdateProfile: (UserProfileEntity) -> Unit,
    onClearMemories: () -> Unit,
    isAdmin: Boolean = false,
    onOpenAdmin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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
    var isSigningIn by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf(LanguageManager.getLanguage(context)) }
    var name by remember(profile) { mutableStateOf(profile?.name ?: "Principal Investigator") }
    var role by remember(profile) { mutableStateOf(profile?.role ?: "Strategic Analyst & Founder") }
    var riskTolerance by remember(profile) { mutableStateOf(profile?.riskTolerance ?: "MODERATE") }
    var researchStyle by remember(profile) { mutableStateOf(profile?.researchStyle ?: "CONTRARIAN_FIRST") }
    var showConfirmPurge by remember { mutableStateOf(false) }

    if (showConfirmPurge) {
        AlertDialog(
            onDismissRequest = { showConfirmPurge = false },
            title = { Text("Confirm Memory Purge", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you sure you want to purge all codified memories for this workspace? This operation is irreversible.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearMemories()
                        showConfirmPurge = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseContradicted)
                ) {
                    Text("Purge Memories")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPurge = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Configure analytical style, risk parameters, and safe action execution policies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Language Selection Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = CyanAccent)
                    )

                    val languageOptions = listOf(
                        "system" to stringResource(R.string.settings_language_system),
                        "en" to stringResource(R.string.settings_language_english),
                        "bn" to stringResource(R.string.settings_language_bangla)
                    )

                    languageOptions.forEach { (code, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = (selectedLanguage == code),
                                    onClick = {
                                        selectedLanguage = code
                                        LanguageManager.setLanguage(context, code)
                                    },
                                    role = Role.RadioButton
                                )
                                .testTag("language_option_$code"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (selectedLanguage == code),
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // Profile Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "RESEARCHER PROFILE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = CyanAccent)
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Investigator Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text("Professional Title / Perspective") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val updated = (profile ?: UserProfileEntity()).copy(
                                name = name,
                                role = role,
                                riskTolerance = riskTolerance,
                                researchStyle = researchStyle
                            )
                            onUpdateProfile(updated)
                        },
                        modifier = Modifier.testTag("save_profile_btn")
                    ) {
                        Text("Update Profile")
                    }
                }
            }
        }

        // Research Persona & Analytical Preferences
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "RESEARCH DECOMPOSITION STYLE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("CONTRARIAN_FIRST", "COMPREHENSIVE", "EXECUTIVE_FAST").forEach { style ->
                            FilterChip(
                                selected = researchStyle == style,
                                onClick = {
                                    researchStyle = style
                                    val updated = (profile ?: UserProfileEntity()).copy(researchStyle = style)
                                    onUpdateProfile(updated)
                                },
                                label = { Text(style.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(
                        text = "RISK TOLERANCE THRESHOLD",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("LOW", "MODERATE", "HIGH").forEach { risk ->
                            FilterChip(
                                selected = riskTolerance == risk,
                                onClick = {
                                    riskTolerance = risk
                                    val updated = (profile ?: UserProfileEntity()).copy(riskTolerance = risk)
                                    onUpdateProfile(updated)
                                },
                                label = { Text(risk, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // Safe Action Policy Explainer
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SAFE ACTION SYSTEM TIERS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = EmeraldVerified)
                    )

                    Text(
                        text = "• Level 0 (Read-Only): Search, summarize, extract, analyze without state modification.\n• Level 1 (Draft Action): Prepare draft memos, email templates, research briefs (stored as drafts).\n• Level 2 (Consequential): Exports, publishing, or data purging. Strictly requires explicit in-UI approval dialog.",
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Privacy & Data Governance
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, RoseContradicted.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PRIVACY & MEMORY PURGE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = RoseContradicted)
                    )
                    Text(
                        text = "You can inspect, invalidate, or purge stored memories at any time. Memory is maintained securely in local Room database storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = { showConfirmPurge = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseContradicted),
                        modifier = Modifier.testTag("purge_memories_btn")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Purge Workspace Memories")
                    }
                }
            }
        }

        // About Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "CLOUD ACCOUNT (FIREBASE)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = CyanAccent)
                    )
                    if (currentUser != null) {
                        Text(
                            text = "Signed in as ${currentUser?.displayName ?: currentUser?.email ?: "User"}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        if (!currentUser?.email.isNullOrBlank()) {
                            Text(
                                text = currentUser?.email ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val credentialManager = CredentialManager.create(context)
                                GoogleAuthHelper.signOut(
                                    credentialManager = credentialManager,
                                    onSignOutComplete = {},
                                    scope = scope
                                )
                            },
                            modifier = Modifier.testTag("settings_sign_out_btn")
                        ) {
                            Text("Sign Out")
                        }
                    } else {
                        Text(
                            text = "Sign in with Google to sync premium status and submit payments.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                isSigningIn = true
                                val credentialManager = CredentialManager.create(context)
                                GoogleAuthHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = { isSigningIn = false },
                                    onAuthError = { isSigningIn = false },
                                    scope = scope,
                                    onAuthCancelled = { isSigningIn = false }
                                )
                            },
                            enabled = !isSigningIn,
                            modifier = Modifier.testTag("settings_google_sign_in_btn")
                        ) {
                            Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isSigningIn) "Signing in..." else "Sign in with Google")
                        }
                    }
                }
            }
        }

        // About Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.about_app),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = CyanAccent)
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = stringResource(R.string.built_by),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isAdmin) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onOpenAdmin,
                            modifier = Modifier.testTag("settings_admin_entry_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Admin")
                        }
                    }
                }
            }
        }
    }
}
