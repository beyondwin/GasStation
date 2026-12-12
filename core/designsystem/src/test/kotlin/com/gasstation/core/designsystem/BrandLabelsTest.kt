package com.gasstation.core.designsystem

import com.gasstation.core.model.Brand
import com.gasstation.core.model.BrandFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BrandLabelsTest {
    @Test
    fun `brand labels keep each alteul source meaning`() {
        assertEquals("자영알뜰", Brand.RTO.gasStationBrandLabel())
        assertEquals("고속도로알뜰", Brand.RTX.gasStationBrandLabel())
        assertEquals("농협알뜰", Brand.NHO.gasStationBrandLabel())
        assertEquals("자가상표", Brand.ETC.gasStationBrandLabel())
    }

    @Test
    fun `station rows and individual filters use the same brand label and corresponding logo`() {
        val individual = mapOf(
            BrandFilter.SKE to (Brand.SKE to "SK에너지"),
            BrandFilter.GSC to (Brand.GSC to "GS칼텍스"),
            BrandFilter.HDO to (Brand.HDO to "현대오일뱅크"),
            BrandFilter.SOL to (Brand.SOL to "S-OIL"),
            BrandFilter.E1G to (Brand.E1G to "E1"),
            BrandFilter.SKG to (Brand.SKG to "SK가스"),
            BrandFilter.ETC to (Brand.ETC to "자가상표"),
        )
        assertEquals(BrandFilter.entries.toSet(), individual.keys + BrandFilter.ALL + BrandFilter.ALTEUL)
        individual.forEach { (filter, identity) ->
            val (brand, label) = identity
            assertEquals(brand, filter.gasStationBrandFilterIconBrand())
            assertEquals(label, filter.gasStationBrandFilterLabel())
            assertEquals(label, brand.gasStationBrandLabel())
        }
    }

    @Test
    fun `grouped alteul filter uses one label and one representative logo`() {
        assertEquals("알뜰", BrandFilter.ALTEUL.gasStationBrandFilterLabel())
        assertEquals(Brand.RTO, BrandFilter.ALTEUL.gasStationBrandFilterIconBrand())
        assertEquals("전체", BrandFilter.ALL.gasStationBrandFilterLabel())
        assertNull(BrandFilter.ALL.gasStationBrandFilterIconBrand())
    }
}
