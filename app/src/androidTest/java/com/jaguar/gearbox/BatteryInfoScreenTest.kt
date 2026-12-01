package com.jaguar.gearbox

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.jaguar.gearbox.sensors.BatteryInfoState
import com.jaguar.gearbox.sensors.BatteryInfoStatus
import com.jaguar.gearbox.sensors.BatterySnapshot
import com.jaguar.gearbox.ui.tools.BatteryInfoScreen
import java.text.NumberFormat
import org.junit.Rule
import org.junit.Test

class BatteryInfoScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsReportedZeroAsAPercentage() {
        compose.setContent {
            MaterialTheme {
                BatteryInfoScreen({}, BatteryInfoState(BatteryInfoStatus.AVAILABLE, BatterySnapshot(present = true, percent = 0)))
            }
        }
        compose.onNodeWithText(NumberFormat.getPercentInstance().format(0.0)).assertExists()
    }

    @Test
    fun noBatteryHidesReadingsEvenIfSnapshotContainsValues() {
        compose.setContent {
            MaterialTheme {
                BatteryInfoScreen({}, BatteryInfoState(BatteryInfoStatus.AVAILABLE, BatterySnapshot(present = false, percent = 80)))
            }
        }
        compose.onNodeWithText("Android reports no battery present. No battery readings are shown.").assertExists()
        compose.onNodeWithText("Temperature").assertDoesNotExist()
        compose.onNodeWithText(NumberFormat.getPercentInstance().format(0.8)).assertDoesNotExist()
    }
}
