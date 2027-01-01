package com.beyond.companion.data.remote

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.beyond.companion.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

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
                IllegalStateException("Firebase is not configured yet. Add app/google-services.json and GOOGLE_WEB_CLIENT_ID in local.properties.")
            )
        }
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException("Missing GOOGLE_WEB_CLIENT_ID in local.properties.")
            )
        }

        return runCatching {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response = credentialManager.getCredential(activityContext, request)
            val googleCredential = GoogleIdTokenCredential.createFrom(response.credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleCredential.idToken, null)
            auth!!.signInWithCredential(firebaseCredential).await()
            val updated = currentSnapshot()
            _userState.value = updated
            updated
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
