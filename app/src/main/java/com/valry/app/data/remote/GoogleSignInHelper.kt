package com.valry.app.data.remote

import android.app.Activity
import android.content.Intent
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.valry.app.core.util.awaitTask

data class GoogleSignInCredentialResult(
    val idToken: String,
    val email: String?,
    val displayName: String?,
    val photoUrl: String?,
)

sealed interface GooglePickerOutcome {
    data class Success(val credential: GoogleSignInCredentialResult) : GooglePickerOutcome
    data object NeedsLegacyIntent : GooglePickerOutcome
    data object Cancelled : GooglePickerOutcome
    data class Failed(val message: String) : GooglePickerOutcome
}

object GoogleSignInHelper {
    const val WEB_CLIENT_ID = "632018312371-sn1lkfdesm9dl5d780108lkt2d5n0idf.apps.googleusercontent.com"

    suspend fun requestGoogleIdTokenViaCredentialManager(activity: Activity): GooglePickerOutcome {
        val credentialManager = CredentialManager.create(activity)
        runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }

        val option = GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return try {
            val response = credentialManager.getCredential(
                context = activity,
                request = request,
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                GooglePickerOutcome.Success(
                    GoogleSignInCredentialResult(
                        idToken = googleCred.idToken,
                        email = googleCred.email,
                        displayName = googleCred.displayName,
                        photoUrl = googleCred.profilePictureUri?.toString(),
                    ),
                )
            } else {
                GooglePickerOutcome.NeedsLegacyIntent
            }
        } catch (_: GetCredentialCancellationException) {
            GooglePickerOutcome.Cancelled
        } catch (_: NoCredentialException) {
            GooglePickerOutcome.NeedsLegacyIntent
        } catch (_: GetCredentialUnsupportedException) {
            GooglePickerOutcome.NeedsLegacyIntent
        } catch (_: GetCredentialProviderConfigurationException) {
            GooglePickerOutcome.NeedsLegacyIntent
        } catch (ex: GetCredentialException) {
            val msg = ex.errorMessage?.toString().orEmpty()
            if (msg.contains("cancel", ignoreCase = true)) {
                GooglePickerOutcome.Cancelled
            } else {
                GooglePickerOutcome.Failed(msg.ifBlank { "Google Sign-In unavailable" })
            }
        } catch (t: Throwable) {
            GooglePickerOutcome.Failed(t.message ?: "Google Sign-In error")
        }
    }

    @Suppress("DEPRECATION")
    suspend fun buildLegacySignInIntent(activity: Activity): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(WEB_CLIENT_ID)
            .requestEmail()
            .requestProfile()
            .build()
        val client = GoogleSignIn.getClient(activity, gso)
        runCatching { client.signOut().awaitTask() }
        return client.signInIntent
    }

    @Suppress("DEPRECATION")
    fun parseLegacySignInResult(data: Intent?): GooglePickerOutcome {
        if (data == null) return GooglePickerOutcome.Cancelled
        return try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException::class.java)
            val idToken = account.idToken
            if (idToken.isNullOrBlank()) {
                GooglePickerOutcome.Failed("Google ID token tidak tersedia")
            } else {
                GooglePickerOutcome.Success(
                    GoogleSignInCredentialResult(
                        idToken = idToken,
                        email = account.email,
                        displayName = account.displayName,
                        photoUrl = account.photoUrl?.toString(),
                    ),
                )
            }
        } catch (e: ApiException) {
            if (e.statusCode == CommonStatusCodes.CANCELED || e.statusCode == 12501) {
                GooglePickerOutcome.Cancelled
            } else {
                GooglePickerOutcome.Failed("Google Sign-In gagal (kode ${e.statusCode})")
            }
        } catch (t: Throwable) {
            GooglePickerOutcome.Failed(t.message ?: "Google Sign-In error")
        }
    }

    @Suppress("DEPRECATION")
    suspend fun signOutClients(activity: Activity) {
        val credentialManager = CredentialManager.create(activity)
        runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
        runCatching { GoogleSignIn.getClient(activity, gso).signOut().awaitTask() }
    }
}
