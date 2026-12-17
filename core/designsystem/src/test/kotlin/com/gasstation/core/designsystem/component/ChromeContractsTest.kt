package com.gasstation.core.designsystem.component

import androidx.compose.ui.graphics.Color
import com.gasstation.core.designsystem.ColorBlack
import com.gasstation.core.designsystem.ColorSupportError
import com.gasstation.core.designsystem.ColorSupportInfo
import com.gasstation.core.designsystem.ColorSupportSuccess
import com.gasstation.core.designsystem.ColorSurface
import com.gasstation.core.designsystem.ColorYellow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ChromeContractsTest {
    @Test
    fun `status banner title is required`() {
        assertThrows(IllegalArgumentException::class.java) {
            StatusBannerContent(title = "   ")
        }
    }

    @Test
    fun `status banner body cannot be blank when provided`() {
        assertThrows(IllegalArgumentException::class.java) {
            StatusBannerContent(
                title = "오래된 결과를 표시 중입니다.",
                body = "   ",
            )
        }
    }

    @Test
    fun `status banner tone visuals expose renderer consumed colors and marks`() {
        val visuals = GasStationStatusTone.entries.associateWith { tone -> tone.visual() }

        visuals.forEach { (tone, visual) ->
            assertRendererColor("$tone symbol container", visual.symbolContainerColor)
            assertRendererColor("$tone symbol content", visual.symbolContentColor)
            assertTrue(
                "$tone symbol mark should be visible on its container.",
                visual.symbolContentColor != visual.symbolContainerColor,
            )
        }
        assertEquals(
            "Each status tone should draw a distinct decorative mark.",
            GasStationStatusTone.entries.size,
            visuals.values.map { visual -> visual.symbolMark }.toSet().size,
        )
        assertEquals(ColorSupportInfo, visuals.getValue(GasStationStatusTone.Info).symbolContainerColor)
        assertEquals(ColorSupportSuccess, visuals.getValue(GasStationStatusTone.Success).symbolContainerColor)
        assertEquals(ColorBlack, visuals.getValue(GasStationStatusTone.Warning).symbolContainerColor)
        assertEquals(ColorSupportError, visuals.getValue(GasStationStatusTone.Error).symbolContainerColor)
        assertEquals(ColorYellow, visuals.getValue(GasStationStatusTone.Warning).symbolContentColor)
        assertEquals(ColorSurface, visuals.getValue(GasStationStatusTone.Error).symbolContentColor)
    }

    @Test
    fun `guidance card title body and optional action label are required`() {
        assertThrows(IllegalArgumentException::class.java) {
            GuidanceCardContent(title = "   ", body = "안내")
        }
        assertThrows(IllegalArgumentException::class.java) {
            GuidanceCardContent(title = "위치 권한이 필요합니다.", body = "   ")
        }
        assertThrows(IllegalArgumentException::class.java) {
            GuidanceCardContent(
                title = "위치 권한이 필요합니다.",
                body = "안내",
                actionLabel = "   ",
            )
        }
    }

    private fun assertRendererColor(name: String, color: Color) {
        assertTrue("$name should be nontransparent.", color.alpha > 0f)
    }
}
