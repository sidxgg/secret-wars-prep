package com.beyond.companion.data.remote

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.beyond.companion.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

data class AuthUserState(
    val isSignedIn: Boolean = false,
    val isGuest: Boolean = true,
    val uid: String? = null,
    val displayName: String? = null,
    val email: String? = null,
    val photoUrl: String? = null,
    val isFirebaseConfigured: Boolean = false
)

class FirebaseAuthManager(private val context: Context) {

    private val firebaseAvailable: Boolean
        get() = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    private val auth: FirebaseAuth?
        get() = if (firebaseAvailable) FirebaseAuth.getInstance() else null

    private val _userState = MutableStateFlow(currentSnapshot())
    val userState: StateFlow<AuthUserState> = _userState.asStateFlow()

    init {
        auth?.addAuthStateListener {
            _userState.value = currentSnapshot()
        }
    }

    fun getSigningSha1(): String {
        return runCatching {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                info.signingInfo?.apkContentsSigners ?: emptyArray()
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                ).signatures ?: emptyArray()
            }
            val certBytes = signatures.firstOrNull()?.toByteArray() ?: return@runCatching "Unavailable"
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrDefault("Unavailable")
    }

    private fun currentSnapshot(): AuthUserState {
        val user = auth?.currentUser
        return AuthUserState(
            isSignedIn = user != null,
            isGuest = user == null,
            uid = user?.uid,
            displayName = user?.displayName,
            email = user?.email,
            photoUrl = user?.photoUrl?.toString(),
            isFirebaseConfigured = firebaseAvailable && BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()
        )
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUserState> {
        if (!firebaseAvailable) {
            return Result.failure(
                IllegalStateException(
                    "Firebase isn't connected to this build yet. Add GOOGLE_SERVICES_JSON_BASE64 and GOOGLE_WEB_CLIENT_ID in your GitHub Secrets and rebuild."
                )
            )
        }
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException(
                    "Missing GOOGLE_WEB_CLIENT_ID secret. Copy your Web Client ID from Firebase Auth → Google and add it to GitHub Secrets."
                )
            )
        }

        val credentialManager = CredentialManager.create(activityContext)

        // Primary flow: explicit Sign in with Google sheet (works reliably even on first login)
        val primaryResult = runCatching {
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            credentialManager.getCredential(activityContext, request)
        }

        val response = primaryResult.getOrElse { firstErr ->
            if (firstErr is GetCredentialCancellationException) {
                return Result.failure(IllegalStateException("Google Sign-In was cancelled."))
            }
            // Fallback: standard Google ID option
            runCatching {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackReq = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                credentialManager.getCredential(activityContext, fallbackReq)
            }.getOrElse { fallbackErr ->
                val hint = when (fallbackErr) {
                    is GetCredentialCancellationException -> "Google Sign-In was cancelled."
                    is NoCredentialException ->
                        "No Google account available or SHA-1 mismatch. Register this app's SHA-1 (${getSigningSha1()}) in Firebase Console → Project Settings."
                    else ->
                        "Google Sign-In failed (${fallbackErr.localizedMessage ?: "unknown error"}). Verify SHA-1 (${getSigningSha1()}) and Web Client ID in Firebase."
                }
                return Result.failure(IllegalStateException(hint, fallbackErr))
            }
        }

        return runCatching {
            val googleCredential = GoogleIdTokenCredential.createFrom(response.credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleCredential.idToken, null)
            auth!!.signInWithCredential(firebaseCredential).await()
            val updated = currentSnapshot()
            _userState.value = updated
            updated
        }.recoverCatching { err ->
            throw IllegalStateException(
                "Firebase sign-in failed: ${err.localizedMessage ?: "Check that Google provider is enabled in Firebase Authentication."}",
                err
            )
        }
    }

    suspend fun signOut(activityContext: Context) {
        auth?.signOut()
        runCatching {
            CredentialManager.create(activityContext)
                .clearCredentialState(ClearCredentialStateRequest())
        }
        _userState.value = currentSnapshot()
    }

    suspend fun deleteAccount(): Result<Unit> = runCatching {
        auth?.currentUser?.delete()?.await()
        _userState.value = currentSnapshot()
    }
}
