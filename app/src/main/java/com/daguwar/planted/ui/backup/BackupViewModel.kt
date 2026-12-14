package com.daguwar.planted.ui.backup

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daguwar.planted.data.repository.BackupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BackupViewModel(private val backupRepository: BackupRepository) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _shareIntent = MutableStateFlow<Intent?>(null)
    val shareIntent: StateFlow<Intent?> = _shareIntent.asStateFlow()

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

    fun clearMessage() {
        _message.value = null
    }
}
