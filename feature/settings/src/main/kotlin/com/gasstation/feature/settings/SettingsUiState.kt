package com.gasstation.feature.settings

import com.gasstation.core.designsystem.gasStationBrandFilterIconBrand
import com.gasstation.core.designsystem.gasStationBrandFilterLabel
import com.gasstation.core.designsystem.gasStationFuelTypeLabel
import com.gasstation.core.designsystem.gasStationSearchRadiusLabel
import com.gasstation.core.designsystem.string.StringResource
import com.gasstation.core.model.BrandFilter
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.MapProvider
import com.gasstation.core.model.SearchRadius
import com.gasstation.core.model.SortOrder
import com.gasstation.domain.settings.model.UserPreferences

sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    data object LoadFailed : SettingsUiState

    data class Ready(val preferences: UserPreferences, val pendingSelection: SettingsAction.Selection? = null) : SettingsUiState {
        val savingSection: SettingsSection? get() = pendingSelection?.section
    }
}

fun SettingsUiState.Ready.selectedLabelFor(section: SettingsSection): StringResource = when (section) {
    SettingsSection.SearchRadius -> preferences.searchRadius.gasStationSearchRadiusLabel()
    SettingsSection.FuelType -> preferences.fuelType.gasStationFuelTypeLabel()
    SettingsSection.BrandFilter -> preferences.brandFilter.toLabel()
    SettingsSection.SortOrder -> preferences.sortOrder.toLabel()
    SettingsSection.MapProvider -> preferences.mapProvider.toLabel()
}

fun SettingsUiState.Ready.optionsFor(section: SettingsSection): List<SettingOptionUiModel> {
    val options = preferences.optionsFor(section)
    val pending = pendingSelection?.takeIf { it.section == section } ?: return options
    return options.map { it.copy(isSelected = it.action == pending) }
}

private fun UserPreferences.optionsFor(section: SettingsSection): List<SettingOptionUiModel> = when (section) {
    SettingsSection.SearchRadius -> SearchRadius.entries.map { option ->
        SettingOptionUiModel(
            key = option.name,
            label = option.gasStationSearchRadiusLabel(),
            action = SettingsAction.SearchRadiusSelected(option),
            isSelected = searchRadius == option,
        )
    }

    SettingsSection.FuelType -> FuelType.entries.map { option ->
        SettingOptionUiModel(
            key = option.name,
            label = option.gasStationFuelTypeLabel(),
            action = SettingsAction.FuelTypeSelected(option),
            isSelected = fuelType == option,
        )
    }

    SettingsSection.BrandFilter -> BrandFilter.entries.map { option ->
        SettingOptionUiModel(
            key = option.name,
            label = option.toLabel(),
            action = SettingsAction.BrandFilterSelected(option),
            isSelected = brandFilter == option,
            brandIconBrand = option.gasStationBrandFilterIconBrand(),
        )
    }

    SettingsSection.SortOrder -> SortOrder.entries.map { option ->
        SettingOptionUiModel(
            key = option.name,
            label = option.toLabel(),
            action = SettingsAction.SortOrderSelected(option),
            isSelected = sortOrder == option,
        )
    }

    SettingsSection.MapProvider -> MapProvider.entries.map { option ->
        SettingOptionUiModel(
            key = option.name,
            label = option.toLabel(),
            action = SettingsAction.MapProviderSelected(option),
            isSelected = mapProvider == option,
        )
    }
}

internal fun BrandFilter.toLabel(): StringResource = when (this) {
    BrandFilter.ALL -> StringResource.fromId(R.string.settings_all_brands)
    else -> StringResource.raw(gasStationBrandFilterLabel())
}

internal fun SortOrder.toLabel(): StringResource = when (this) {
    SortOrder.DISTANCE -> StringResource.fromId(R.string.settings_sort_distance_label)
    SortOrder.PRICE -> StringResource.fromId(R.string.settings_sort_price_label)
}

internal fun MapProvider.toLabel(): StringResource = when (this) {
    MapProvider.TMAP -> StringResource.fromId(R.string.settings_map_tmap)
    MapProvider.KAKAO_MAP -> StringResource.fromId(R.string.settings_map_kakao)
    MapProvider.NAVER_MAP -> StringResource.fromId(R.string.settings_map_naver)
}
