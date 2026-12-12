package com.gasstation.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-rKR-w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DriveChromeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a disabled tab ignores touches and becomes selectable once location is available`() {
        var enabled by mutableStateOf(false)
        var savedTab by mutableStateOf(false)
        composeRule.setContent {
            GasStationTheme(darkTheme = true) {
                GasStationNavigationBar(Modifier.testTag("tabs")) {
                    GasStationNavigationBarItem(
                        selected = !savedTab,
                        onClick = { savedTab = false },
                        icon = { Text("주변") },
                    )
                    GasStationNavigationBarItem(
                        selected = savedTab,
                        onClick = { savedTab = true },
                        icon = { DriveBookmark(savedTab) },
                        modifier = Modifier.semantics { contentDescription = "관심" },
                        enabled = enabled,
                    )
                }
            }
        }
        val watch = composeRule.onNodeWithContentDescription("관심")
        watch.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .assertHeightIsAtLeast(48.dp).assertIsNotEnabled().performTouchInput { click() }
        composeRule.onNodeWithText("주변").assertIsSelected()
        composeRule.runOnIdle { enabled = true }
        watch.performClick().assertIsSelected()
        composeRule.onNodeWithText("주변").assertIsNotSelected().performClick()
        watch.assertIsNotSelected()
    }

    @Test
    fun `the title bar and comparison row expose distinct navigation and bookmark actions`() {
        val actions = mutableListOf<String>()
        composeRule.setContent {
            GasStationTheme(darkTheme = false) {
                GasStationBackground(Modifier.testTag("screen")) {
                    Column {
                        GasStationTopBar(
                            title = { Text("관심") },
                            modifier = Modifier.testTag("title"),
                            navigationIcon = { TextButton(onClick = { actions += "back" }) { Text("뒤로") } },
                            actions = { TextButton(onClick = { actions += "retry" }) { Text("갱신") } },
                        )
                        GasStationCard(Modifier.testTag("summary"), contentPadding = PaddingValues(12.dp)) {
                            GasStationSectionHeading("저장한 곳", Modifier.testTag("heading"), subtitle = "휘발유 기준")
                            GasStationRowDivider(Modifier.testTag("divider"), color = MaterialTheme.colorScheme.outline)
                            GasStationRow(
                                title = "역삼주유소",
                                modifier = Modifier.testTag("row"),
                                titleColor = MaterialTheme.colorScheme.onSurface,
                                bodyColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                leadingContent = { Text("1") },
                                trailingContent = {
                                    IconButton(
                                        modifier = Modifier.semantics { contentDescription = "관심 해제" },
                                        onClick = { actions += "remove" },
                                    ) { DriveBookmark(saved = true) }
                                },
                            )
                        }
                    }
                }
            }
        }
        composeRule.onNodeWithText("관심").assertIsDisplayed()
        composeRule.onNodeWithText("휘발유 기준").assertIsDisplayed()
        composeRule.onNodeWithText("역삼주유소").assertIsDisplayed()
        composeRule.onNodeWithText("1").assertIsDisplayed()
        composeRule.onNodeWithText("갱신").performClick()
        composeRule.onNodeWithContentDescription("관심 해제")
            .assertTouchHeightIsEqualTo(48.dp).assertTouchWidthIsEqualTo(48.dp).performClick()
        composeRule.onNodeWithText("뒤로").performClick()
        assertEquals(listOf("retry", "remove", "back"), actions)
    }

    @Test
    fun `comparison metrics keep units with their values and leave room for the trailing action`() {
        var edited = false
        composeRule.setContent {
            GasStationTheme(darkTheme = true) {
                Column {
                    GasStationMetricBlock("1,698", "원/L", GasStationMetricEmphasis.Primary, label = "평균 가격")
                    GasStationMetricBlock("0.7", "km", GasStationMetricEmphasis.Secondary)
                    GasStationSupportingInfo(
                        label = "검색 반경",
                        value = "3 km",
                        trailingContent = { TextButton(onClick = { edited = true }) { Text("변경") } },
                    )
                }
            }
        }

        fun bounds(text: String) = composeRule.onNodeWithText(text).assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        assertTrue(bounds("평균 가격").bottom <= bounds("1,698").top)
        assertTrue(bounds("1,698").right < bounds("원/L").left)
        assertTrue(bounds("0.7").right < bounds("km").left)
        assertTrue(bounds("검색 반경").bottom <= bounds("3 km").top)
        assertTrue(bounds("3 km").right < bounds("변경").left)
        composeRule.onNodeWithText("변경").performClick()
        assertTrue(edited)
    }

    @Test
    fun `compact informational guidance has no action and does not invent secondary text`() {
        composeRule.setContent {
            GasStationTheme {
                GasStationBackground {
                    Column {
                        GasStationTopBar(title = { Text("주변") })
                        GasStationCard { GasStationSectionHeading("위치 확인") }
                        GasStationGuidanceCard(
                            title = "위치 확인 중",
                            body = "잠시만 기다려 주세요.",
                            leadingContent = { Box(Modifier.size(92.dp)) { DriveArtwork(R.drawable.drive_location) } },
                        )
                    }
                }
            }
        }
        listOf("주변", "위치 확인", "위치 확인 중", "잠시만 기다려 주세요.").forEach {
            composeRule.onNodeWithText(it).assertIsDisplayed()
        }
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Role)).assertDoesNotExist()
    }

    @Test
    fun `illustrated guidance keeps its button reachable and prevents a second submission`() {
        var requests by mutableStateOf(0)
        composeRule.setContent {
            GasStationTheme(darkTheme = true) {
                GasStationGuidanceCard(
                    title = "관심 주유소가 없어요",
                    body = "주변에서 찾아보세요.",
                    modifier = Modifier.testTag("guidance"),
                    actionLabel = "주변 보기",
                    onAction = { requests++ },
                    actionEnabled = requests == 0,
                    leadingContent = {
                        DriveArtwork(R.drawable.drive_bookmark, Modifier.size(96.dp).testTag("artwork"))
                    },
                )
            }
        }
        val image = composeRule.onNodeWithTag("artwork").assertIsDisplayed().fetchSemanticsNode()
        val title = composeRule.onNodeWithText("관심 주유소가 없어요").assertIsDisplayed().fetchSemanticsNode()
        assertTrue(image.boundsInRoot.bottom <= title.boundsInRoot.top)
        val button = composeRule.onNodeWithText("주변 보기")
        button.assertHeightIsAtLeast(48.dp).performClick()
        button.assertIsNotEnabled().performTouchInput { click() }
        assertEquals(1, requests)
    }

    @Test
    fun `status banners omit blank details and expose only the intended recovery action`() {
        var retries = 0
        composeRule.setContent {
            GasStationTheme(darkTheme = true) {
                Column {
                    DriveStatusIcon(R.drawable.drive_refresh)
                    GasStationStatusBanner("조회 대기")
                    GasStationStatusBanner("확인 중", detail = "   ", tone = GasStationStatusTone.Info)
                    GasStationStatusBanner("저장 완료", tone = GasStationStatusTone.Success)
                    GasStationStatusBanner("이전 가격", detail = "10분 전", tone = GasStationStatusTone.Warning)
                    GasStationStatusBanner(
                        text = "조회 실패",
                        modifier = Modifier.testTag("failure"),
                        tone = GasStationStatusTone.Error,
                        action = { TextButton(onClick = { retries++ }) { Text("다시 시도") } },
                    )
                }
            }
        }
        listOf("조회 대기", "확인 중", "저장 완료", "이전 가격", "10분 전", "조회 실패").forEach {
            composeRule.onNodeWithText(it).assertIsDisplayed()
        }
        composeRule.onAllNodesWithText("   ").assertCountEquals(0)
        composeRule.onNodeWithText("다시 시도").performClick()
        assertEquals(1, retries)
    }
}
