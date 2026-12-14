package com.daguwar.planted.data.cloud

import android.app.Activity
import android.content.Context
import android.content.Intent

class CloudBackupManager(
    context: Context,
    googleOauthClientId: String,
    private val activityProvider: () -> Activity
) {
    private val googleDrive = GoogleDriveBackupProvider(context.applicationContext, googleOauthClientId)
    private val oneDrive = OneDriveBackupProvider(activityProvider)

    val providers: List<CloudBackupProvider> = listOf(googleDrive, oneDrive)

    fun provider(type: CloudProviderType): CloudBackupProvider =
        providers.first { it.type == type }

    fun handleActivityResult(requestCode: Int, data: Intent?) {
        if (CloudBackupProvider.onActivityResult(requestCode, data)) {
            googleDrive.completeSignIn(data)
        }
    }
}
