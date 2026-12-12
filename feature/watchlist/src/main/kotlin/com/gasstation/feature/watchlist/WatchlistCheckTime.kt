package com.gasstation.feature.watchlist

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

internal val LocalWatchlistClock = staticCompositionLocalOf { Clock.systemDefaultZone() }

// One foreground timer for the list. Reading the clock never requests new prices.
@Composable
internal fun watchlistNow(latest: Instant): Instant {
    val clock = LocalWatchlistClock.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(clock.instant(), lifecycle, clock, latest) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = clock.instant()
                val elapsed = Duration.between(latest, value).toMillis().coerceAtLeast(0)
                delay(60_000L - elapsed % 60_000L)
            }
        }
    }
    return now
}

internal fun Resources.checkAge(seen: Instant, now: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
    val minutes = Duration.between(seen, now).toMinutes()
    val date = seen.atZone(zone).toLocalDate()
    val today = now.atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(date, today)
    return when {
        minutes < 1 -> getString(R.string.watchlist_just_now)

        minutes < 60 -> getQuantityString(R.plurals.watchlist_minutes_ago, minutes.toInt(), minutes.toInt())

        minutes < 1440 -> {
            val hours = (minutes / 60).toInt()
            getQuantityString(R.plurals.watchlist_hours_ago, hours, hours)
        }

        days == 1L -> getString(R.string.watchlist_yesterday)

        days < 7 -> getQuantityString(R.plurals.watchlist_days_ago, days.toInt(), days.toInt())

        else -> date.format(DateTimeFormatter.ofPattern(if (date.year == today.year) "M/d" else "yyyy/M/d"))
    }
}
