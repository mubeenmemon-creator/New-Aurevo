package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.data.ProductImageCatalog
import com.example.data.StaffRole
import com.example.ui.components.AurevoProductImage
import com.example.ui.theme.EditorialSerifFamily
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class AuthPortalMode(val label: String) {
    SHOPPER("Shopper"),
    OWNER("Owner / Admin")
}

private val ChampagneGold = Color(0xFFD98C64)
private val NoirInk = Color(0xFF0C0D0F)

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.defaultWebClientId(): String? {
    val resourceId = resources.getIdentifier("default_web_client_id", "string", packageName)
    return if (resourceId == 0) null else getString(resourceId).takeIf(String::isNotBlank)
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = context.defaultWebClientId() ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = context.defaultWebClientId() ?: run {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
        }
    }
}

fun signOutFromAurevo(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AurevoAuthScreen(
    initialPortalMode: AuthPortalMode = AuthPortalMode.SHOPPER,
    onBeginOwnerVerification: () -> Unit = {},
    onCancelOwnerVerification: () -> Unit = {},
    onResolveStaffRole: suspend (uid: String, email: String?, isEmailVerified: Boolean) -> StaffRole = { _, _, _ -> StaffRole.SHOPPER },
    onAuthSuccess: (openOwnerDashboard: Boolean, resolvedRole: StaffRole) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var portalMode by remember(initialPortalMode) { mutableStateOf(initialPortalMode) }
    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAutoSignIn by remember(initialPortalMode) {
        mutableStateOf(initialPortalMode == AuthPortalMode.SHOPPER)
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var unauthorizedEmail by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialPortalMode) {
        if (initialPortalMode == AuthPortalMode.SHOPPER) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    isCheckingAutoSignIn = false
                    onAuthSuccess(false, StaffRole.SHOPPER)
                },
                onUnauthenticated = {
                    isCheckingAutoSignIn = false
                }
            )
        } else {
            isCheckingAutoSignIn = false
        }
    }

    val motion = rememberInfiniteTransition(label = "auth_backdrop")
    val scale by motion.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_scale"
    )

    fun startSignIn(mode: AuthPortalMode) {
        errorMessage = null
        unauthorizedEmail = null
        isLoading = true
        if (mode == AuthPortalMode.OWNER) {
            onBeginOwnerVerification()
        }
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                if (mode == AuthPortalMode.OWNER) {
                    val firebaseUser = Firebase.auth.currentUser
                    if (firebaseUser == null) {
                        isLoading = false
                        onCancelOwnerVerification()
                        errorMessage = "Authentication session expired. Please try again."
                        return@onGoogleSignInClicked
                    }
                    scope.launch {
                        val role = onResolveStaffRole(
                            firebaseUser.uid,
                            firebaseUser.email,
                            firebaseUser.isEmailVerified
                        )
                        isLoading = false
                        if (role.isStaff) {
                            onAuthSuccess(true, role)
                        } else {
                            unauthorizedEmail = firebaseUser.email ?: "this Google account"
                        }
                    }
                } else {
                    isLoading = false
                    onAuthSuccess(false, StaffRole.SHOPPER)
                }
            },
            onAuthError = { msg ->
                isLoading = false
                if (mode == AuthPortalMode.OWNER) onCancelOwnerVerification()
                errorMessage = msg
            },
            onAuthCancelled = {
                isLoading = false
                if (mode == AuthPortalMode.OWNER) onCancelOwnerVerification()
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0D))
    ) {
        AurevoProductImage(
            imageKeyOrUri = ProductImageCatalog.KEY_HERO,
            contentDescription = "Aurevo campaign",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.50f),
                        0.40f to Color.Black.copy(alpha = 0.42f),
                        1.0f to Color(0xFF0B0B0D).copy(alpha = 0.97f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Wordmark
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "AUREVO",
                    fontFamily = EditorialSerifFamily,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 9.sp,
                    color = ChampagneGold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "HEAVYWEIGHT STREETWEAR",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 3.sp,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }

            // Bottom Sign-In Panel
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Role Switcher: Shopper vs. Owner / Admin
                PortalModeSelector(
                    selected = portalMode,
                    enabled = !isLoading && !isCheckingAutoSignIn,
                    onSelect = { next ->
                        if (next != portalMode) {
                            errorMessage = null
                            if (unauthorizedEmail != null && next == AuthPortalMode.SHOPPER) {
                                // User chose shopper tab while holding a verified non-admin session
                                onAuthSuccess(false, StaffRole.SHOPPER)
                            } else {
                                portalMode = next
                            }
                        }
                    }
                )

                AnimatedContent(
                    targetState = portalMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_portal_content"
                ) { mode ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (mode == AuthPortalMode.OWNER) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = ChampagneGold.copy(alpha = 0.14f),
                                border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "ADMINISTRATOR PORTAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        letterSpacing = 1.6.sp,
                                        color = ChampagneGold
                                    )
                                }
                            }
                            Text(
                                text = "Owner & Manager Sign-In",
                                fontFamily = EditorialSerifFamily,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Sign in with an authorized Aurevo Owner or Manager Google account to add articles, manage orders, and view analytics.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = "Enter the Drop",
                                fontFamily = EditorialSerifFamily,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Sign in with Google to shop heavyweight hoodies & trousers, sync your bag, and track orders in real time.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.82f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (unauthorizedEmail != null && portalMode == AuthPortalMode.OWNER) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF8E2F2F).copy(alpha = 0.36f),
                        border = BorderStroke(0.75.dp, Color(0xFFE58C8C).copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_access_denied_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD6D6),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Administrator Access Denied",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFFFD6D6),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "$unauthorizedEmail is not registered as an Aurevo owner or administrator. Switch to an authorized Google account, or continue browsing as a shopper.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFE5E5),
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        unauthorizedEmail = null
                                        isLoading = true
                                        signOutFromAurevo(credentialManager, scope) {
                                            isLoading = false
                                            startSignIn(AuthPortalMode.OWNER)
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.75.dp, Color(0xFFFFD6D6).copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("owner_retry_account_button")
                                ) {
                                    Text(
                                        text = "TRY ANOTHER",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                                Button(
                                    onClick = {
                                        unauthorizedEmail = null
                                        onAuthSuccess(false, StaffRole.SHOPPER)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = NoirInk
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("continue_as_shopper_button")
                                ) {
                                    Text(
                                        text = "SHOPPER MODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF8E2F2F).copy(alpha = 0.35f),
                        border = BorderStroke(0.75.dp, Color(0xFFE58C8C).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFD6D6),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (unauthorizedEmail == null || portalMode != AuthPortalMode.OWNER) {
                    Button(
                        onClick = { startSignIn(portalMode) },
                        enabled = !isLoading && !isCheckingAutoSignIn,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = NoirInk,
                            disabledContainerColor = ChampagneGold.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag(
                                if (portalMode == AuthPortalMode.OWNER) "owner_google_sign_in_button"
                                else "google_sign_in_button"
                            )
                    ) {
                        if (isLoading || isCheckingAutoSignIn) {
                            CircularProgressIndicator(
                                color = NoirInk,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            if (portalMode == AuthPortalMode.OWNER) {
                                Icon(
                                    imageVector = Icons.Outlined.AdminPanelSettings,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (portalMode == AuthPortalMode.OWNER) {
                                    "OWNER SIGN IN WITH GOOGLE"
                                } else {
                                    "SIGN IN WITH GOOGLE"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            errorMessage = null
                            portalMode = if (portalMode == AuthPortalMode.OWNER) {
                                AuthPortalMode.SHOPPER
                            } else {
                                AuthPortalMode.OWNER
                            }
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("auth_toggle_portal_link")
                    ) {
                        Text(
                            text = if (portalMode == AuthPortalMode.OWNER) {
                                "Back to Shopper Sign-In"
                            } else {
                                "Store Owner or Administrator? Sign In Here"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold.copy(alpha = 0.92f)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = ChampagneGold.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (portalMode == AuthPortalMode.OWNER) {
                            "Role-verified via Cloud Firestore Security Rules"
                        } else {
                            "Secured by Google Sign-In & Cloud Firestore"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PortalModeSelector(
    selected: AuthPortalMode,
    enabled: Boolean,
    onSelect: (AuthPortalMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AuthPortalMode.entries.forEach { mode ->
                val isSelected = mode == selected
                val bg = if (isSelected) ChampagneGold else Color.Transparent
                val fg = if (isSelected) NoirInk else Color.White.copy(alpha = 0.85f)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bg)
                        .clickable(enabled = enabled) { onSelect(mode) }
                        .testTag("auth_mode_${mode.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (mode == AuthPortalMode.OWNER) {
                            Icons.Outlined.AdminPanelSettings
                        } else {
                            Icons.Outlined.Storefront
                        },
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = mode.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.9.sp,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
