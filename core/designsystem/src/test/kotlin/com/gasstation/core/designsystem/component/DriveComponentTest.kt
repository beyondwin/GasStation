package com.gasstation.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.ColorSupportError
import com.gasstation.core.designsystem.ColorSupportInfo
import com.gasstation.core.designsystem.ColorSupportInfoOnDark
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.model.Brand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-rKR-w320dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DriveComponentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `window insets follow the current window width including split screen boundaries`() {
        val expected = mapOf(0 to 21, 320 to 12, 340 to 12, 341 to 16, 360 to 16, 375 to 16, 376 to 21, 390 to 21)
        composeRule.setContent {
            val window = LocalWindowInfo.current
            Column {
                expected.keys.forEach { width ->
                    val resized = object : WindowInfo by window {
                        override val containerDpSize = DpSize(width.dp, 800.dp)
                    }
                    CompositionLocalProvider(LocalWindowInfo provides resized) {
                        Text(driveEdge().toString(), Modifier.testTag("width-$width"))
                    }
                }
            }
        }
        expected.forEach { (width, edge) ->
            composeRule.onNodeWithTag("width-$width").assertTextEquals(edge.dp.toString())
        }
    }

    @Test
    fun `price and unit are read together and a clickable station keeps its full announcement`() {
        var opened = false
        composeRule.setContent {
            GasStationTheme(darkTheme = false) {
                Column {
                    DrivePrice("1,690", "원")
                    Column(Modifier.testTag("station").clickable { opened = true }) {
                        DrivePrice(
                            "12,350",
                            "원/L",
                            modifier = Modifier.testTag("price"),
                            size = 27,
                            unitSize = 14,
                            color = MaterialTheme.colorScheme.onSurface,
                            standalone = false,
                        )
                        Text("역삼주유소")
                    }
                    DrivePrice("1,649", "원/L", size = 49)
                }
            }
        }
        composeRule.onNodeWithText("1,690").assertTextEquals("1,690", "원")
        composeRule.onNodeWithTag("station").assertTextEquals("12,350", "원/L", "역삼주유소").performClick()
        assertTrue(opened)
        listOf("1,690", "12,350", "1,649").forEach(::assertSingleLineFits)
    }

    @Test
    fun `distance stays on one line and grows only above 375dp`() {
        val expected = mapOf(375 to 14.sp, 376 to 15.sp)
        composeRule.setContent {
            val window = LocalWindowInfo.current
            GasStationTheme {
                Column {
                    expected.keys.forEach { width ->
                        val resized = object : WindowInfo by window {
                            override val containerDpSize = DpSize(width.dp, 800.dp)
                        }
                        CompositionLocalProvider(LocalWindowInfo provides resized) { DriveDistance("$width.0km") }
                    }
                }
            }
        }
        expected.forEach { (width, size) ->
            assertSingleLineFits("$width.0km")
            val results = mutableListOf<TextLayoutResult>()
            composeRule.onNodeWithText("$width.0km").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            assertEquals(size, results.single().layoutInput.style.fontSize)
        }
    }

    @Test
    fun `price changes use red for a rise and a blue that suits the canvas for a fall`() {
        val colors = mutableMapOf<String, Color>()
        composeRule.setContent {
            for (dark in listOf(false, true)) {
                GasStationTheme(darkTheme = dark) {
                    colors["rise $dark"] = drivePriceChangeColor(rising = true)
                    colors["fall $dark"] = drivePriceChangeColor(rising = false)
                    colors["error $dark"] = MaterialTheme.colorScheme.error
                }
            }
        }
        composeRule.runOnIdle {
            assertEquals(ColorSupportError, colors["rise false"])
            assertEquals(colors["error true"], colors["rise true"])
            assertEquals(ColorSupportInfo, colors["fall false"])
            assertEquals(ColorSupportInfoOnDark, colors["fall true"])
        }
    }

    @Test
    fun `at double font size the full price and unit fit in a narrow dark summary`() {
        composeRule.setContent {
            GasStationTheme(darkTheme = true) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                    Column(Modifier.width(240.dp)) {
                        DrivePrice("1,709", "원/L", size = 44, unitSize = 15)
                    }
                }
            }
        }
        composeRule.onNodeWithText("1,709").assertTextEquals("1,709", "원/L")
        assertSingleLineFits("1,709")
        assertSingleLineFits("원/L")
    }

    @Test
    fun `selecting one brand exposes its check while inactive alternatives reject touches`() {
        var selected by mutableStateOf(false)
        var choices = 0
        composeRule.setContent {
            GasStationTheme(darkTheme = false) {
                Column {
                    DriveChoice("전체", !selected, { selected = false })
                    DriveChoice(
                        label = "GS칼텍스",
                        selected = selected,
                        onClick = {
                            selected = true
                            choices++
                        },
                        modifier = Modifier.testTag("brand"),
                        brand = Brand.GSC,
                        logoModifier = Modifier.testTag("logo"),
                        checkModifier = Modifier.testTag("check"),
                    )
                    DriveChoice("SK에너지", false, { choices++ }, enabled = false)
                }
            }
        }
        composeRule.onNodeWithText("전체").assertIsSelected()
        composeRule.onNodeWithTag("logo", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("check", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("brand").assertHeightIsAtLeast(48.dp).assertIsNotSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).performClick()
        composeRule.onNodeWithText("전체").assertIsNotSelected()
        composeRule.onNodeWithTag("brand").assertIsSelected().assertIsEnabled()
        composeRule.onNodeWithTag("check", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("SK에너지").assertIsNotEnabled().performTouchInput { click() }
        assertEquals(1, choices)
    }

    @Test
    fun `saving uses an inline label normally and stacks it at double size without accepting another tap`() {
        var scale by mutableStateOf(1f)
        var taps = 0
        composeRule.setContent {
            GasStationTheme(darkTheme = true) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                    DriveChoice(
                        label = "경유",
                        selected = true,
                        enabled = false,
                        onClick = { taps++ },
                        saving = true,
                        savingLabel = "저장 중",
                        checkModifier = Modifier.testTag("check"),
                    )
                }
            }
        }
        val label = composeRule.onNodeWithText("경유", useUnmergedTree = true)
        val status = composeRule.onNodeWithText("저장 중", useUnmergedTree = true)
        assertTrue(label.fetchSemanticsNode().boundsInRoot.right <= status.fetchSemanticsNode().boundsInRoot.left)
        composeRule.runOnIdle { scale = 2f }
        assertTrue(label.fetchSemanticsNode().boundsInRoot.bottom <= status.fetchSemanticsNode().boundsInRoot.top)
        composeRule.onNodeWithText("경유").assertIsSelected().assertIsNotEnabled().performTouchInput { click() }
        composeRule.onNodeWithTag("check", useUnmergedTree = true).assertDoesNotExist()
        assertEquals(0, taps)
    }

    @Test
    fun `a pending choice without a message still replaces the selected check with progress`() {
        composeRule.setContent {
            GasStationTheme {
                DriveChoice(
                    "반경 3 km",
                    selected = true,
                    onClick = {},
                    saving = true,
                    enabled = false,
                    checkModifier = Modifier.testTag("check"),
                )
            }
        }
        composeRule.onNodeWithText("반경 3 km").assertIsSelected().assertIsNotEnabled()
        composeRule.onNodeWithTag("check", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo), useUnmergedTree = true)
            .assertIsDisplayed()
    }

    private fun assertSingleLineFits(text: String) {
        val results = mutableListOf<TextLayoutResult>()
        val node = composeRule.onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val layout = results.single()
        val bounds = node.fetchSemanticsNode().boundsInRoot
        assertEquals(1, layout.lineCount)
        assertEquals(text.length, layout.getLineEnd(0, visibleEnd = true))
        assertFalse(layout.isLineEllipsized(0))
        // Compare the complete line with the visible node after parent clipping and pixel rounding.
        val width = layout.getLineRight(0) - layout.getLineLeft(0)
        val height = layout.getLineBottom(0) - layout.getLineTop(0)
        assertTrue("$text line width $width exceeds $bounds", width <= bounds.width + 1f)
        assertTrue("$text line height $height exceeds $bounds", height <= bounds.height + 1f)
    }
}
