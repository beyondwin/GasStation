package com.gasstation.domain.settings.usecase

import com.gasstation.domain.settings.SettingsRepository
import com.gasstation.domain.settings.model.UserPreferences
import javax.inject.Inject

public class ResetSearchFiltersUseCase @Inject public constructor(private val settingsRepository: SettingsRepository) {
    public suspend operator fun invoke(): UserPreferences = settingsRepository.updateUserPreferences { current ->
        val defaults = UserPreferences.default()
        current.copy(
            searchRadius = defaults.searchRadius,
            fuelType = defaults.fuelType,
            brandFilter = defaults.brandFilter,
        )
    }
}
