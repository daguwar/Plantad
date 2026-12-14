package com.daguwar.planted.ui.backup

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daguwar.planted.PlantedApp
import com.daguwar.planted.data.cloud.CloudProviderType
import com.daguwar.planted.ui.AppViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(onNavigateBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as PlantedApp
    val viewModel: BackupViewModel = viewModel(factory = AppViewModelFactory(app))
    val message by viewModel.message.collectAsStateWithLifecycle()
    val shareIntent by viewModel.shareIntent.collectAsStateWithLifecycle()
    val providerStatus by viewModel.providerStatus.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as Activity
    val snackbarHostState = remember { SnackbarHostState() }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.import(it) } }

    LaunchedEffect(shareIntent) {
        shareIntent?.let {
            context.startActivity(Intent.createChooser(it, "Save backup"))
            viewModel.onShareHandled()
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "All plant data is stored locally on this device in an open format. Back it up to a cloud drive or export a JSON file via the share sheet.",
                style = MaterialTheme.typography.bodyMedium
            )

            CloudProviderCard(
                type = CloudProviderType.GOOGLE_DRIVE,
                status = providerStatus[CloudProviderType.GOOGLE_DRIVE] ?: "",
                busy = busy,
                onSignIn = { viewModel.signIn(activity, CloudProviderType.GOOGLE_DRIVE) },
                onSignOut = { viewModel.signOut(CloudProviderType.GOOGLE_DRIVE) },
                onUpload = { viewModel.uploadToCloud(activity, CloudProviderType.GOOGLE_DRIVE) },
                onRestore = { viewModel.restoreFromCloud(activity, CloudProviderType.GOOGLE_DRIVE) }
            )

            CloudProviderCard(
                type = CloudProviderType.ONEDRIVE,
                status = providerStatus[CloudProviderType.ONEDRIVE] ?: "",
                busy = busy,
                onSignIn = { viewModel.signIn(activity, CloudProviderType.ONEDRIVE) },
                onSignOut = { viewModel.signOut(CloudProviderType.ONEDRIVE) },
                onUpload = { viewModel.uploadToCloud(activity, CloudProviderType.ONEDRIVE) },
                onRestore = { viewModel.restoreFromCloud(activity, CloudProviderType.ONEDRIVE) }
            )

            Button(onClick = { viewModel.export() }, modifier = Modifier.fillMaxWidth()) {
                Text("Export backup (JSON share sheet)")
            }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Import backup (JSON file)")
            }
        }
    }
}

@Composable
private fun CloudProviderCard(
    type: CloudProviderType,
    status: String,
    busy: Boolean,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onUpload: () -> Unit,
    onRestore: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(type.label, style = MaterialTheme.typography.titleMedium)
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.height(24.dp))
                } else {
                    Text(status, style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (status == "Signed in") {
                    OutlinedButton(onClick = onUpload, modifier = Modifier.weight(1f)) {
                        Text("Upload")
                    }
                    OutlinedButton(onClick = onRestore, modifier = Modifier.weight(1f)) {
                        Text("Restore")
                    }
                    TextButton(onClick = onSignOut) {
                        Text("Sign out")
                    }
                } else {
                    Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign in")
                    }
                }
            }
        }
    }
}
