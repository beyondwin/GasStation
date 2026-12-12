package com.gasstation.feature.stationlist

const val STATION_LIST_ROOT_TAG = "station-list-root"
const val STATION_LIST_WATCHLIST_ACTION_TAG = "station-list-watchlist-action"
const val STATION_LIST_WATCH_TOGGLE_TAG = "station-list-watch-toggle"

data class RefreshCompletion(val sequence: Long = 0, val succeeded: Boolean = false) {
    fun next(success: Boolean) = RefreshCompletion(sequence + 1, success)

    val tag: String
        get() = "station-refresh-$sequence-" + when {
            sequence == 0L -> "idle"
            succeeded -> "success"
            else -> "failure"
        }
}
