package com.gasstation.feature.settings

import com.gasstation.core.model.BrandFilter
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.MapProvider
import com.gasstation.core.model.SearchRadius
import com.gasstation.core.model.SortOrder

sealed interface SettingsAction {
    data object RetryLoad : SettingsAction
    sealed class Selection(val section: SettingsSection) : SettingsAction
    data class SortOrderSelected(val sortOrder: SortOrder) : Selection(SettingsSection.SortOrder)
    data class FuelTypeSelected(val fuelType: FuelType) : Selection(SettingsSection.FuelType)
    data class SearchRadiusSelected(val radius: SearchRadius) : Selection(SettingsSection.SearchRadius)
    data class BrandFilterSelected(val brandFilter: BrandFilter) : Selection(SettingsSection.BrandFilter)
    data class MapProviderSelected(val mapProvider: MapProvider) : Selection(SettingsSection.MapProvider)
}
