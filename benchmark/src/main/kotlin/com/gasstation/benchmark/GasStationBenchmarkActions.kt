package com.gasstation.benchmark

import java.util.regex.Pattern
import android.content.Intent
import android.os.SystemClock
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

internal const val TARGET_PACKAGE = "com.gasstation.demo"

private const val WAIT_TIMEOUT_MS = 20_000L
private const val TARGET_ACTIVITY = "com.gasstation.MainActivity"
private const val COARSE_LOCATION_PERMISSION = "android.permission.ACCESS_COARSE_LOCATION"
private const val FINE_LOCATION_PERMISSION = "android.permission.ACCESS_FINE_LOCATION"
private const val REFRESH_ACTION_DESCRIPTION = "새로고침"
private val completed = Pattern.compile("station-refresh-([1-9][0-9]*)-(success|failure)")
private const val BOTTOM_NAV_WATCHLIST_TAG = "bottom-nav-watchlist"
private const val STATION_LIST_WATCH_TOGGLE_TAG = "station-list-watch-toggle"
private const val WATCHLIST_CARD_TAG = "watchlist-card"

internal fun MacrobenchmarkScope.launchStationList() {
    grantLocationPermissions()
    pressHome()
    startGasStationActivityAndWait()
    waitForStationListContent()
}

internal fun MacrobenchmarkScope.startGasStationActivityAndWait() {
    startActivityAndWait { intent ->
        intent.action = Intent.ACTION_MAIN
        intent.addCategory(Intent.CATEGORY_LAUNCHER)
        intent.setClassName(TARGET_PACKAGE, TARGET_ACTIVITY)
    }
}

private fun MacrobenchmarkScope.waitForCompletion(sequence: Long? = null): Long {
    val pattern = sequence?.let { Pattern.compile("station-refresh-($it)-(success|failure)") } ?: completed
    val tag = readStable {
        device.wait(Until.findObject(By.res(pattern).enabled(true)), WAIT_TIMEOUT_MS)?.resourceName
    }
    return successfulCompletion(tag, sequence)
}

internal fun successfulCompletion(tag: String?, expected: Long?): Long {
    val match = completed.matcher(checkNotNull(tag) { "Timed out waiting for refresh $expected" })
    check(match.matches() && match.group(2) == "success") { "Refresh did not succeed: $tag" }
    val sequence = match.group(1)!!.toLong()
    check(expected == null || sequence == expected) { "Expected completion $expected, got $sequence" }
    return sequence
}

internal fun MacrobenchmarkScope.grantLocationPermissions() {
    device.executeShellCommand("pm grant $TARGET_PACKAGE $COARSE_LOCATION_PERMISSION")
    device.executeShellCommand("pm grant $TARGET_PACKAGE $FINE_LOCATION_PERMISSION")
}

internal fun MacrobenchmarkScope.waitForStationListContent(): UiObject2 =
    waitForObject(
        selector = resourceId(STATION_LIST_WATCH_TOGGLE_TAG),
        label = "station-list watch toggle resource id '$STATION_LIST_WATCH_TOGGLE_TAG'",
    )

internal fun MacrobenchmarkScope.refreshStationList() {
    val before = waitForCompletion()
    val bounds = readStable {
        waitForObject(
            selector = resourceId("station-refresh-$before-success"),
            label = "refresh action '$REFRESH_ACTION_DESCRIPTION'",
        ).visibleBounds
    }
    check(device.click(bounds.centerX(), bounds.centerY()))
    waitForCompletion(before + 1)
    waitForStationListContent()
}

internal fun MacrobenchmarkScope.scrollStationList() {
    val width = device.displayWidth
    val height = device.displayHeight
    device.swipe(
        width / 2,
        (height * 0.78f).toInt(),
        width / 2,
        (height * 0.28f).toInt(),
        16,
    )
    device.waitForIdle()
}

// Accessibility idle can occur during a fling. Sample the actual row positions before tapping.
internal fun MacrobenchmarkScope.waitForScrollToSettle() {
    val deadline = SystemClock.elapsedRealtime() + WAIT_TIMEOUT_MS
    var previous = emptyList<Pair<String?, Int>>()
    while (SystemClock.elapsedRealtime() < deadline) {
        val current = readStable {
            device.findObjects(resourceId(STATION_LIST_WATCH_TOGGLE_TAG))
                .map { it.contentDescription to it.visibleBounds.centerY() }
        }
        if (current.isNotEmpty() && current == previous) return
        previous = current
        SystemClock.sleep(100)
    }
    error("Watch toggle positions did not settle")
}

internal fun MacrobenchmarkScope.openWatchlistWithSavedStation() {
    waitForStationListContent()
    device.waitForIdle()
    val bounds = readStable {
        val candidates = device.findObjects(resourceId(STATION_LIST_WATCH_TOGGLE_TAG))
        val centre = device.displayHeight * 2 / 3
        checkNotNull(candidates.map { it.visibleBounds }.minByOrNull { kotlin.math.abs(it.centerY() - centre) }) {
            "No visible watch toggle"
        }
    }
    check(device.click(bounds.centerX(), bounds.centerY()))
    device.waitForIdle()
    clickStable(
        selector = resourceId(BOTTOM_NAV_WATCHLIST_TAG),
        label = "watchlist bottom navigation resource id '$BOTTOM_NAV_WATCHLIST_TAG'",
    )
    waitForObject(
        selector = resourceId(WATCHLIST_CARD_TAG),
        label = "watchlist card resource id '$WATCHLIST_CARD_TAG'",
    )
}

private fun resourceId(tag: String): BySelector = By.res(tag)

private fun <T> MacrobenchmarkScope.readStable(read: () -> T): T {
    repeat(3) {
        try {
            return read()
        } catch (stale: StaleObjectException) {
            if (it == 2) throw stale
            device.waitForIdle()
        }
    }
    error("No stable UI node")
}

private fun MacrobenchmarkScope.clickStable(selector: BySelector, label: String) {
    var lastError: Throwable? = null
    repeat(3) {
        try {
            waitForObject(selector, label).click()
            device.waitForIdle()
            return
        } catch (error: StaleObjectException) {
            lastError = error
            device.waitForIdle()
        }
    }
    throw IllegalStateException(
        "Stale UI object kept invalidating while clicking $label",
        lastError,
    )
}

private fun MacrobenchmarkScope.waitForObject(selector: BySelector, label: String): UiObject2 {
    check(device.wait(Until.hasObject(selector), WAIT_TIMEOUT_MS)) {
        "Timed out after ${WAIT_TIMEOUT_MS}ms waiting for $label"
    }
    return requireNotNull(device.findObject(selector)) {
        "UiAutomator reported $label but findObject returned null"
    }
}
