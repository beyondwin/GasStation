package com.gasstation.core.designsystem

import com.gasstation.core.designsystem.string.StringResource
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.SearchRadius
import org.junit.Assert.assertEquals
import org.junit.Test

class PreferenceLabelsTest {
    @Test
    fun `radius and fuel values map to canonical shared resources`() {
        val radii = mapOf(
            SearchRadius.KM_3 to R.string.gas_station_radius_km3,
            SearchRadius.KM_4 to R.string.gas_station_radius_km4,
            SearchRadius.KM_5 to R.string.gas_station_radius_km5,
        )
        val fuels = mapOf(
            FuelType.GASOLINE to R.string.gas_station_fuel_gasoline,
            FuelType.DIESEL to R.string.gas_station_fuel_diesel,
            FuelType.PREMIUM_GASOLINE to R.string.gas_station_fuel_premium,
            FuelType.KEROSENE to R.string.gas_station_fuel_kerosene,
            FuelType.LPG to R.string.gas_station_fuel_lpg,
        )
        assertEquals(SearchRadius.entries.toSet(), radii.keys)
        assertEquals(FuelType.entries.toSet(), fuels.keys)
        radii.forEach { (radius, id) -> assertEquals(StringResource.fromId(id), radius.gasStationSearchRadiusLabel()) }
        fuels.forEach { (fuel, id) -> assertEquals(StringResource.fromId(id), fuel.gasStationFuelTypeLabel()) }
    }
}
