package com.regionalfoodscanner.app.data.remote

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await
import kotlin.getValue

/**
 * Handles silent anonymous authentication on launch and optional Google Sign-In linking.
 * Preserves the user's UID when upgrading from anonymous to a linked Google account.
 */
class FirebaseAuthManager {

    private val auth by lazy { FirebaseAuth.getInstance() }

    val currentUser: FirebaseUser?
        get() = runCatching { auth.currentUser }.getOrNull()

    val currentUid: String?
        get() = currentUser?.uid

    val isAnonymous: Boolean
        get() = currentUser?.isAnonymous == true

    suspend fun ensureSignedInAnonymously(): Result<String> = runCatching {
        val existing = auth.currentUser
        if (existing != null) return@runCatching existing.uid
        val result = auth.signInAnonymously().await()
        result.user?.uid ?: error("Anonymous sign-in completed without a Firebase user.")
    }

    suspend fun linkWithGoogleIdToken(googleIdToken: String): Result<FirebaseUser> = runCatching {
        require(googleIdToken.isNotBlank()) { "Google ID token must not be blank." }
        val user = auth.currentUser ?: auth.signInAnonymously().await().user
            ?: error("No active Firebase user to link.")
        val credential = GoogleAuthProvider.getCredential(googleIdToken, null)
        user.linkWithCredential(credential).await().user
            ?: error("Google account linking returned a null user.")
    }
}
