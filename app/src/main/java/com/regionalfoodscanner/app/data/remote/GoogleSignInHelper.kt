package com.regionalfoodscanner.app.data.remote

import android.annotation.SuppressLint
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/**
 * Credential Manager helper that fetches a Google ID token for optional
 * anonymous-to-Google account linking without hardcoding any OAuth client IDs.
 *
 * Reads `default_web_client_id` generated locally from `app/google-services.json`.
 */
object GoogleSignInHelper {

    suspend fun requestGoogleIdToken(activityContext: Context): Result<String> = runCatching {
        val serverClientId = resolveWebClientId(activityContext)
            ?: error("Google Sign-In not configured yet. Enable Google Auth in Firebase and refresh google-services.json.")

        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(serverClientId)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val credentialManager = CredentialManager.create(activityContext)
        val response = credentialManager.getCredential(
            request = request,
            context = activityContext,
        )
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            GoogleIdTokenCredential.createFrom(credential.data).idToken
        } else {
            error("Selected credential is not a Google ID token.")
        }
    }

    @SuppressLint("DiscouragedApi")
    private fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (resId == 0) return null
        return context.getString(resId).takeIf { it.isNotBlank() }
    }
}
