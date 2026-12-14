package com.daguwar.planted.ui.plantlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daguwar.planted.data.model.Plant
import com.daguwar.planted.data.repository.PlantRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class PlantListViewModel(repository: PlantRepository) : ViewModel() {
    val plants: StateFlow<List<Plant>> = repository.observePlants()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
