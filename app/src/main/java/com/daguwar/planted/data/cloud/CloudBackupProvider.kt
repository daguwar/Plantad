package com.daguwar.planted.data.cloud

import android.app.Activity
import android.content.Intent

interface CloudBackupProvider {
    val type: CloudProviderType

    fun isSignedIn(): Boolean

    suspend fun signIn(activity: Activity): Boolean

    fun signOut()

    suspend fun uploadBackup(fileName: String, content: ByteArray)

    suspend fun downloadLatestBackup(fileNamePrefix: String): ByteArray?

    companion object {
        const val RC_GOOGLE_SIGN_IN = 4001

        fun onActivityResult(requestCode: Int, data: Intent?): Boolean {
            return requestCode == RC_GOOGLE_SIGN_IN && data != null
        }
    }
}
