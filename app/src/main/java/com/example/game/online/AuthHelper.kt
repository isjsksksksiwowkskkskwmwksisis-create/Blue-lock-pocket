package com.example.game.online

import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class AuthHelper(private val context: Context) {
    val auth: FirebaseAuth = Firebase.auth
    private val credentialManager = CredentialManager.create(context)

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signInWithGoogle(activity: ComponentActivity): Result<FirebaseUser> {
        val serverClientId = context.getString(R.string.default_web_client_id)
        return try {
            val idToken = trySilentGoogleId(activity, serverClientId)
                ?: requestInteractiveGoogleSignIn(activity, serverClientId)
            val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("Google Sign-In returned no user."))
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.i("AuthHelper", "User cancelled Google Sign-In")
            Result.failure(Exception("Sign-in cancelled."))
        } catch (e: NoCredentialException) {
            Log.w("AuthHelper", "No Google credentials available", e)
            Result.failure(Exception("No Google account found on device. Add a Google account in Settings."))
        } catch (e: Exception) {
            Log.e("AuthHelper", "Google Sign-In failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Google Sign-In failed. Please try again."))
        }
    }

    private suspend fun trySilentGoogleId(
        activity: ComponentActivity,
        serverClientId: String
    ): String? {
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = credentialManager.getCredential(activity, request)
            val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
            googleCred.idToken
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            null
        } catch (e: GetCredentialCancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AuthHelper", "Silent Google ID lookup fell back to interactive prompt", e)
            null
        }
    }

    private suspend fun requestInteractiveGoogleSignIn(
        activity: ComponentActivity,
        serverClientId: String
    ): String {
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        val response = credentialManager.getCredential(activity, request)
        val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
        return googleCred.idToken
    }

    suspend fun signOut(onBeforeSignOut: suspend () -> Unit = {}) {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
            } catch (e: Exception) {
                Log.w("AuthHelper", "Cleanup before sign-out warning", e)
            }
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("AuthHelper", "Credential state clear warning", e)
            }
            auth.signOut()
        }
    }
}
