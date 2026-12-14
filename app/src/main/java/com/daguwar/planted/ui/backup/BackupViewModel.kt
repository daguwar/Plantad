package com.daguwar.planted.ui.backup

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daguwar.planted.data.cloud.CloudBackupManager
import com.daguwar.planted.data.cloud.CloudProviderType
import com.daguwar.planted.data.repository.BackupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class BackupViewModel(
    private val backupRepository: BackupRepository,
    private val cloudBackupManager: CloudBackupManager
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _shareIntent = MutableStateFlow<Intent?>(null)
    val shareIntent: StateFlow<Intent?> = _shareIntent.asStateFlow()

    private val _providerStatus = MutableStateFlow(
        cloudBackupManager.providers.associate { it.type to providerStatus(it.type) }
    )
    val providerStatus: StateFlow<Map<CloudProviderType, String>> = _providerStatus.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private fun providerStatus(type: CloudProviderType): String {
        val provider = cloudBackupManager.provider(type)
        return if (provider.isSignedIn()) "Signed in" else "Not signed in"
    }

    private fun refreshStatus() {
        _providerStatus.value = cloudBackupManager.providers.associate { it.type to providerStatus(it.type) }
    }

    fun export() {
        viewModelScope.launch {
            val file = backupRepository.exportJson()
            _shareIntent.value = backupRepository.shareIntent(file)
        }
    }

    fun onShareHandled() {
        _shareIntent.value = null
    }

    fun import(uri: Uri) {
        viewModelScope.launch {
            val count = backupRepository.importJson(uri)
            _message.value = if (count > 0) "Imported $count plant(s)." else "No plants found in file."
        }
    }

    fun signIn(activity: Activity, type: CloudProviderType) {
        viewModelScope.launch {
            _busy.value = true
            val ok = try {
                cloudBackupManager.provider(type).signIn(activity)
            } catch (e: Exception) {
                false
            }
            _busy.value = false
            refreshStatus()
            _message.value = if (ok) "Signed in to ${type.label}." else "Sign-in to ${type.label} failed or was cancelled."
        }
    }

    fun signOut(type: CloudProviderType) {
        cloudBackupManager.provider(type).signOut()
        refreshStatus()
        _message.value = "Signed out of ${type.label}."
    }

    fun uploadToCloud(activity: Activity, type: CloudProviderType) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val file = backupRepository.exportJson()
                cloudBackupManager.provider(type).uploadBackup(file.name, file.readBytes())
                _message.value = "Backup uploaded to ${type.label}."
            } catch (e: Exception) {
                _message.value = "Upload to ${type.label} failed: ${e.message}"
            }
            _busy.value = false
        }
    }

    fun restoreFromCloud(activity: Activity, type: CloudProviderType) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val bytes = cloudBackupManager.provider(type).downloadLatestBackup("planted-backup")
                if (bytes == null) {
                    _message.value = "No backup found on ${type.label}."
                } else {
                    val file = File(activity.cacheDir, "planted-restore.json")
                    file.writeBytes(bytes)
                    val uri = FileProvider.getUriForFile(
                        activity,
                        "com.daguwar.planted.fileprovider",
                        file
                    )
                    val count = backupRepository.importJson(uri)
                    _message.value = "Restored $count plant(s) from ${type.label}."
                }
            } catch (e: Exception) {
                _message.value = "Restore from ${type.label} failed: ${e.message}"
            }
            _busy.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
