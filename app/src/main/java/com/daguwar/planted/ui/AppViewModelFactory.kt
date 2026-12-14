package com.daguwar.planted.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.daguwar.planted.PlantedApp
import com.daguwar.planted.ui.addedit.AddEditPlantViewModel
import com.daguwar.planted.ui.backup.BackupViewModel
import com.daguwar.planted.ui.plantdetail.PlantDetailViewModel
import com.daguwar.planted.ui.plantlist.PlantListViewModel

class AppViewModelFactory(
    private val app: PlantedApp,
    private val handle: SavedStateHandle? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val savedHandle = handle ?: SavedStateHandle()
        return when {
            modelClass.isAssignableFrom(PlantListViewModel::class.java) ->
                PlantListViewModel(app.plantRepository) as T
            modelClass.isAssignableFrom(PlantDetailViewModel::class.java) ->
                PlantDetailViewModel(app.plantRepository, savedHandle, app.photoStore) as T
            modelClass.isAssignableFrom(AddEditPlantViewModel::class.java) ->
                AddEditPlantViewModel(app.plantRepository, savedHandle) as T
            modelClass.isAssignableFrom(BackupViewModel::class.java) ->
                BackupViewModel(app.backupRepository, app.safBackupRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }
}
