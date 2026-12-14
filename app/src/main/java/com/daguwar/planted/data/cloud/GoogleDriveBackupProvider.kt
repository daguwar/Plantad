package com.daguwar.planted.data.cloud

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.client.extensions.android.http.AndroidHttp
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.client.http.InputStreamContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import kotlin.coroutines.resume

class GoogleDriveBackupProvider(
    private val context: Context,
    private val oauthClientId: String
) : CloudBackupProvider {

    override val type = CloudProviderType.GOOGLE_DRIVE

    private var pendingSignIn: kotlin.coroutines.Continuation<GoogleSignInAccount?>? = null

    private val signInClient: GoogleSignInClient by lazy {
        val builder = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DriveScopes.DRIVE_FILE))
        if (oauthClientId.isNotBlank()) {
            builder.requestIdToken(oauthClientId)
        }
        GoogleSignIn.getClient(context, builder.build())
    }

    override fun isSignedIn(): Boolean =
        GoogleSignIn.getLastSignedInAccount(context) != null

    override suspend fun signIn(activity: Activity): Boolean {
        val account = GoogleSignIn.getLastSignedInAccount(context)
        if (account != null) return true
        return suspendCancellableCoroutine { cont ->
            pendingSignIn = object : kotlin.coroutines.Continuation<GoogleSignInAccount?> {
                override val context = cont.context
                override fun resumeWith(result: Result<GoogleSignInAccount?>) {
                    cont.resumeWith(Result.success(result.getOrNull()))
                }
            }
            @Suppress("DEPRECATION")
            activity.startActivityForResult(
                signInClient.signInIntent,
                CloudBackupProvider.RC_GOOGLE_SIGN_IN
            )
        }
    }

    fun completeSignIn(data: Intent?): Boolean {
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        val account = try {
            task.result
        } catch (e: Exception) {
            null
        }
        pendingSignIn?.resume(account)
        pendingSignIn = null
        return account != null
    }

    override fun signOut() {
        signInClient.signOut()
    }

    private suspend fun driveService(): Drive = withContext(Dispatchers.IO) {
        val account = GoogleSignIn.getLastSignedInAccount(context)
            ?: throw IllegalStateException("Not signed in to Google Drive")
        val credential = GoogleAccountCredential
            .usingOAuth2(context, listOf(DriveScopes.DRIVE_FILE))
            .setSelectedAccountName(account.email)
        Drive.Builder(
            AndroidHttp.newCompatibleTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        ).setApplicationName("Planted").build()
    }

    override suspend fun uploadBackup(fileName: String, content: ByteArray) {
        withContext(Dispatchers.IO) {
            val drive = driveService()
            val metadata = com.google.api.services.drive.model.File().apply {
                name = fileName
                parents = listOf("appDataFolder")
            }
            val mediaContent = InputStreamContent("application/json", ByteArrayInputStream(content))
            drive.files().create(metadata, mediaContent)
                .setFields("id,name,createdTime")
                .execute()
        }
    }

    override suspend fun downloadLatestBackup(fileNamePrefix: String): ByteArray? {
        return withContext(Dispatchers.IO) {
            val drive = driveService()
            val result = drive.files().list()
                .setQ("name contains '$fileNamePrefix' and 'appDataFolder' in parents and trashed = false")
                .setSpaces("appDataFolder")
                .setOrderBy("createdTime desc")
                .setFields("files(id,name,createdTime)")
                .execute()
            val file = result.files.firstOrNull() ?: return@withContext null
            drive.files().get(file.id).executeMediaAsInputStream().use { it.readBytes() }
        }
    }
}
