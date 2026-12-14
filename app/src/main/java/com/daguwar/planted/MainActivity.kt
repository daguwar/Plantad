package com.daguwar.planted

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.daguwar.planted.ui.backup.BackupScreen
import com.daguwar.planted.ui.addedit.AddEditPlantScreen
import com.daguwar.planted.ui.plantdetail.PlantDetailScreen
import com.daguwar.planted.ui.plantlist.PlantListScreen
import com.daguwar.planted.ui.theme.PlantedTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            PlantedTheme {
                val navController = rememberNavController()
                Scaffold { innerPadding ->
                    PlantedNavHost(
                        navController = navController,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

}

@Composable
fun PlantedNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = "plants",
        modifier = modifier
    ) {
        composable("plants") {
            PlantListScreen(
                onPlantClick = { id -> navController.navigate("plant/$id") },
                onAddClick = { navController.navigate("add") },
                onBackupClick = { navController.navigate("backup") }
            )
        }
        composable(
            route = "plant/{plantId}",
            arguments = listOf(navArgument("plantId") { type = NavType.LongType })
        ) { backStackEntry ->
            PlantDetailScreen(
                backStackEntry = backStackEntry,
                onNavigateBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate("edit/$id") }
            )
        }
        composable("add") { backStackEntry ->
            AddEditPlantScreen(
                backStackEntry = backStackEntry,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "edit/{plantId}",
            arguments = listOf(navArgument("plantId") { type = NavType.LongType })
        ) { backStackEntry ->
            AddEditPlantScreen(
                backStackEntry = backStackEntry,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("backup") {
            BackupScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}
