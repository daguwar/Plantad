package com.daguwar.planted.ui.plantdetail

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import com.daguwar.planted.PlantedApp
import com.daguwar.planted.domain.WateringSchedule
import com.daguwar.planted.ui.AppViewModelFactory
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantDetailScreen(
    backStackEntry: NavBackStackEntry,
    onNavigateBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val app = LocalContext.current.applicationContext as PlantedApp
    val viewModel: PlantDetailViewModel = viewModel(
        viewModelStoreOwner = backStackEntry,
        factory = AppViewModelFactory(app, backStackEntry.savedStateHandle)
    )
    val plant by viewModel.plant.collectAsStateWithLifecycle()
    val careInfo by viewModel.careInfo.collectAsStateWithLifecycle()
    val careLoading by viewModel.careLoading.collectAsStateWithLifecycle()
    val photoStore = app.photoStore

    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            pendingCaptureUri?.let { viewModel.onPhotoCaptured(it) }
        }
        pendingCaptureUri = null
    }
    fun launchCamera() {
        val uri = photoStore.captureUri(photoStore.tempCaptureFile())
        pendingCaptureUri = uri
        cameraLauncher.launch(uri)
    }

    LaunchedEffect(plant?.species) {
        plant?.species?.let { viewModel.loadCareInfo(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(plant?.name ?: "Plant") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    plant?.let { p ->
                        IconButton(onClick = { onEdit(p.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { viewModel.delete(onNavigateBack) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                }
            )
        }
    ) { padding ->
        plant?.let { p ->
            val today = LocalDate.now()
            val due = WateringSchedule.isWateringDue(p, today)
            val nextWatering = WateringSchedule.nextWateringDue(p, today)
                .format(DateTimeFormatter.ofPattern("d MMM yyyy"))
            val repotDue = WateringSchedule.isRepotDue(p, today)
            val nextRepot = WateringSchedule.nextRepotDue(p)
                .format(DateTimeFormatter.ofPattern("d MMM yyyy"))
            val lastWatered = WateringSchedule.toLocalDate(p.lastWatered)
                .format(DateTimeFormatter.ofPattern("d MMM yyyy"))
            val lastRepotted = WateringSchedule.toLocalDate(p.lastRepotted)
                .format(DateTimeFormatter.ofPattern("d MMM yyyy"))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Photo", style = MaterialTheme.typography.titleMedium)
                        if (p.photoFileName != null) {
                            val bitmap by produceState<Bitmap?>(null, p.photoFileName) {
                                value = photoStore.loadBitmap(p.photoFileName!!)
                            }
                            bitmap?.let {
                                Image(
                                    bitmap = it.asImageBitmap(),
                                    contentDescription = "Photo of ${p.name}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { launchCamera() }, modifier = Modifier.weight(1f)) {
                                    Text("Retake photo")
                                }
                                TextButton(onClick = { viewModel.removePhoto() }) {
                                    Text("Remove")
                                }
                            }
                        } else {
                            Button(onClick = { launchCamera() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Take photo")
                            }
                        }
                    }
                }

                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Details", style = MaterialTheme.typography.titleMedium)
                        Text("Species: ${p.species.ifBlank { "—" }}")
                        Text("Room: ${p.room.ifBlank { "—" }}")
                        Text("Window: ${p.windowDirection.label}")
                        Text("Base watering interval: every ${p.wateringIntervalDays} day(s)")
                        Text("Effective interval now: every ${WateringSchedule.effectiveIntervalDays(p.wateringIntervalDays, p.windowDirection, today)} day(s) (${WateringSchedule.seasonOf(today)} + ${p.windowDirection.label} window)")
                        Text("Last watered: $lastWatered")
                        Text("Next watering: $nextWatering ${if (due) "(due now)" else ""}")
                        Text("Repot every: ${p.repotIntervalMonths} month(s)")
                        Text("Last repotted: $lastRepotted")
                        Text("Next repot: $nextRepot ${if (repotDue) "(due now)" else ""}")
                    }
                }

                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Care instructions", style = MaterialTheme.typography.titleMedium)
                        when {
                            careLoading -> CircularProgressIndicator()
                            careInfo != null -> {
                                Text("Watering: ${careInfo!!.watering.ifBlank { "—" }}")
                                Text("Sunlight: ${careInfo!!.sunlight.ifBlank { "—" }}")
                            }
                            else -> Text("No care info available for this species.")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.waterNow() }, modifier = Modifier.weight(1f)) {
                        Text("💧 Water now")
                    }
                    OutlinedButton(onClick = { viewModel.repotNow() }, modifier = Modifier.weight(1f)) {
                        Text("🪴 Mark repotted")
                    }
                }

                if (p.careNote.isNotBlank()) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Notes", style = MaterialTheme.typography.titleMedium)
                            Text(p.careNote)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { viewModel.delete(onNavigateBack) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Delete plant")
                }
            }
        }
    }
}
