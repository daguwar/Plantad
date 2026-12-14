package com.daguwar.plantad.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.daguwar.plantad.PlantadApp
import com.daguwar.plantad.ui.addedit.AddEditPlantViewModel
import com.daguwar.plantad.ui.backup.BackupViewModel
import com.daguwar.plantad.ui.plantdetail.PlantDetailViewModel
import com.daguwar.plantad.ui.plantlist.PlantListViewModel

class AppViewModelFactory(
    private val app: PlantadApp,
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
