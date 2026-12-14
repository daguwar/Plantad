package com.daguwar.plantad.ui.backup

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daguwar.plantad.data.repository.BackupRepository
import com.daguwar.plantad.data.repository.SafBackupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BackupViewModel(
    private val backupRepository: BackupRepository,
    private val safBackupRepository: SafBackupRepository
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _shareIntent = MutableStateFlow<Intent?>(null)
    val shareIntent: StateFlow<Intent?> = _shareIntent.asStateFlow()

    private val _folderName = MutableStateFlow<String?>(null)
    val folderName: StateFlow<String?> = _folderName.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    init {
        refreshFolder()
    }

    private fun refreshFolder() {
        _folderName.value = safBackupRepository.folderDisplayName()
    }

    fun pickFolderIntent(): Intent = safBackupRepository.pickFolderIntent()

    fun onFolderPicked(uri: Uri?) {
        if (uri != null) {
            safBackupRepository.saveFolderUri(uri)
            _message.value = "Backup folder set."
        }
        refreshFolder()
    }

    fun clearFolder() {
        safBackupRepository.clearFolder()
        refreshFolder()
        _message.value = "Backup folder removed."
    }

    fun saveToFolder() {
        viewModelScope.launch {
            _busy.value = true
            val name = safBackupRepository.saveBackupToFolder()
            _busy.value = false
            _message.value = if (name != null) {
                "Backup saved as $name."
            } else {
                "No backup folder chosen yet."
            }
        }
    }

    fun restoreLatestFromFolder() {
        viewModelScope.launch {
            _busy.value = true
            _message.value = safBackupRepository.restoreLatest()
            _busy.value = false
        }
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
            val imported = backupRepository.importJson(uri)
            _message.value = if (imported.isNotEmpty()) "Imported ${imported.size} plant(s)." else "No plants found in file."
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
