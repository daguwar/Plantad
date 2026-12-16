package com.daguwar.plantad

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlantListUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .deleteDatabase("plantad.db")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission("com.daguwar.plantad", Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    @Test
    fun emptyStateIsShownInitially() {
        composeRule.onNodeWithText("No plants yet. Tap + to add your first plant.")
            .assertIsDisplayed()
    }

    @Test
    fun addPlantAppearsInList() {
        composeRule.onNodeWithContentDescription("Add plant").performClick()
        composeRule.onNodeWithText("Plant name *").performTextInput("Monstera")
        composeRule.onNodeWithText("Species").performTextInput("Monstera deliciosa")
        composeRule.onNodeWithText("Save").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Monstera").assertIsDisplayed()
    }
}
