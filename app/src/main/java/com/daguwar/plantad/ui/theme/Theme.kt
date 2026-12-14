package com.daguwar.plantad.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

private val LightScheme = lightColorScheme(
    primary = PrimaryGreen,
    secondary = LightGreen,
    background = SurfaceGreen,
    surface = SurfaceGreen
)

@Composable
fun PlantadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightScheme,
        content = content
    )
}
