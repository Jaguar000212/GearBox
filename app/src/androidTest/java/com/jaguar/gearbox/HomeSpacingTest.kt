package com.jaguar.gearbox

import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.jaguar.gearbox.ui.theme.ThemeMode
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class HomeSpacingTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val context = IsolatedToolTestContext()
    @After
    fun cleanup() {
        context.cleanup()
    }

    private fun openHome() {
        compose.activityRule.scenario.onActivity { it.enableEdgeToEdge() }
        compose.setContent {
            context.Provide {
                GearBoxApp(
                    ThemeMode.SYSTEM,
                    {},
                    false,
                    {},
                    false,
                    {})
            }
        }
    }

    @Test
    fun toolCountIsCenteredWhenItSharesTheFilterRow() {
        openHome()
        val countLabel = context.resources.getQuantityString(
            R.plurals.home_tool_count,
            com.jaguar.gearbox.data.Tools.all.size, com.jaguar.gearbox.data.Tools.all.size
        )
        val count = compose.onNodeWithText(countLabel).fetchSemanticsNode().boundsInRoot
        val task = compose.onNodeWithText(context.getString(R.string.discovery_any_task))
            .fetchSemanticsNode().boundsInRoot
        // At default phone width, both should share a row. Large or narrow configurations can wrap.
        if (count.left > task.left) {
            assertTrue(
                "Count should be centered on its row",
                abs(task.center.y - count.center.y) <= 2f
            )
        } else {
            assertTrue("Wrapped count must not overlap the filter chip", count.top >= task.bottom)
        }
    }

    @Test
    fun ratiosToolbarDoesNotAddASecondStatusBarInset() {
        openHome()
        val brand = context.getString(R.string.screen_brand_name)
        val ratios = context.getString(R.string.calc_ratios)
        val homeY = compose.onNodeWithText(brand).fetchSemanticsNode().boundsInRoot.center.y
        compose.onNodeWithText(context.getString(R.string.layout_search_tools))
            .performTextInput(ratios)
        compose.onNode(hasText(ratios) and hasClickAction() and !hasSetTextAction())
            .performScrollTo().performClick()
        val toolY = compose.onNodeWithText(ratios).fetchSemanticsNode().boundsInRoot.center.y
        assertTrue("Home and tool toolbars should use the same top inset", abs(homeY - toolY) <= 2f)
    }
}
