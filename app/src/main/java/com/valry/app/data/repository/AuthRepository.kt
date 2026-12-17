package com.valry.app.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.valry.app.core.util.GreetingHelper
import com.valry.app.core.util.awaitTask
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.remote.CloudSyncManager
import com.valry.app.data.remote.GoogleSignInCredentialResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class AuthMode {
    LOGIN,
    SIGN_UP,
}

@Immutable
data class AuthenticatedUserProfile(
    val uid: String,
    val email: String,
    val displayName: String,
    val googleDefaultNickname: String,
    val photoUrl: String,
    val onboardingCompleted: Boolean,
)

sealed interface AuthStage {
    data class Unauthenticated(
        val canContinueLocalOffline: Boolean = false,
    ) : AuthStage

    data class Onboarding(
        val profile: AuthenticatedUserProfile,
    ) : AuthStage

    data class Authenticated(
        val profile: AuthenticatedUserProfile?,
        val isLocalOfflineGuest: Boolean = false,
    ) : AuthStage
}

sealed interface AuthError {
    data class UnregisteredEmail(val email: String) : AuthError
    data class NonGmailAccount(val email: String) : AuthError
    data object NetworkUnavailable : AuthError
    data object PermissionDeniedRulesMissing : AuthError
    data class Generic(val message: String) : AuthError
}

sealed interface AuthOperationResult {
    data class Success(
        val profile: AuthenticatedUserProfile,
        val enteredOnboarding: Boolean,
    ) : AuthOperationResult

    data class Failure(val error: AuthError) : AuthOperationResult
}

