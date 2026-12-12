package com.gasstation.feature.settings

sealed interface SettingsEffect {
    val section: SettingsSection
    val id: Long

    data class SelectionSaved(override val section: SettingsSection, override val id: Long) : SettingsEffect

    data class SaveFailed(override val section: SettingsSection, override val id: Long) : SettingsEffect
}
