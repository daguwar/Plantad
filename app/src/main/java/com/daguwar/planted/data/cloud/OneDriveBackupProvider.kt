package com.daguwar.planted.data.cloud

import android.app.Activity
import com.daguwar.planted.R
import com.google.android.gms.tasks.Tasks
import com.microsoft.graph.serviceclient.GraphServiceClient
import com.microsoft.identity.client.AuthenticationCallback
import com.microsoft.identity.client.IAccount
import com.microsoft.identity.client.IAuthenticationResult
import com.microsoft.identity.client.IPublicClientApplication
import com.microsoft.identity.client.PublicClientApplication
import com.microsoft.identity.client.exception.MsalClientException
import com.microsoft.identity.client.exception.MsalException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class OneDriveBackupProvider(
    private val activityProvider: () -> Activity
) : CloudBackupProvider {

    override val type = CloudProviderType.ONEDRIVE

    private var pca: IPublicClientApplication? = null

    private fun pca(activity: Activity): IPublicClientApplication {
        if (pca == null) {
            pca = PublicClientApplication.create(activity.applicationContext, R.raw.msal_config)
        }
        return pca!!
    }

    private suspend fun account(activity: Activity): IAccount? = withContext(Dispatchers.IO) {
        val client = pca(activity)
        val accounts = Tasks.await(client.getAccounts())
        if (accounts.isNotEmpty()) return@withContext accounts.first()
        suspendCancellableCoroutine { cont ->
            client.acquireToken(activity, arrayOf(SCOPE), object : AuthenticationCallback {
                override fun onSuccess(result: IAuthenticationResult) {
                    cont.resume(result.account)
                }

                override fun onError(exception: MsalException) {
                    cont.resumeWithException(exception)
                }

                override fun onCancel() {
                    cont.resumeWithException(MsalClientException("cancelled", "Sign-in cancelled"))
                }
            })
        }
    }

    override fun isSignedIn(): Boolean = try {
        runBlocking { Tasks.await(pca(activityProvider()).getAccounts()).isNotEmpty() }
    } catch (e: Exception) {
        false
    }

    override suspend fun signIn(activity: Activity): Boolean = try {
        account(activity) != null
    } catch (e: Exception) {
        false
    }

    override fun signOut() {
        val activity = activityProvider()
        runBlocking {
            val client = pca(activity)
            val account = Tasks.await(client.getAccounts()).firstOrNull() ?: return@runBlocking
            Tasks.await(client.removeAccount(account))
        }
    }

    private suspend fun accessToken(activity: Activity): String {
        val client = pca(activity)
        val acc = account(activity) ?: throw IllegalStateException("Not signed in to OneDrive")
        return suspendCancellableCoroutine { cont ->
            client.acquireTokenSilentAsync(arrayOf(SCOPE), acc, object : AuthenticationCallback {
                override fun onSuccess(result: IAuthenticationResult) {
                    cont.resume(result.accessToken)
                }

                override fun onError(exception: MsalException) {
                    cont.resumeWithException(exception)
                }

                override fun onCancel() {
                    cont.resumeWithException(MsalClientException("cancelled", "Token acquisition cancelled"))
                }
            })
        }
    }

    private suspend fun graphClient(activity: Activity): GraphServiceClient {
        val token = accessToken(activity)
        return GraphServiceClient.Builder
            .authenticationProvider { request ->
                request.headers.add("Authorization", "Bearer $token")
            }
            .buildClient()
    }

    override suspend fun uploadBackup(fileName: String, content: ByteArray) {
        withContext(Dispatchers.IO) {
            val graph = graphClient(activityProvider())
            graph.me().drive().special().approot()
                .itemWithPath(fileName)
                .content()
                .buildRequest()
                .put(ByteArrayInputStream(content))
        }
    }

    override suspend fun downloadLatestBackup(fileNamePrefix: String): ByteArray? {
        return withContext(Dispatchers.IO) {
            val graph = graphClient(activityProvider())
            val children = graph.me().drive().special().approot()
                .children()
                .buildRequest()
                .get()
            val candidates = children.currentPage
                .filter { it.name != null && it.name.startsWith(fileNamePrefix) }
                .sortedByDescending { it.createdDateTime }
            val latest = candidates.firstOrNull() ?: return@withContext null
            graph.me().drive().items(latest.id)
                .content()
                .buildRequest()
                .get()
                .use { it.readBytes() }
        }
    }

    companion object {
        const val SCOPE = "Files.ReadWrite"
    }
}
