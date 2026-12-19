package com.gasstation.core.network.station

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalKoreanCoordinateTransformTest {
    @Test
    fun `converter round-trips gangnam station exit 2 between WGS84 and KTM`() {
        val ktm = LocalKoreanCoordinateTransform.wgs84ToKtm(
            latitude = 37.497927,
            longitude = 127.027583,
        )

        assertTrue(ktm.x > 0.0)
        assertTrue(ktm.y > 0.0)

        val wgs84 = requireNotNull(
            LocalKoreanCoordinateTransform.ktmToWgs84(
                x = ktm.x,
                y = ktm.y,
            ),
        )

        assertEquals(37.497927, wgs84.latitude, 0.0005)
        assertEquals(127.027583, wgs84.longitude, 0.0005)
    }

    @Test
    fun `converter keeps the outermost Korean coordinates`() {
        listOf(
            33.11 to 126.16, // Marado
            37.97 to 124.60, // Baengnyeongdo
            37.24 to 131.87, // Dokdo
            38.61 to 128.45, // Goseong
        ).forEach { (latitude, longitude) ->
            val ktm = LocalKoreanCoordinateTransform.wgs84ToKtm(latitude, longitude)
            val wgs84 = requireNotNull(LocalKoreanCoordinateTransform.ktmToWgs84(ktm.x, ktm.y))

            assertEquals(latitude, wgs84.latitude, 0.00001)
            assertEquals(longitude, wgs84.longitude, 0.00001)
        }
    }

    @Test
    fun `converter rejects inputs outside the Korean KATEC range`() {
        assertNull(LocalKoreanCoordinateTransform.ktmToWgs84(x = 5_000_000.0, y = 5_000_000.0))
        assertNull(LocalKoreanCoordinateTransform.ktmToWgs84(x = 10_000_000.0, y = 0.0))
        assertNull(LocalKoreanCoordinateTransform.ktmToWgs84(x = -1.0, y = 500_000.0))
        assertNull(LocalKoreanCoordinateTransform.ktmToWgs84(x = 400_000.0, y = -1.0))
        assertNull(LocalKoreanCoordinateTransform.ktmToWgs84(x = 400_000.0, y = 1_000_001.0))
        assertNull(LocalKoreanCoordinateTransform.ktmToWgs84(x = Double.NaN, y = 500_000.0))
        assertNull(LocalKoreanCoordinateTransform.ktmToWgs84(x = 400_000.0, y = Double.NaN))
    }

    @Test
    fun `converter handles every input in the Korean KATEC range without throwing`() {
        for (x in 0..800_000 step STEP_METERS) {
            for (y in 0..1_000_000 step STEP_METERS) {
                val wgs84 = requireNotNull(LocalKoreanCoordinateTransform.ktmToWgs84(x.toDouble(), y.toDouble()))
                val ktm = LocalKoreanCoordinateTransform.wgs84ToKtm(wgs84.latitude, wgs84.longitude)

                assertEquals(x.toDouble(), ktm.x, 1.0)
                assertEquals(y.toDouble(), ktm.y, 1.0)
            }
        }
    }

    private companion object {
        const val STEP_METERS = 20_000
    }
}
