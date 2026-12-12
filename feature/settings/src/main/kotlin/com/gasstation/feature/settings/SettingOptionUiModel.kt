package com.gasstation.feature.settings

import com.gasstation.core.designsystem.string.StringResource
import com.gasstation.core.model.Brand

data class SettingOptionUiModel(
    val key: String,
    val label: StringResource,
    val action: SettingsAction,
    val isSelected: Boolean,
    val brandIconBrand: Brand? = null,
)
