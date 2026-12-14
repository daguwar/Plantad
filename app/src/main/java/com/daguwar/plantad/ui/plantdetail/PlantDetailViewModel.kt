package com.daguwar.plantad.ui.plantdetail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daguwar.plantad.data.model.CareInfo
import com.daguwar.plantad.data.model.Plant
import com.daguwar.plantad.data.photo.PhotoStore
import com.daguwar.plantad.data.repository.PlantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlantDetailViewModel(
    private val repository: PlantRepository,
    handle: SavedStateHandle,
    private val photoStore: PhotoStore
) : ViewModel() {

    private val plantId: Long = handle.get<Long>("plantId") ?: 0L

    val plant: StateFlow<Plant?> = repository.observePlant(plantId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val careInfo: MutableStateFlow<CareInfo?> = MutableStateFlow(null)
    val careLoading: MutableStateFlow<Boolean> = MutableStateFlow(false)

    fun loadCareInfo(species: String) {
        if (species.isBlank()) return
        careLoading.value = true
        viewModelScope.launch {
            careInfo.value = repository.fetchCareInfo(species)
            careLoading.value = false
        }
    }

    fun waterNow() {
        viewModelScope.launch {
            plant.value?.let { repository.waterNow(it) }
        }
    }

    fun repotNow() {
        viewModelScope.launch {
            plant.value?.let { repository.repotNow(it) }
        }
    }

    fun onPhotoCaptured(uri: Uri) {
        viewModelScope.launch {
            val current = plant.value ?: return@launch
            val fileName = photoStore.saveCapturedPhoto(current.id, uri) ?: return@launch
            repository.updatePlant(current.copy(photoFileName = fileName))
        }
    }

    fun removePhoto() {
        viewModelScope.launch {
            val current = plant.value ?: return@launch
            photoStore.deletePhoto(current.photoFileName)
            repository.updatePlant(current.copy(photoFileName = null))
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            plant.value?.let {
                photoStore.deletePhoto(it.photoFileName)
                repository.deletePlant(it)
            }
            onDeleted()
        }
    }
}
