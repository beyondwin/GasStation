package com.gasstation.feature.watchlist

import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-rKR")
class WatchlistCheckTimeTest {
    private val resources: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources
    private val zone = ZoneId.of("Asia/Seoul")
    private val now = Instant.parse("2026-12-12T16:05:00Z")

    @Test
    fun `short ages use elapsed time even across midnight`() {
        mapOf(
            -1L to "방금 전",
            59L to "방금 전",
            60L to "1분 전",
            3599L to "59분 전",
            3600L to "1시간 전",
            7200L to "2시간 전",
            86399L to "23시간 전",
            86400L to "어제",
        ).forEach { (seconds, expected) ->
            assertEquals(expected, resources.checkAge(now.minusSeconds(seconds), now, zone))
        }
    }

    @Test
    fun `older prices use local calendar dates and retain the previous year`() {
        mapOf(
            "2026-12-11T14:59:00Z" to "2일 전",
            "2026-12-06T15:00:00Z" to "6일 전",
            "2026-12-06T14:59:00Z" to "12/6",
            "2025-12-12T16:05:00Z" to "2025/12/13",
        ).forEach { (seen, expected) ->
            assertEquals(expected, resources.checkAge(Instant.parse(seen), now, zone))
        }
    }

    @Test
    @Config(qualifiers = "en-rUS")
    fun `English durations select singular and plural`() {
        assertEquals("1 minute ago", resources.checkAge(now.minusSeconds(60), now, zone))
        assertEquals("2 minutes ago", resources.checkAge(now.minusSeconds(120), now, zone))
        assertEquals("2 hours ago", resources.checkAge(now.minusSeconds(7200), now, zone))
        assertEquals("2 days ago", resources.checkAge(now.minusSeconds(172800), now, zone))
    }
}
