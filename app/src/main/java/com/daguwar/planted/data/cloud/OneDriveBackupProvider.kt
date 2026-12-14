package com.daguwar.planted.data.cloud

import android.app.Activity
import com.daguwar.planted.R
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
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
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
        app(activityProvider()).getCurrentAccount()?.currentAccount != null
    } catch (e: Exception) {
        false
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
        app(activityProvider()).signOut()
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

    override suspend fun uploadBackup(fileName: String, content: ByteArray) {
        withContext(Dispatchers.IO) {
            val token = accessToken(activityProvider())
            val encodedName = URLEncoder.encode(fileName, "UTF-8")
            val connection = graphRequest(
                "https://graph.microsoft.com/v1.0/me/drive/special/approot:/$encodedName:/content",
                "PUT",
                token
            )
            connection.outputStream.use { it.write(content) }
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("OneDrive upload failed with HTTP $code")
            }
        }
    }

    override suspend fun downloadLatestBackup(fileNamePrefix: String): ByteArray? {
        return withContext(Dispatchers.IO) {
            val token = accessToken(activityProvider())
            val listConnection = graphRequest(
                "https://graph.microsoft.com/v1.0/me/drive/special/approot/children?\$select=id,name,createdDateTime",
                "GET",
                token
            )
            val listJson = JSONObject(listConnection.inputStream.bufferedReader().readText())
            val value = listJson.getJSONArray("value")
            val candidates = (0 until value.length())
                .map { value.getJSONObject(it) }
                .filter { it.getString("name").startsWith(fileNamePrefix) }
                .sortedByDescending { it.getString("createdDateTime") }
            val latest = candidates.firstOrNull() ?: return@withContext null
            val downloadConnection = graphRequest(
                "https://graph.microsoft.com/v1.0/me/drive/items/${latest.getString("id")}/content",
                "GET",
                token
            )
            downloadConnection.inputStream.use { it.readBytes() }
        }
    }

    private fun graphRequest(urlString: String, method: String, token: String): HttpURLConnection {
        val connection = URL(urlString).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.connectTimeout = 20000
        connection.readTimeout = 20000
        return connection
    }

    companion object {
        const val SCOPE = "Files.ReadWrite"
        const val AUTHORITY = "https://login.microsoftonline.com/common"
    }
}