@Singleton
class AuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val cloudSyncManager: CloudSyncManager,
    private val transactionDao: TransactionDao,
) {
    private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    private val sessionPrefs by lazy {
        context.getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE)
    }

    private val _authStage = MutableStateFlow<AuthStage>(loadInitialStage())
    val authStage: StateFlow<AuthStage> = _authStage.asStateFlow()

    init {
        scope.launch {
            try {
                val current = _authStage.value
                if (current is AuthStage.Unauthenticated) {
                    val hasLocalTx = transactionDao.countAll() > 0
                    if (hasLocalTx) {
                        _authStage.value = AuthStage.Unauthenticated(canContinueLocalOffline = true)
                    }
                } else if (current is AuthStage.Authenticated && current.profile != null) {
                    cloudSyncManager.startForUser(
                        uid = current.profile.uid,
                        enqueueExistingLocalIfFirstLink = false,
                    )
                } else if (current is AuthStage.Onboarding) {
                    cloudSyncManager.startForUser(
                        uid = current.profile.uid,
                        enqueueExistingLocalIfFirstLink = false,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Local stage fallback stays valid if startup check hits transient error
            }
        }

        scope.launch {
            try {
                cloudSyncManager.profileUpdates.collect { update ->
                    when (val current = _authStage.value) {
                        is AuthStage.Authenticated -> {
                            val existing = current.profile ?: return@collect
                            val nextProfile = existing.copy(
                                displayName = update.displayName.ifBlank { existing.displayName },
                                photoUrl = update.photoUrl.ifBlank { existing.photoUrl },
                                onboardingCompleted = update.onboardingCompleted,
                            )
                            persistSessionProfile(nextProfile, isRegistered = true)
                            _authStage.value = current.copy(profile = nextProfile)
                        }
                        is AuthStage.Onboarding -> {
                            val nextProfile = current.profile.copy(
                                displayName = update.displayName.ifBlank { current.profile.displayName },
                                photoUrl = update.photoUrl.ifBlank { current.profile.photoUrl },
                                onboardingCompleted = update.onboardingCompleted,
                            )
                            persistSessionProfile(nextProfile, isRegistered = true)
                            _authStage.value = if (nextProfile.onboardingCompleted) {
                                AuthStage.Authenticated(profile = nextProfile, isLocalOfflineGuest = false)
                            } else {
                                AuthStage.Onboarding(profile = nextProfile)
                            }
                        }
                        else -> Unit
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Ignore transient stream failures cleanly
            }
        }
    }

    private fun loadInitialStage(): AuthStage {
        val currentUser = firebaseAuth.currentUser
        val isRegistered = sessionPrefs.getBoolean(KEY_IS_REGISTERED, false)
        if (currentUser != null && isRegistered && GreetingHelper.isValidGmailAddress(currentUser.email)) {
            val savedUid = sessionPrefs.getString(KEY_UID, null)
            if (savedUid == null || savedUid == currentUser.uid) {
                val defaultNick = sessionPrefs.getString(KEY_GOOGLE_NICKNAME, null)
                    ?: GreetingHelper.extractDefaultNickname(currentUser.displayName, currentUser.email)
                val displayName = sessionPrefs.getString(KEY_DISPLAY_NAME, null)
                    ?.ifBlank { defaultNick }
                    ?: defaultNick
                val photoUrl = sessionPrefs.getString(KEY_PHOTO_URL, null)
                    ?: currentUser.photoUrl?.toString().orEmpty()
                val onboardingCompleted = sessionPrefs.getBoolean(KEY_ONBOARDING_DONE, true)
                val profile = AuthenticatedUserProfile(
                    uid = currentUser.uid,
                    email = currentUser.email.orEmpty(),
                    displayName = displayName,
                    googleDefaultNickname = defaultNick,
                    photoUrl = photoUrl,
                    onboardingCompleted = onboardingCompleted,
                )
                return if (onboardingCompleted) {
                    AuthStage.Authenticated(profile = profile, isLocalOfflineGuest = false)
                } else {
                    AuthStage.Onboarding(profile = profile)
                }
            }
        }

        if (sessionPrefs.getBoolean(KEY_LOCAL_GUEST_MODE, false)) {
            return AuthStage.Authenticated(profile = null, isLocalOfflineGuest = true)
        }
        return AuthStage.Unauthenticated(canContinueLocalOffline = false)
    }

    suspend fun authenticateWithGoogle(
        credential: GoogleSignInCredentialResult,
        mode: AuthMode,
    ): AuthOperationResult {
        val credEmail = credential.email
        if (credEmail != null && !GreetingHelper.isValidGmailAddress(credEmail)) {
            return AuthOperationResult.Failure(AuthError.NonGmailAccount(credEmail))
        }

        val previousLinkedUid = sessionPrefs.getString(KEY_LAST_LINKED_UID, null)

        val authResult = try {
            firebaseAuth.signInWithCredential(
                GoogleAuthProvider.getCredential(credential.idToken, null),
            ).awaitTask()
        } catch (t: Throwable) {
            return AuthOperationResult.Failure(mapThrowableToAuthError(t))
        }

        val user = authResult.user
            ?: return AuthOperationResult.Failure(AuthError.Generic("Firebase user tidak tersedia."))

        val resolvedEmail = user.email ?: credEmail.orEmpty()
        if (!GreetingHelper.isValidGmailAddress(resolvedEmail)) {
            runCatching { user.delete().awaitTask() }
            firebaseAuth.signOut()
            return AuthOperationResult.Failure(AuthError.NonGmailAccount(resolvedEmail))
        }

        val fullName = user.displayName ?: credential.displayName
        val defaultNickname = GreetingHelper.extractDefaultNickname(fullName, resolvedEmail)
        val photoUrl = user.photoUrl?.toString() ?: credential.photoUrl.orEmpty()
        val userDocRef = firestore.collection(CloudSyncManager.COL_USERS).document(user.uid)

        val remoteDoc = try {
            userDocRef.get(Source.SERVER).awaitTask()
        } catch (t: Throwable) {
            firebaseAuth.signOut()
            return AuthOperationResult.Failure(mapThrowableToAuthError(t))
        }

        if (mode == AuthMode.LOGIN && !remoteDoc.exists()) {
            // Do not leave an orphan Firebase Auth user behind on rejected login.
            runCatching { user.delete().awaitTask() }
            firebaseAuth.signOut()
            clearSessionPrefs(preserveLastLinkedUid = true)
            return AuthOperationResult.Failure(AuthError.UnregisteredEmail(resolvedEmail))
        }

        val now = System.currentTimeMillis()
        val profile: AuthenticatedUserProfile
        val enteredOnboarding: Boolean

        if (!remoteDoc.exists()) {
            // First-time Sign Up: initialize cloud user profile and start Onboarding.
            val userPayload = mapOf(
                "uid" to user.uid,
                "email" to resolvedEmail,
                "displayName" to defaultNickname,
                "googleFullName" to fullName.orEmpty(),
                "photoUrl" to photoUrl,
                "onboardingCompleted" to false,
                "registeredAtMillis" to now,
                "lastLoginAtMillis" to now,
                "updatedAtMillis" to now,
            )
            try {
                userDocRef.set(userPayload, SetOptions.merge()).awaitTask()
            } catch (t: Throwable) {
                firebaseAuth.signOut()
                return AuthOperationResult.Failure(mapThrowableToAuthError(t))
            }

            profile = AuthenticatedUserProfile(
                uid = user.uid,
                email = resolvedEmail,
                displayName = defaultNickname,
                googleDefaultNickname = defaultNickname,
                photoUrl = photoUrl,
                onboardingCompleted = false,
            )
            enteredOnboarding = true
        } else {
            val cloudDisplayName = remoteDoc.getString("displayName").orEmpty().trim()
            val onboardingDone = remoteDoc.getBoolean("onboardingCompleted") ?: true
            val resolvedName = cloudDisplayName.ifBlank { defaultNickname }

            try {
                userDocRef.set(
                    mapOf(
                        "uid" to user.uid,
                        "email" to resolvedEmail,
                        "googleFullName" to fullName.orEmpty(),
                        "photoUrl" to photoUrl,
                        "lastLoginAtMillis" to now,
                        "updatedAtMillis" to now,
                    ),
                    SetOptions.merge(),
                ).awaitTask()
            } catch (_: Throwable) {
                // Non-fatal metadata refresh failure; proceed with verified cloud profile.
            }

            profile = AuthenticatedUserProfile(
                uid = user.uid,
                email = resolvedEmail,
                displayName = resolvedName,
                googleDefaultNickname = defaultNickname,
                photoUrl = photoUrl,
                onboardingCompleted = onboardingDone,
            )
            enteredOnboarding = !onboardingDone
        }

        val shouldLinkExistingLocal = previousLinkedUid == null || previousLinkedUid == user.uid
        persistSessionProfile(profile, isRegistered = true)
        cloudSyncManager.startForUser(
            uid = user.uid,
            enqueueExistingLocalIfFirstLink = shouldLinkExistingLocal,
        )

        _authStage.value = if (enteredOnboarding) {
            AuthStage.Onboarding(profile = profile)
        } else {
            AuthStage.Authenticated(profile = profile, isLocalOfflineGuest = false)
        }

        return AuthOperationResult.Success(
            profile = profile,
            enteredOnboarding = enteredOnboarding,
        )
    }

    suspend fun updateDisplayName(newDisplayName: String) {
        val current = _authStage.value
        val activeProfile = when (current) {
            is AuthStage.Authenticated -> current.profile
            is AuthStage.Onboarding -> current.profile
            is AuthStage.Unauthenticated -> null
        } ?: return

        val cleaned = newDisplayName.trim().take(40).ifBlank { activeProfile.googleDefaultNickname }
        val updated = activeProfile.copy(displayName = cleaned)
        persistSessionProfile(updated, isRegistered = true)

        _authStage.value = when (current) {
            is AuthStage.Authenticated -> current.copy(profile = updated)
            is AuthStage.Onboarding -> current.copy(profile = updated)
            is AuthStage.Unauthenticated -> current
        }

        cloudSyncManager.queueProfileSync(displayName = cleaned)
    }

    suspend fun markOnboardingCompleted(finalDisplayName: String) {
        val current = _authStage.value
        val activeProfile = when (current) {
            is AuthStage.Onboarding -> current.profile
            is AuthStage.Authenticated -> current.profile
            is AuthStage.Unauthenticated -> null
        } ?: return

        val cleaned = finalDisplayName.trim().take(40).ifBlank { activeProfile.googleDefaultNickname }
        val updated = activeProfile.copy(
            displayName = cleaned,
            onboardingCompleted = true,
        )
        persistSessionProfile(updated, isRegistered = true)
        _authStage.value = AuthStage.Authenticated(profile = updated, isLocalOfflineGuest = false)
        cloudSyncManager.queueProfileSync(displayName = cleaned, onboardingCompleted = true)
    }

    suspend fun continueOfflineAsLocalGuest() {
        sessionPrefs.edit { putBoolean(KEY_LOCAL_GUEST_MODE, true) }
        _authStage.value = AuthStage.Authenticated(profile = null, isLocalOfflineGuest = true)
    }

    suspend fun openAuthScreenFromGuestMode() {
        sessionPrefs.edit { putBoolean(KEY_LOCAL_GUEST_MODE, false) }
        val hasLocalTx = transactionDao.countAll() > 0
        _authStage.value = AuthStage.Unauthenticated(canContinueLocalOffline = hasLocalTx)
    }

    suspend fun signOut() {
        cloudSyncManager.stopAndClearForSignOut()
        firebaseAuth.signOut()
        clearSessionPrefs(preserveLastLinkedUid = false)
        _authStage.value = AuthStage.Unauthenticated(canContinueLocalOffline = false)
    }

    private fun persistSessionProfile(
        profile: AuthenticatedUserProfile,
        isRegistered: Boolean,
    ) {
        sessionPrefs.edit {
            putString(KEY_UID, profile.uid)
            putString(KEY_LAST_LINKED_UID, profile.uid)
            putString(KEY_EMAIL, profile.email)
            putString(KEY_DISPLAY_NAME, profile.displayName)
            putString(KEY_GOOGLE_NICKNAME, profile.googleDefaultNickname)
            putString(KEY_PHOTO_URL, profile.photoUrl)
            putBoolean(KEY_ONBOARDING_DONE, profile.onboardingCompleted)
            putBoolean(KEY_IS_REGISTERED, isRegistered)
            putBoolean(KEY_LOCAL_GUEST_MODE, false)
        }
    }

    private fun clearSessionPrefs(preserveLastLinkedUid: Boolean) {
        val lastUid = sessionPrefs.getString(KEY_LAST_LINKED_UID, null)
        sessionPrefs.edit {
            clear()
            if (preserveLastLinkedUid && lastUid != null) {
                putString(KEY_LAST_LINKED_UID, lastUid)
            }
        }
    }

    private fun mapThrowableToAuthError(t: Throwable): AuthError {
        if (t is FirebaseFirestoreException) {
            return when (t.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> AuthError.PermissionDeniedRulesMissing
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                -> AuthError.NetworkUnavailable
                else -> AuthError.Generic(t.localizedMessage ?: "Firestore error (${t.code})")
            }
        }
        val msg = t.message.orEmpty()
        if (msg.contains("network", ignoreCase = true) ||
            msg.contains("offline", ignoreCase = true) ||
            msg.contains("Unable to resolve host", ignoreCase = true)
        ) {
            return AuthError.NetworkUnavailable
        }
        return AuthError.Generic(msg.ifBlank { "Autentikasi gagal, silakan coba lagi." })
    }

    companion object {
        private const val PREFS_SESSION = "valry_auth_session"
        private const val KEY_UID = "uid"
        private const val KEY_LAST_LINKED_UID = "last_linked_uid"
        private const val KEY_EMAIL = "email"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_GOOGLE_NICKNAME = "google_default_nickname"
        private const val KEY_PHOTO_URL = "photo_url"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_IS_REGISTERED = "is_registered_session"
        private const val KEY_LOCAL_GUEST_MODE = "local_offline_guest"
    }
}
