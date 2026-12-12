package com.gasstation.navigation

import com.gasstation.core.model.Coordinates
import com.gasstation.feature.settings.SettingsSection

sealed interface GasStationDestination {
    val route: String

    data object StationList : GasStationDestination {
        override val route: String = "station-list"
    }

    data object Settings : GasStationDestination {
        override val route: String = "settings"
    }

    data object SettingsDetail : GasStationDestination {
        const val SECTION_ARG: String = "section"

        override val route: String = "settings/{$SECTION_ARG}"

        fun createRoute(section: SettingsSection): String = "settings/${section.routeSegment}"
    }

    data object Watchlist : GasStationDestination {
        override val route: String = "watchlist/{latitude}/{longitude}"

        const val WITHOUT_ORIGIN = "watchlist/none/none"

        fun createRoute(coordinates: Coordinates?): String =
            if (coordinates == null) WITHOUT_ORIGIN else "watchlist/${coordinates.latitude}/${coordinates.longitude}"
    }
}
