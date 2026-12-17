package com.gasstation.feature.stationlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.gasstation.core.designsystem.gasStationBrandFilterLabel
import com.gasstation.core.designsystem.gasStationSearchRadiusLabel
import com.gasstation.core.model.BrandFilter
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.SearchRadius
import com.gasstation.domain.location.LocationPermissionState
import com.gasstation.domain.settings.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class StationListFilterScreenTest : StationListScreenTestCase() {
    @Test
    fun `filter radius menu selects an option once`() {
        val actions = mutableListOf<StationListAction>()
        setFilterContent(actions = actions)

        composeRule.onNodeWithTag(STATION_LIST_RADIUS_FILTER_TAG).performClick()

        composeRule.onNodeWithText("검색 반경").assertExists()
        SearchRadius.entries.forEach { radius ->
            assertFilterOptionText(
                radius.name,
                radius.gasStationSearchRadiusLabel().resolve(ApplicationProvider.getApplicationContext()),
            )
        }
        composeRule.onNodeWithTag("$STATION_LIST_FILTER_OPTION_TAG_PREFIX${SearchRadius.KM_4.name}")
            .performClick()

        assertEquals(listOf(StationListAction.SearchRadiusSelected(SearchRadius.KM_4)), actions)
    }

    @Test
    fun `filter fuel menu contains every option below the shared menu`() {
        setFilterContent()

        composeRule.onNodeWithTag(STATION_LIST_FUEL_FILTER_TAG).performClick()

        composeRule.onNodeWithTag(STATION_LIST_FILTER_MENU_TAG).assertExists()
        composeRule.onNodeWithText("유종").assertExists()
        FuelType.entries.forEach { fuelType ->
            assertFilterOptionText(fuelType.name, filterFuelLabel(fuelType))
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h710dp-xhdpi")
    fun `brand menu localizes the all brands option`() {
        setFilterContent()
        composeRule.onNodeWithTag(STATION_LIST_BRAND_FILTER_TAG).performClick()
        assertFilterOptionText(BrandFilter.ALL.name, "All brands")
    }

    @Test
    fun `filter brand menu shows grouped alteul and omits individual alteul labels`() {
        setFilterContent()

        composeRule.onNodeWithTag(STATION_LIST_BRAND_FILTER_TAG).performClick()

        composeRule.onNodeWithText("주유소 브랜드").assertExists()
        composeRule.onNodeWithText("알뜰").assertExists()
        composeRule.onNodeWithText("자가상표").assertExists()
        listOf("자영알뜰", "고속도로알뜰", "농협알뜰").forEach { label ->
            composeRule.onAllNodesWithText(label).assertCountEquals(0)
        }
    }

    @Test
    fun `filter rail keeps exactly one menu open when a different chip is tapped`() {
        setFilterContent()

        composeRule.onNodeWithTag(STATION_LIST_RADIUS_FILTER_TAG).performClick()
        composeRule.onNodeWithTag(STATION_LIST_FUEL_FILTER_TAG).performClick()

        composeRule.onAllNodesWithTag(STATION_LIST_FILTER_MENU_TAG).assertCountEquals(1)
        composeRule.onNodeWithText("유종").assertExists()
    }

    @Test
    fun `filter menu exposes accessible dismiss semantics`() {
        setFilterContent()
        composeRule.onNodeWithTag(STATION_LIST_RADIUS_FILTER_TAG).performClick()

        composeRule.onNodeWithTag(STATION_LIST_FILTER_MENU_TAG)
            .performSemanticsAction(SemanticsActions.Dismiss) { action -> action() }

        composeRule.onNodeWithTag(STATION_LIST_FILTER_MENU_TAG).assertDoesNotExist()
    }

    @Test
    fun `filter chips and options keep radio selection touch targets and brand logos`() {
        setFilterContent()

        listOf(
            STATION_LIST_RADIUS_FILTER_TAG,
            STATION_LIST_FUEL_FILTER_TAG,
            STATION_LIST_BRAND_FILTER_TAG,
        ).forEach(::assertMinimumTouchHeight)
        composeRule.onNodeWithTag(STATION_LIST_BRAND_FILTER_TAG).performClick()

        composeRule.onNodeWithTag("$STATION_LIST_FILTER_OPTION_TAG_PREFIX${BrandFilter.ALL.name}")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        BrandFilter.entries.forEach { brandFilter ->
            assertMinimumTouchHeight("$STATION_LIST_FILTER_OPTION_TAG_PREFIX${brandFilter.name}")
        }
        composeRule.onAllNodesWithTag("$STATION_LIST_FILTER_BRAND_LOGO_TAG_PREFIX${BrandFilter.ALL.name}")
            .assertCountEquals(0)
        composeRule.onNodeWithTag(
            "$STATION_LIST_FILTER_BRAND_LOGO_TAG_PREFIX${BrandFilter.ALTEUL.name}",
            useUnmergedTree = true,
        ).assertExists()
    }

    @Test
    fun `opened filter chip exposes collapse indicator and selected option renders a trailing check`() {
        setFilterContent()

        composeRule.onNodeWithTag(STATION_LIST_RADIUS_FILTER_TAG).performClick()

        composeRule.onNodeWithTag(
            "$STATION_LIST_FILTER_CHEVRON_TAG_PREFIX${StationListFilterMenuKind.Radius.name}",
            useUnmergedTree = true,
        ).assertExists()
        composeRule.onNodeWithContentDescription("필터 메뉴 접기").assertExists()
        composeRule.onNodeWithTag(
            "$STATION_LIST_FILTER_SELECTED_CHECK_TAG_PREFIX${SearchRadius.KM_3.name}",
            useUnmergedTree = true,
        ).assertExists()
    }

    @Test
    @Config(qualifiers = "ko-rKR-w320dp-h260dp-xhdpi")
    fun `filter menu scrolls an initially hidden last brand option into view before selection`() {
        val actions = mutableListOf<StationListAction>()
        setFilterContent(actions = actions, width = 320.dp, height = 260.dp)
        composeRule.onNodeWithTag(STATION_LIST_BRAND_FILTER_TAG).performClick()

        val rootBounds = composeRule.onNodeWithTag(STATION_LIST_ROOT_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val menuBounds = composeRule.onNodeWithTag(STATION_LIST_FILTER_MENU_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue("Expected menu left edge inside root.", menuBounds.left >= rootBounds.left)
        assertTrue("Expected menu right edge inside root.", menuBounds.right <= rootBounds.right)
        assertTrue("Expected menu top edge inside root.", menuBounds.top >= rootBounds.top)
        assertTrue("Expected menu bottom edge inside root.", menuBounds.bottom <= rootBounds.bottom)

        val etcOptionTag = "$STATION_LIST_FILTER_OPTION_TAG_PREFIX${BrandFilter.ETC.name}"
        composeRule.onNodeWithTag(etcOptionTag).assertIsNotDisplayed()

        composeRule.onNodeWithTag(etcOptionTag).performScrollTo()
        composeRule.onNodeWithTag(etcOptionTag).assertIsDisplayed()
        composeRule.onNodeWithTag(etcOptionTag)
            .performClick()

        assertEquals(listOf(StationListAction.BrandFilterSelected(BrandFilter.ETC)), actions)
    }

    @Test
    @Config(qualifiers = "ko-rKR-w320dp-h260dp-xhdpi")
    fun `radius filter label and chevron remain contained at two times font scale`() {
        setFilterContent(width = 320.dp, height = 260.dp, fontScale = 2f)

        val radiusChipBounds = composeRule.onNodeWithTag(
            STATION_LIST_RADIUS_FILTER_TAG,
            useUnmergedTree = true,
        ).fetchSemanticsNode().boundsInRoot
        val radiusChipLabelBounds = composeRule.onNode(
            matcher = hasText("3km") and hasAnyAncestor(hasTestTag(STATION_LIST_RADIUS_FILTER_TAG)),
            useUnmergedTree = true,
        ).assertTextEquals("3km").fetchSemanticsNode().boundsInRoot
        assertBoundsContained("radius filter chip label", radiusChipLabelBounds, radiusChipBounds)
        val radiusChevronBounds = composeRule.onNodeWithTag(
            "$STATION_LIST_FILTER_CHEVRON_TAG_PREFIX${StationListFilterMenuKind.Radius.name}",
            useUnmergedTree = true,
        ).fetchSemanticsNode().boundsInRoot
        assertBoundsContained("radius filter chip chevron", radiusChevronBounds, radiusChipBounds)
    }

    @Test
    @Config(qualifiers = "ko-rKR-w320dp-h260dp-xhdpi")
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun `brand filter menu remains contained and selectable at two times font scale`() {
        val actions = mutableListOf<StationListAction>()
        setFilterContent(
            actions = actions,
            width = 320.dp,
            height = 260.dp,
            fontScale = 2f,
        )
        composeRule.onNodeWithTag(STATION_LIST_BRAND_FILTER_TAG).performScrollTo().performClick()

        val rootBounds = composeRule.onNodeWithTag(STATION_LIST_ROOT_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val menuBounds = composeRule.onNodeWithTag(STATION_LIST_FILTER_MENU_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        assertBoundsContained("brand menu", menuBounds, rootBounds)

        val titleNode = composeRule.onNodeWithText("주유소 브랜드", useUnmergedTree = true)
            .assertTextEquals("주유소 브랜드")
        assertTextFitsHorizontally("brand menu title", titleNode, menuBounds, rootBounds)

        BrandFilter.entries.forEach { brandFilter ->
            val label = brandFilter.gasStationBrandFilterLabel()
            val textNode = filterOptionTextNode(brandFilter, label)
                .assertTextEquals(label)
            assertTextFitsHorizontally("${brandFilter.name} option label", textNode, menuBounds, rootBounds)
        }

        val etcOptionTag = "$STATION_LIST_FILTER_OPTION_TAG_PREFIX${BrandFilter.ETC.name}"
        composeRule.onNodeWithTag(etcOptionTag).assertIsNotDisplayed()

        composeRule.onNodeWithTag(etcOptionTag).performScrollTo()
        val scrolledMenuBounds = composeRule.onNodeWithTag(STATION_LIST_FILTER_MENU_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val etcOption = composeRule.onNodeWithTag(etcOptionTag)
            .assertIsDisplayed()
        assertBoundsContained(
            label = "fully visible ETC option",
            inner = etcOption.fetchSemanticsNode().boundsInRoot,
            outer = scrolledMenuBounds,
        )
        assertBoundsContained(
            label = "ETC option inside root",
            inner = etcOption.fetchSemanticsNode().boundsInRoot,
            outer = rootBounds,
        )
        etcOption.performClick()

        assertEquals(listOf(StationListAction.BrandFilterSelected(BrandFilter.ETC)), actions)
    }

    private fun setFilterContent(
        actions: MutableList<StationListAction> = mutableListOf(),
        width: androidx.compose.ui.unit.Dp = 360.dp,
        height: androidx.compose.ui.unit.Dp = 800.dp,
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                Box(modifier = Modifier.size(width = width, height = height)) {
                    StationListScreen(
                        uiState = StationListUiState(
                            permissionState = LocationPermissionState.PreciseGranted,
                            preferences = UserPreferences.default(),
                            stations = listOf(testStation()),
                        ),
                        snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                        onAction = actions::add,
                        onPermissionAction = {},
                        onOpenLocationSettings = {},
                    )
                }
            }
        }
        if (fontScale > 1f) composeRule.onNodeWithTag("station-list-items").performScrollToIndex(1)
    }

    private fun filterOptionTextNode(brandFilter: BrandFilter, label: String): SemanticsNodeInteraction = composeRule.onNode(
        matcher = hasText(label) and hasAnyAncestor(
            hasTestTag("$STATION_LIST_FILTER_OPTION_TAG_PREFIX${brandFilter.name}"),
        ),
        useUnmergedTree = true,
    )

    private fun assertTextFitsHorizontally(
        label: String,
        node: SemanticsNodeInteraction,
        menuBounds: androidx.compose.ui.geometry.Rect,
        rootBounds: androidx.compose.ui.geometry.Rect,
    ) {
        val bounds = node.fetchSemanticsNode().boundsInRoot
        assertHorizontallyContained(label, bounds, menuBounds)
        assertHorizontallyContained("$label inside root", bounds, rootBounds)

        val textLayoutResults = mutableListOf<TextLayoutResult>()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
            action(textLayoutResults)
        }
        val layoutResult = textLayoutResults.single()
        assertFalse(
            "Expected $label to render without horizontal overflow " +
                "(size=${layoutResult.size}, lines=${layoutResult.lineCount}, " +
                "constraints=${layoutResult.layoutInput.constraints}).",
            layoutResult.didOverflowWidth,
        )
    }

    private fun assertHorizontallyContained(
        label: String,
        inner: androidx.compose.ui.geometry.Rect,
        outer: androidx.compose.ui.geometry.Rect,
    ) {
        assertTrue("Expected $label left edge inside container: inner=$inner outer=$outer", inner.left >= outer.left)
        assertTrue("Expected $label right edge inside container: inner=$inner outer=$outer", inner.right <= outer.right)
    }

    private fun assertBoundsContained(label: String, inner: androidx.compose.ui.geometry.Rect, outer: androidx.compose.ui.geometry.Rect) {
        assertHorizontallyContained(label, inner, outer)
        assertTrue("Expected $label top edge inside container: inner=$inner outer=$outer", inner.top >= outer.top)
        assertTrue("Expected $label bottom edge inside container: inner=$inner outer=$outer", inner.bottom <= outer.bottom)
    }

    private fun assertMinimumTouchHeight(tag: String) {
        val height = composeRule.onNodeWithTag(tag, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
            .height
        val minimumHeight = with(composeRule.density) { 48.dp.toPx() }
        assertTrue("Expected $tag to be at least 48dp tall.", height >= minimumHeight)
    }

    private fun assertFilterOptionText(testKey: String, expected: String) {
        val text = composeRule
            .onNodeWithTag("$STATION_LIST_FILTER_OPTION_TAG_PREFIX$testKey")
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString(separator = "") { it.text }
        assertEquals(expected, text)
    }

    private fun filterFuelLabel(fuelType: FuelType): String = when (fuelType) {
        FuelType.GASOLINE -> "휘발유"
        FuelType.DIESEL -> "경유"
        FuelType.PREMIUM_GASOLINE -> "고급휘발유"
        FuelType.KEROSENE -> "등유"
        FuelType.LPG -> "LPG"
    }
}
