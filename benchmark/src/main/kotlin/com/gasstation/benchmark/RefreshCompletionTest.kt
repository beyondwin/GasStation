package com.gasstation.benchmark

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RefreshCompletionTest {
    @Test
    fun requiresNextSuccessfulCompletion() {
        assertEquals(2L, successfulCompletion("station-refresh-2-success", 2))
        for (tag in listOf(null, "station-refresh-1-success", "station-refresh-2-failure", "station-refresh-0-idle")) {
            assertTrue(runCatching { successfulCompletion(tag, 2) }.isFailure)
        }
    }
}
