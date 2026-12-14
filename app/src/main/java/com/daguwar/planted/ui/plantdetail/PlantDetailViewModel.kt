package com.daguwar.planted.ui.plantdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daguwar.planted.data.model.CareInfo
import com.daguwar.planted.data.model.Plant
import com.daguwar.planted.data.repository.PlantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlantDetailViewModel(
    private val repository: PlantRepository,
    handle: SavedStateHandle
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

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            plant.value?.let { repository.deletePlant(it) }
            onDeleted()
        }
    }
}
