package com.jaguar.gearbox

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.jaguar.gearbox.sensors.LightMeterAccuracy
import com.jaguar.gearbox.sensors.LightMeterState
import com.jaguar.gearbox.sensors.LightMeterStatus
import com.jaguar.gearbox.ui.tools.LightMeterScreen
import java.text.NumberFormat
import org.junit.After
import org.junit.Rule
import org.junit.Test

class LightMeterScreenTest {
    @get:Rule
    val compose = createComposeRule()
    private val isolated = IsolatedToolTestContext()
    @After
    fun cleanup() {
        isolated.cleanup()
    }

    @Test
    fun missingHardwareHasNoReadingAndNoCameraFallback() {
        compose.setContent {
            isolated.Provide {
                MaterialTheme {
                    LightMeterScreen({}, LightMeterState(status = LightMeterStatus.UNAVAILABLE))
                }
            }
        }
        compose.onNodeWithText(isolated.getString(R.string.light_unavailable)).assertExists()
        compose.onNodeWithText(isolated.getString(R.string.light_reading)).assertDoesNotExist()
    }

    @Test
    fun liveReadingIsRemovedWhenStoppedAndAccuracyIsExplicit() {
        val state = mutableStateOf(
            LightMeterState(
                LightMeterStatus.READING,
                125f,
                LightMeterAccuracy.LOW,
                10000f,
                1f
            )
        )
        compose.setContent {
            isolated.Provide {
                MaterialTheme {
                    LightMeterScreen(
                        {},
                        state.value
                    )
                }
            }
        }
        val reading =
            isolated.getString(R.string.light_lux, NumberFormat.getNumberInstance().format(125))
        compose.onNodeWithText(reading).assertExists()
        compose.onNodeWithText(
            isolated.getString(
                R.string.light_accuracy,
                isolated.getString(R.string.light_low)
            )
        ).assertExists()
        compose.runOnIdle { state.value = LightMeterState(status = LightMeterStatus.STOPPED) }
        compose.onNodeWithText(reading).assertDoesNotExist()
        compose.onNodeWithText(isolated.getString(R.string.light_stopped)).assertExists()
    }

    @Test
    fun zeroIsAReadingAndDeviceDetailsAreOptional() {
        compose.setContent {
            isolated.Provide {
                MaterialTheme {
                    LightMeterScreen({}, LightMeterState(LightMeterStatus.READING, 0f, maximumRange = 100f))
                }
            }
        }
        val range = isolated.getString(R.string.light_range, NumberFormat.getNumberInstance().format(100))
        compose.onNodeWithText(isolated.getString(R.string.light_lux, NumberFormat.getNumberInstance().format(0))).assertExists()
        compose.onNodeWithText(range).assertDoesNotExist()
        compose.onNodeWithText(isolated.getString(R.string.reference_show)).performScrollTo().performClick()
        compose.onNodeWithText(range).assertExists()
    }
}
