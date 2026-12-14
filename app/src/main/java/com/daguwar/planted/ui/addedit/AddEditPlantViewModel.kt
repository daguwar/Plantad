package com.daguwar.planted.ui.addedit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daguwar.planted.data.model.CareInfo
import com.daguwar.planted.data.model.Plant
import com.daguwar.planted.data.model.WindowDirection
import com.daguwar.planted.data.repository.PlantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddEditState(
    val name: String = "",
    val species: String = "",
    val room: String = "",
    val windowDirection: WindowDirection = WindowDirection.S,
    val wateringIntervalDays: String = "7",
    val lastWatered: Long = System.currentTimeMillis(),
    val repotIntervalMonths: String = "12",
    val lastRepotted: Long = System.currentTimeMillis(),
    val careNote: String = "",
    val saving: Boolean = false,
    val fetchedCare: CareInfo? = null,
    val fetchingCare: Boolean = false
) {
    fun toPlant(id: Long = 0): Plant = Plant(
        id = id,
        name = name.trim(),
        species = species.trim(),
        room = room.trim(),
        windowDirection = windowDirection,
        wateringIntervalDays = wateringIntervalDays.toIntOrNull()?.coerceAtLeast(1) ?: 7,
        lastWatered = lastWatered,
        repotIntervalMonths = repotIntervalMonths.toIntOrNull()?.coerceAtLeast(0) ?: 12,
        lastRepotted = lastRepotted,
        careNote = careNote.trim()
    )

    companion object {
        fun from(plant: Plant) = AddEditState(
            name = plant.name,
            species = plant.species,
            room = plant.room,
            windowDirection = plant.windowDirection,
            wateringIntervalDays = plant.wateringIntervalDays.toString(),
            lastWatered = plant.lastWatered,
            repotIntervalMonths = plant.repotIntervalMonths.toString(),
            lastRepotted = plant.lastRepotted,
            careNote = plant.careNote
        )
    }
}

class AddEditPlantViewModel(
    private val repository: PlantRepository,
    handle: SavedStateHandle
) : ViewModel() {

    private val plantId: Long? = handle.get<Long>("plantId")

    private val _state = MutableStateFlow(AddEditState())
    val state: StateFlow<AddEditState> = _state.asStateFlow()

    init {
        plantId?.let { id ->
            viewModelScope.launch {
                repository.getPlant(id)?.let { _state.value = AddEditState.from(it) }
            }
        }
    }

    fun onName(value: String) = _state.update { it.copy(name = value) }
    fun onSpecies(value: String) = _state.update { it.copy(species = value, fetchedCare = null) }
    fun onRoom(value: String) = _state.update { it.copy(room = value) }
    fun onDirection(value: WindowDirection) = _state.update { it.copy(windowDirection = value) }
    fun onInterval(value: String) = _state.update { it.copy(wateringIntervalDays = value) }
    fun onLastWatered(value: Long) = _state.update { it.copy(lastWatered = value) }
    fun onRepotInterval(value: String) = _state.update { it.copy(repotIntervalMonths = value) }
    fun onLastRepotted(value: Long) = _state.update { it.copy(lastRepotted = value) }
    fun onCareNote(value: String) = _state.update { it.copy(careNote = value) }

    fun fetchCare() {
        val species = _state.value.species.trim()
        if (species.isEmpty()) return
        _state.update { it.copy(fetchingCare = true) }
        viewModelScope.launch {
            val info = repository.fetchCareInfo(species)
            _state.update { it.copy(fetchingCare = false, fetchedCare = info) }
        }
    }

    fun save(onSaved: () -> Unit) {
        val current = _state.value
        if (current.name.isBlank()) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val existing = plantId?.let { repository.getPlant(it) }
            val plant = current.toPlant(id = plantId ?: 0L)
                .copy(photoFileName = existing?.photoFileName)
            if (plantId == null) {
                repository.addPlant(plant)
            } else {
                repository.updatePlant(plant)
            }
            _state.update { it.copy(saving = false) }
            onSaved()
        }
    }
}
