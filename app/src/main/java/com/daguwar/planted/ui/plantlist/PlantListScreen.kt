package com.daguwar.planted.ui.plantlist

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.produceState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daguwar.planted.PlantedApp
import com.daguwar.planted.data.model.Plant
import com.daguwar.planted.domain.WateringSchedule
import com.daguwar.planted.ui.AppViewModelFactory
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantListScreen(
    onPlantClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onBackupClick: () -> Unit
) {
    val app = LocalContext.current.applicationContext as PlantedApp
    val viewModel: PlantListViewModel = viewModel(factory = AppViewModelFactory(app))
    val plants by viewModel.plants.collectAsStateWithLifecycle()
    val today = LocalDate.now()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Planted") },
                actions = {
                    IconButton(onClick = onBackupClick) {
                        Icon(Icons.Default.Share, contentDescription = "Backup")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, contentDescription = "Add plant")
            }
        }
    ) { padding ->
        if (plants.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No plants yet. Tap + to add your first plant.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp)
            ) {
                items(plants, key = { it.id }) { plant ->
                    PlantCard(
                        plant = plant,
                        today = today,
                        onClick = { onPlantClick(plant.id) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun PlantCard(plant: Plant, today: LocalDate, onClick: () -> Unit) {
    val app = LocalContext.current.applicationContext as PlantedApp
    val bitmap by produceState<Bitmap?>(null, plant.photoFileName) {
        if (plant.photoFileName != null) {
            value = app.photoStore.loadBitmap(plant.photoFileName!!)
        }
    }
    val wateringDue = WateringSchedule.isWateringDue(plant, today)
    val daysUntil = WateringSchedule.daysUntilWateringDue(plant, today)
    val repotDue = WateringSchedule.isRepotDue(plant, today)
    val nextWatering = WateringSchedule.nextWateringDue(plant, today)
        .format(DateTimeFormatter.ofPattern("d MMM"))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "Photo of ${plant.name}",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    Text(plant.name, style = MaterialTheme.typography.titleMedium)
                }
                Text(plant.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (wateringDue) "Water today" else "Next: $nextWatering",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (wateringDue) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = listOf(plant.species, plant.room, plant.windowDirection.label)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (wateringDue || repotDue) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildList {
                        if (wateringDue) add("💧 Watering due")
                        if (repotDue) add("🪴 Repotting due")
                    }.joinToString("   "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (daysUntil in 1..2) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "💧 Water in $daysUntil day(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
