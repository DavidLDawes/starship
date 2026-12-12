/*
 * Copyright (C) 2025 David L. Dawes
 * Notice: As this license may require, be aware this file is new and had been added by David L. Dawes since cloning the original archive from github.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package starship.virtualsoundnw.com.ui.engines

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import starship.virtualsoundnw.com.data.local.database.Configuration
import starship.virtualsoundnw.com.data.local.database.Engine
import starship.virtualsoundnw.com.data.local.database.EngineType
import starship.virtualsoundnw.com.data.local.database.StarShip
import starship.virtualsoundnw.com.data.local.database.TechLevel
import starship.virtualsoundnw.com.ui.theme.MyApplicationTheme

/**
 * UI tests for the stateless parts of [EnginesScreen]: the header, the engine sections,
 * the engine cards, and the fuel and summary panels.
 *
 * [EnginesScreen] itself loads its state through a Hilt ViewModel, so these tests render
 * its building blocks directly with a fixed [EnginesUiState].
 */
@RunWith(AndroidJUnit4::class)
class EnginesScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    /** Renders the same sections, in the same order, as [EnginesScreen]. */
    private fun setEnginesContent(
        ship: StarShip,
        uiState: EnginesUiState,
        onAddEngine: (EngineType, Int) -> Unit = { _, _ -> },
        onRemoveEngine: (Engine) -> Unit = { },
        onUpdateEnginePerformance: (Engine, Int) -> Unit = { _, _ -> }
    ) {
        composeTestRule.setContent {
            MyApplicationTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    EnginesConfigurationHeader(ship = ship)
                    EngineSection(
                        title = "Power Plant",
                        engineType = EngineType.POWER_PLANT,
                        engines = uiState.powerPlants,
                        ship = ship,
                        isCapitalShip = uiState.isCapitalShip(),
                        onAddEngine = onAddEngine,
                        onRemoveEngine = onRemoveEngine,
                        onUpdateEnginePerformance = onUpdateEnginePerformance,
                        isPerformanceValid = { true },
                        performanceRange = 1..12
                    )
                    EngineSection(
                        title = "Jump Drive",
                        engineType = EngineType.JUMP_DRIVE,
                        engines = uiState.jumpDrives,
                        ship = ship,
                        isCapitalShip = uiState.isCapitalShip(),
                        onAddEngine = onAddEngine,
                        onRemoveEngine = onRemoveEngine,
                        onUpdateEnginePerformance = onUpdateEnginePerformance,
                        isPerformanceValid = { true },
                        performanceRange = 1..12
                    )
                    EngineSection(
                        title = "Maneuver Drive",
                        engineType = EngineType.MANEUVER_DRIVE,
                        engines = uiState.maneuverDrives,
                        ship = ship,
                        isCapitalShip = uiState.isCapitalShip(),
                        onAddEngine = onAddEngine,
                        onRemoveEngine = onRemoveEngine,
                        onUpdateEnginePerformance = onUpdateEnginePerformance,
                        isPerformanceValid = { true },
                        performanceRange = 0..12
                    )
                    FuelPanel(ship = ship, uiState = uiState)
                }
            }
        }
    }

    @Test
    fun enginesScreen_displaysHeaderInformation() {
        val ship = STANDARD_SHIP
        setEnginesContent(ship, EnginesUiState(ship = ship))

        composeTestRule.onNodeWithText("Engine Configuration").assertExists()
        composeTestRule.onNodeWithText("Ship: ${ship.name}").assertExists()
        composeTestRule.onNodeWithText("${ship.tons} tons • TL ${ship.techLevel} • Standard Ship").assertExists()
    }

    @Test
    fun enginesScreen_headerShowsCapitalShip() {
        val ship = CAPITAL_SHIP
        setEnginesContent(ship, EnginesUiState(ship = ship))

        composeTestRule.onNodeWithText("${ship.tons} tons • TL ${ship.techLevel} • Capital Ship").assertExists()
    }

    @Test
    fun enginesScreen_displaysAllEngineSections() {
        val ship = STANDARD_SHIP
        setEnginesContent(ship, EnginesUiState(ship = ship))

        composeTestRule.onNodeWithText("Power Plant").assertExists()
        composeTestRule.onNodeWithText("Jump Drive").assertExists()
        composeTestRule.onNodeWithText("Maneuver Drive").assertExists()
    }

    @Test
    fun enginesScreen_showsNoEnginesConfiguredWhenEmpty() {
        val ship = STANDARD_SHIP
        setEnginesContent(ship, EnginesUiState(ship = ship))

        composeTestRule.onNodeWithText("No power plant configured").assertExists()
        composeTestRule.onNodeWithText("No jump drive configured").assertExists()
        composeTestRule.onNodeWithText("No maneuver drive configured").assertExists()
    }

    @Test
    fun enginesScreen_displaysEngineInformation() {
        val ship = STANDARD_SHIP
        val engines = listOf(
            Engine(1, EngineType.POWER_PLANT, 5),
            Engine(1, EngineType.JUMP_DRIVE, 2),
            Engine(1, EngineType.MANEUVER_DRIVE, 3)
        )
        val uiState = EnginesUiState(
            ship = ship,
            engines = engines,
            powerPlants = listOf(engines[0]),
            jumpDrives = listOf(engines[1]),
            maneuverDrives = listOf(engines[2])
        )
        setEnginesContent(ship, uiState)

        // TL C ships get fusion power plants
        composeTestRule.onNodeWithText("Fusion Power Plant").assertExists()
        // Jump and maneuver drives show their name as both section title and card title
        composeTestRule.onAllNodesWithText("Jump Drive").assertCountEquals(2)
        composeTestRule.onAllNodesWithText("Maneuver Drive").assertCountEquals(2)

        composeTestRule.onNodeWithText("Designation: P-5").assertExists()
        composeTestRule.onNodeWithText("Designation: J-2").assertExists()
        composeTestRule.onNodeWithText("Designation: M-3").assertExists()

        composeTestRule.onNodeWithText("Performance: 5").assertExists()
        composeTestRule.onNodeWithText("Performance: 2").assertExists()
        composeTestRule.onNodeWithText("Performance: 3").assertExists()
    }

    @Test
    fun enginesScreen_displaysFuelPanel() {
        val ship = STANDARD_SHIP
        val engines = listOf(Engine(1, EngineType.JUMP_DRIVE, 2))
        val uiState = EnginesUiState(
            ship = ship,
            engines = engines,
            jumpDrives = engines
        )
        setEnginesContent(ship, uiState)

        composeTestRule.onNodeWithText("Fuel Requirements").assertExists()
        composeTestRule.onNodeWithText("Jump Performance:").assertExists()
        composeTestRule.onNodeWithText("J-2").assertExists()
        composeTestRule.onNodeWithText("Power Plant:").assertExists()
        composeTestRule.onNodeWithText("Standard").assertExists()
        composeTestRule.onNodeWithText("Fuel Required:").assertExists()
    }

    @Test
    fun enginesScreen_fuelPanelShowsNoneWithoutJumpDrive() {
        val ship = STANDARD_SHIP
        setEnginesContent(ship, EnginesUiState(ship = ship))

        composeTestRule.onNodeWithText("None").assertExists()
    }

    @Test
    fun enginesScreen_displaysSummaryPanel() {
        val ship = STANDARD_SHIP
        val engines = listOf(
            Engine(1, EngineType.POWER_PLANT, 5),
            Engine(1, EngineType.JUMP_DRIVE, 2)
        )
        val uiState = EnginesUiState(
            ship = ship,
            engines = engines,
            powerPlants = listOf(engines[0]),
            jumpDrives = listOf(engines[1])
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                SummaryPanel(ship = ship, uiState = uiState)
            }
        }

        composeTestRule.onNodeWithText("Ship Summary").assertExists()
        composeTestRule.onNodeWithText("Total Ship Tonnage:").assertExists()
        composeTestRule.onNodeWithText("${ship.tons} tons").assertExists()
        composeTestRule.onNodeWithText("Engine Tonnage:").assertExists()
        composeTestRule.onNodeWithText("Fuel Tonnage:").assertExists()
        composeTestRule.onNodeWithText("Remaining Tonnage:").assertExists()
        composeTestRule.onNodeWithText("Hull Cost:").assertExists()
        composeTestRule.onNodeWithText("Engine Cost:").assertExists()
        composeTestRule.onNodeWithText("Total Cost:").assertExists()
    }

    @Test
    fun enginesScreen_showsAddButtonForEachEngineType() {
        val ship = STANDARD_SHIP
        setEnginesContent(ship, EnginesUiState(ship = ship))

        composeTestRule.onAllNodesWithText("Add").assertCountEquals(3)
        composeTestRule.onAllNodesWithContentDescription("Add Engine").assertCountEquals(3)
    }

    @Test
    fun enginesScreen_addButtonRequestsEngineWithDefaultPerformance() {
        val ship = STANDARD_SHIP
        val added = mutableListOf<Pair<EngineType, Int>>()
        setEnginesContent(
            ship,
            EnginesUiState(ship = ship),
            onAddEngine = { type, performance -> added += type to performance }
        )

        composeTestRule.onAllNodesWithText("Add")[0].performClick()
        composeTestRule.onAllNodesWithText("Add")[1].performClick()
        composeTestRule.onAllNodesWithText("Add")[2].performClick()

        // Maneuver drives allow performance 0, but a new one starts at 1
        assertEquals(
            listOf(
                EngineType.POWER_PLANT to 1,
                EngineType.JUMP_DRIVE to 1,
                EngineType.MANEUVER_DRIVE to 1
            ),
            added
        )
    }

    @Test
    fun enginesScreen_showsRemoveButtonsWhenSectionHasMultipleEngines() {
        val capitalShip = CAPITAL_SHIP
        val engines = listOf(
            Engine(1, EngineType.POWER_PLANT, 5),
            Engine(1, EngineType.POWER_PLANT, 6)
        )
        val uiState = EnginesUiState(
            ship = capitalShip,
            engines = engines,
            powerPlants = engines
        )
        setEnginesContent(capitalShip, uiState)

        composeTestRule.onAllNodesWithContentDescription("Remove Engine").assertCountEquals(2)
    }

    @Test
    fun enginesScreen_hidesRemoveButtonForSingleEngine() {
        val ship = STANDARD_SHIP
        val engines = listOf(Engine(1, EngineType.POWER_PLANT, 5))
        val uiState = EnginesUiState(
            ship = ship,
            engines = engines,
            powerPlants = engines
        )
        setEnginesContent(ship, uiState)

        composeTestRule.onAllNodesWithContentDescription("Remove Engine").assertCountEquals(0)
    }

    @Test
    fun enginesScreen_removeButtonRemovesThatEngine() {
        val capitalShip = CAPITAL_SHIP
        val engines = listOf(
            Engine(1, EngineType.POWER_PLANT, 5),
            Engine(1, EngineType.POWER_PLANT, 6)
        )
        val uiState = EnginesUiState(
            ship = capitalShip,
            engines = engines,
            powerPlants = engines
        )
        val removed = mutableListOf<Engine>()
        setEnginesContent(capitalShip, uiState, onRemoveEngine = { removed += it })

        composeTestRule.onAllNodesWithContentDescription("Remove Engine")[1].performClick()

        assertEquals(listOf(engines[1]), removed)
    }

    @Test
    fun enginesScreen_displaysCorrectPowerPlantTypeForTechLevel() {
        val fissionShip = StarShip("Fission Ship", "Test", 200, TechLevel.A, Configuration.STANDARD)
        val fissionEngine = Engine(1, EngineType.POWER_PLANT, 3)
        val uiState = EnginesUiState(
            ship = fissionShip,
            engines = listOf(fissionEngine),
            powerPlants = listOf(fissionEngine)
        )
        setEnginesContent(fissionShip, uiState)

        composeTestRule.onNodeWithText("Fission Power Plant").assertExists()
    }

    @Test
    fun enginesScreen_calculatesValuesCorrectly() {
        val ship = STANDARD_SHIP // 200 tons
        val engines = listOf(Engine(1, EngineType.POWER_PLANT, 5)) // P-5 is 4% = 8 tons
        val uiState = EnginesUiState(
            ship = ship,
            engines = engines,
            powerPlants = engines
        )
        setEnginesContent(ship, uiState)

        composeTestRule.onNodeWithText("Tons: 8.0").assertExists()
        composeTestRule.onNodeWithText("(4.0%)").assertExists()
    }
}

private val STANDARD_SHIP = StarShip(
    "Test Ship",
    "Test class",
    200,
    TechLevel.C,
    Configuration.STANDARD
)

private val CAPITAL_SHIP = StarShip(
    "Capital Ship",
    "Battleship class",
    10000, // Over 2000 tons makes it a capital ship
    TechLevel.G,
    Configuration.STANDARD
)
