package com.jaguar.gearbox

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.jaguar.gearbox.sensors.BarometerState
import com.jaguar.gearbox.sensors.BarometerStatus
import com.jaguar.gearbox.sensors.ProximityClassification
import com.jaguar.gearbox.sensors.ProximityState
import com.jaguar.gearbox.sensors.ProximityStatus
import com.jaguar.gearbox.ui.tools.BarometerScreen
import com.jaguar.gearbox.ui.tools.ProximityScreen
import org.junit.Rule
import org.junit.Test

class DeviceReadoutScreenTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun absentBarometerDoesNotOfferAnAltitudeEstimate() {
        rule.setContent {
            MaterialTheme { BarometerScreen({}, BarometerState(BarometerStatus.UNAVAILABLE)) }
        }
        rule.onNodeWithText("This device has no pressure sensor", substring = true).assertExists()
        rule.onNodeWithText("Altitude estimate", ignoreCase = false).assertDoesNotExist()
    }

    @Test
    fun proximityShowsNearAndKeepsARealZeroAsSensorData() {
        rule.setContent {
            MaterialTheme {
                ProximityScreen(
                    {},
                    ProximityState(ProximityStatus.READING, 0f, maximumRange = 5f, classification = ProximityClassification.NEAR)
                )
            }
        }
        rule.onNodeWithText("Near").assertExists()
        rule.onNodeWithText("Reported value: 0 cm").assertExists()
    }
}
