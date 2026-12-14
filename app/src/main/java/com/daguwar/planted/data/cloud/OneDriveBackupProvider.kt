package com.daguwar.planted.data.cloud

import android.app.Activity
import com.daguwar.planted.R
import com.microsoft.graph.models.DriveItem
import com.microsoft.graph.serviceclient.GraphServiceClient
import com.microsoft.identity.client.AuthenticationCallback
import com.microsoft.identity.client.IAccount
import com.microsoft.identity.client.IAuthenticationResult
import com.microsoft.identity.client.MsalException
import com.microsoft.identity.client.PublicClientApplication
import com.microsoft.identity.client.exception.MsalClientException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class OneDriveBackupProvider(
    private val activityContext: () -> Activity
) : CloudBackupProvider {

    override val type = CloudProviderType.ONEDRIVE

    private var pca: PublicClientApplication? = null

    private fun pca(activity: Activity): PublicClientApplication {
        if (pca == null) {
            pca = PublicClientApplication.create(activity.applicationContext, R.raw.msal_config)
        }
        return pca!!
    }

    private suspend fun account(activity: Activity): IAccount? = withContext(Dispatchers.IO) {
        val client = pca(activity)
        val accounts = client.accounts
        if (accounts.isNotEmpty()) return@withContext accounts[0]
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
        val client = pca(activityContext())
        client.accounts.isNotEmpty()
    } catch (e: Exception) {
        false
    }

    override suspend fun signIn(activity: Activity): Boolean = try {
        account(activity) != null
    } catch (e: Exception) {
        false
    }

    override fun signOut() {
        val client = pca?.accounts?.firstOrNull() ?: return
        pca?.remove(client)
    }

    private suspend fun graphClient(activity: Activity): GraphServiceClient<*> {
        val client = pca(activity)
        val acc = account(activity) ?: throw IllegalStateException("Not signed in to OneDrive")
        val result = suspendCancellableCoroutine<IAuthenticationResult> { cont ->
            client.acquireTokenSilentAsync(arrayOf(SCOPE), acc, object : AuthenticationCallback {
                override fun onSuccess(result: IAuthenticationResult) {
                    cont.resume(result)
                }

                override fun onError(exception: MsalException) {
                    cont.resumeWithException(exception)
                }

                override fun onCancel() {
                    cont.resumeWithException(MsalClientException("cancelled", "Token acquisition cancelled"))
                }
            })
        }
        return GraphServiceClient.Builder
            .authenticationProvider { request -> request.addHeader("Authorization", "Bearer ${result.accessToken}") }
            .buildClient()
    }

    override suspend fun uploadBackup(fileName: String, content: ByteArray) {
        withContext(Dispatchers.IO) {
            val graph = graphClient(activityContext())
            graph.me().drive().special().approot()
                .itemWithPath(fileName)
                .content()
                .buildRequest()
                .put(ByteArrayInputStream(content))
        }
    }

    override suspend fun downloadLatestBackup(fileNamePrefix: String): ByteArray? {
        return withContext(Dispatchers.IO) {
            val graph = graphClient(activityContext())
            val children = graph.me().drive().special().approot()
                .children()
                .buildRequest()
                .get()
            val candidates: List<DriveItem> = children.currentPage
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
