package com.daguwar.plantad.ui.addedit

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import com.daguwar.plantad.PlantadApp
import com.daguwar.plantad.data.model.WindowDirection
import com.daguwar.plantad.domain.WateringSchedule
import com.daguwar.plantad.ui.AppViewModelFactory
import java.time.format.DateTimeFormatter
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditPlantScreen(
    backStackEntry: NavBackStackEntry,
    onNavigateBack: () -> Unit
) {
    val app = LocalContext.current.applicationContext as PlantadApp
    val viewModel: AddEditPlantViewModel = viewModel(
        viewModelStoreOwner = backStackEntry,
        factory = AppViewModelFactory(app, backStackEntry.savedStateHandle)
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

    fun pickDate(initialMillis: Long, onSelected: (Long) -> Unit) {
        val date = WateringSchedule.toLocalDate(initialMillis)
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val cal = Calendar.getInstance().apply {
                    set(year, month, day, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onSelected(cal.timeInMillis)
            },
            date.year,
            date.monthValue - 1,
            date.dayOfMonth
        ).show()
    }

    var directionExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.name.isBlank()) "Add plant" else "Edit ${state.name}") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onName,
                label = { Text("Plant name *") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.species,
                onValueChange = viewModel::onSpecies,
                label = { Text("Species") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    if (state.fetchingCare) {
                        CircularProgressIndicator(modifier = Modifier.padding(8.dp))
                    } else {
                        OutlinedButton(onClick = { viewModel.fetchCare() }) { Text("Fetch care") }
                    }
                }
            )
            if (state.fetchedCare != null) {
                Text(
                    text = "Watering: ${state.fetchedCare!!.watering.ifBlank { "—" }} · " +
                        "Sunlight: ${state.fetchedCare!!.sunlight.ifBlank { "—" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            OutlinedTextField(
                value = state.room,
                onValueChange = viewModel::onRoom,
                label = { Text("Room") },
                modifier = Modifier.fillMaxWidth()
            )
            ExposedDropdownMenuBox(
                expanded = directionExpanded,
                onExpandedChange = { directionExpanded = it }
            ) {
                OutlinedTextField(
                    value = state.windowDirection.label,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Window direction") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = directionExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                )
                ExposedDropdownMenu(
                    expanded = directionExpanded,
                    onDismissRequest = { directionExpanded = false }
                ) {
                    WindowDirection.entries.forEach { direction ->
                        DropdownMenuItem(
                            text = { Text(direction.label) },
                            onClick = {
                                viewModel.onDirection(direction)
                                directionExpanded = false
                            }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = state.wateringIntervalDays,
                onValueChange = viewModel::onInterval,
                label = { Text("Base watering interval (days)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = WateringSchedule.toLocalDate(state.lastWatered).format(dateFormatter),
                onValueChange = {},
                readOnly = true,
                label = { Text("Last watered") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    OutlinedButton(onClick = { pickDate(state.lastWatered, viewModel::onLastWatered) }) {
                        Text("Pick")
                    }
                }
            )
            OutlinedTextField(
                value = state.repotIntervalMonths,
                onValueChange = viewModel::onRepotInterval,
                label = { Text("Repot interval (months, 0 = never)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = WateringSchedule.toLocalDate(state.lastRepotted).format(dateFormatter),
                onValueChange = {},
                readOnly = true,
                label = { Text("Last repotted") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    OutlinedButton(onClick = { pickDate(state.lastRepotted, viewModel::onLastRepotted) }) {
                        Text("Pick")
                    }
                }
            )
            OutlinedTextField(
                value = state.careNote,
                onValueChange = viewModel::onCareNote,
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onNavigateBack, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = { viewModel.save(onNavigateBack) },
                    enabled = state.name.isNotBlank() && !state.saving,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save")
                }
            }
        }
    }
}
