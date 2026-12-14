package com.daguwar.planted.data.cloud

import android.app.Activity
import com.daguwar.planted.R
import com.microsoft.graph.serviceclient.GraphServiceClient
import com.microsoft.identity.client.AcquireTokenParameters
import com.microsoft.identity.client.AcquireTokenSilentParameters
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
        val accounts = client.getAccounts()
        if (accounts.isNotEmpty()) return@withContext accounts.first()
        suspendCancellableCoroutine { cont ->
            val params = AcquireTokenParameters.Builder()
                .startAuthorizationFromActivity(activity)
                .withScopes(listOf(SCOPE))
                .withCallback(object : AuthenticationCallback {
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
                .build()
            client.acquireToken(params)
        }
    }

    override fun isSignedIn(): Boolean = try {
        runBlocking { pca(activityProvider()).getAccounts().isNotEmpty() }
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
            val account = client.getAccounts().firstOrNull() ?: return@runBlocking
            client.removeAccount(account)
        }
    }

    private suspend fun graphClient(activity: Activity): GraphServiceClient {
        val client = pca(activity)
        val acc = account(activity) ?: throw IllegalStateException("Not signed in to OneDrive")
        val result = suspendCancellableCoroutine<IAuthenticationResult> { cont ->
            val params = AcquireTokenSilentParameters.Builder()
                .fromAccount(acc)
                .withScopes(listOf(SCOPE))
                .forceRefresh(false)
                .withCallback(object : AuthenticationCallback {
                    override fun onSuccess(authResult: IAuthenticationResult) {
                        cont.resume(authResult)
                    }

                    override fun onError(exception: MsalException) {
                        cont.resumeWithException(exception)
                    }

                    override fun onCancel() {
                        cont.resumeWithException(MsalClientException("cancelled", "Token acquisition cancelled"))
                    }
                })
                .build()
            client.acquireTokenSilentAsync(params)
        }
        return GraphServiceClient.Builder
            .authenticationProvider { request ->
                request.headers.add("Authorization", "Bearer ${result.accessToken}")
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
