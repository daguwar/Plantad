package com.daguwar.planted.data.cloud

import android.app.Activity
import com.daguwar.planted.R
import com.microsoft.graph.requests.GraphServiceClient
import com.microsoft.identity.client.AuthenticationCallback
import com.microsoft.identity.client.IAccount
import com.microsoft.identity.client.IAuthenticationResult
import com.microsoft.identity.client.ISingleAccountPublicClientApplication
import com.microsoft.identity.client.PublicClientApplication
import com.microsoft.identity.client.SilentAuthenticationCallback
import com.microsoft.identity.client.exception.MsalException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class OneDriveBackupProvider(
    private val activityProvider: () -> Activity
) : CloudBackupProvider {

    override val type = CloudProviderType.ONEDRIVE

    private var app: ISingleAccountPublicClientApplication? = null

    private fun app(activity: Activity): ISingleAccountPublicClientApplication {
        if (app == null) {
            app = PublicClientApplication.createSingleAccountPublicClientApplication(
                activity.applicationContext,
                R.raw.msal_config
            )
        }
        return app!!
    }

    private suspend fun currentAccount(activity: Activity): IAccount? = withContext(Dispatchers.IO) {
        app(activity).getCurrentAccount()?.currentAccount
    }

    override fun isSignedIn(): Boolean = try {
        currentAccountBlocking()
    } catch (e: Exception) {
        false
    }

    private fun currentAccountBlocking(): Boolean {
        val activity = activityProvider()
        val app = app(activity)
        return app.getCurrentAccount()?.currentAccount != null
    }

    override suspend fun signIn(activity: Activity): Boolean {
        if (currentAccount(activity) != null) return true
        return withContext(Dispatchers.IO) {
            suspendCancellableCoroutine { cont ->
                app(activity).acquireToken(activity, arrayOf(SCOPE), object : AuthenticationCallback {
                    override fun onSuccess(result: IAuthenticationResult) {
                        cont.resume(result.account != null)
                    }

                    override fun onError(exception: MsalException) {
                        cont.resumeWithException(exception)
                    }

                    override fun onCancel() {
                        cont.resume(false)
                    }
                })
            }
        }
    }

    override fun signOut() {
        val activity = activityProvider()
        app(activity).signOut()
    }

    private suspend fun accessToken(activity: Activity): String {
        return withContext(Dispatchers.IO) {
            suspendCancellableCoroutine { cont ->
                app(activity).acquireTokenSilentAsync(
                    arrayOf(SCOPE),
                    AUTHORITY,
                    object : SilentAuthenticationCallback {
                        override fun onSuccess(result: IAuthenticationResult) {
                            cont.resume(result.accessToken)
                        }

                        override fun onError(exception: MsalException) {
                            cont.resumeWithException(exception)
                        }
                    }
                )
            }
        }
    }

    private suspend fun graphClient(activity: Activity): GraphServiceClient<*> {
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
                .putAsync(content)
                .get()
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
        const val AUTHORITY = "https://login.microsoftonline.com/common"
    }
}
