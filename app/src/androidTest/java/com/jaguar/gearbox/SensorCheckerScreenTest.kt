package com.jaguar.gearbox

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.jaguar.gearbox.sensors.CheckedSensor
import com.jaguar.gearbox.sensors.CheckedSensorMetadata
import com.jaguar.gearbox.sensors.SensorCheckStatus
import com.jaguar.gearbox.sensors.SensorCheckState
import com.jaguar.gearbox.ui.components.SensorCheckerHandle
import com.jaguar.gearbox.ui.tools.SensorCheckerScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SensorCheckerScreenTest {
    @get:Rule
    val compose = createComposeRule()
    @Test
    fun openingDoesNotStartAndExplicitButtonStartsSelectedSensor() {
        var starts = 0;
        var selected: CheckedSensor? = null
        compose.setContent {
            MaterialTheme {
                SensorCheckerScreen(
                    {}, SensorCheckerHandle(
                        SensorCheckState(),
                        CheckedSensor.entries.associateWith { CheckedSensorMetadata(true) },
                        { starts++; selected = it },
                        {})
                )
            }
        }
        compose.runOnIdle { assertEquals(0, starts) }
        compose.onNodeWithText("Start selected sensor").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(1, starts); assertEquals(
            CheckedSensor.ACCELEROMETER,
            selected
        )
        }
    }
    @Test
    fun offersStopInsteadOfStartWhenLiveAndShowsRealZero() {
        var stops = 0
        compose.setContent {
            MaterialTheme {
                SensorCheckerScreen(
                    {},
                    SensorCheckerHandle(
                        SensorCheckState(SensorCheckStatus.READING, listOf(0f, 2f, 3f)),
                        mapOf(CheckedSensor.ACCELEROMETER to CheckedSensorMetadata(true)),
                        {},
                        { stops++ }
                    )
                )
            }
        }
        compose.onNodeWithText("X: 0 m/s²").assertExists()
        compose.onNodeWithText("Start selected sensor").assertDoesNotExist()
        compose.onNodeWithText("Stop").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, stops) }
    }
}
