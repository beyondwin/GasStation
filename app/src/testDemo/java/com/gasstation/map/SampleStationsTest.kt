package com.gasstation.map

import com.gasstation.core.model.MapProvider
import com.gasstation.domain.station.model.MapLaunchOutcome
import org.junit.Assert.assertEquals
import org.junit.Test

class SampleStationsTest {
    private val opened = mutableListOf<ExternalMapRequest>()
    private val launcher = ExternalMapLauncher { request ->
        opened += request
        MapLaunchOutcome.StoreOpened
    }
    private val request = ExternalMapRequest("station-1", MapProvider.TMAP, "강남주유소", null, null, 37.5, 127.0)

    @Test
    fun `sample stations show a notice and real stations open the map`() {
        assertEquals(MapLaunchOutcome.DemoNotice, launcher.openUnlessSample(request.copy(stationId = "DEMO-RTO-001")))
        assertEquals(MapLaunchOutcome.DemoNotice, launcher.openUnlessSample(request.copy(stationId = "DEMO-ETC-001")))
        assertEquals(emptyList<ExternalMapRequest>(), opened)

        assertEquals(MapLaunchOutcome.StoreOpened, launcher.openUnlessSample(request))
        assertEquals(listOf(request), opened)
    }
}
