package com.gasstation.data.station

import com.gasstation.domain.station.StationRefreshException
import com.gasstation.domain.station.StationRefreshFailureReason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class StationRetryPolicyTest {

    private val policy = StationRetryPolicy()

    @Test
    fun `success on first attempt reports no retry`() = runTest {
        var callCount = 0

        val result = policy.execute {
            callCount += 1
            "ok"
        }

        assertEquals(RetryExecutionResult.Success("ok", retryReason = null), result)
        assertEquals(1, callCount)
    }

    @Test
    fun `timeout failure retries once and succeeds`() = runTest {
        var callCount = 0

        val result = policy.execute {
            callCount += 1
            if (callCount == 1) {
                throw StationRefreshException(StationRefreshFailureReason.Timeout)
            }
            "ok"
        }

        assertEquals(RetryExecutionResult.Success("ok", StationRefreshFailureReason.Timeout), result)
        assertEquals(2, callCount)
    }

    @Test
    fun `network failure retries once and succeeds`() = runTest {
        var callCount = 0

        val result = policy.execute {
            callCount += 1
            if (callCount == 1) {
                throw StationRefreshException(StationRefreshFailureReason.Network)
            }
            "ok"
        }

        assertEquals(RetryExecutionResult.Success("ok", StationRefreshFailureReason.Network), result)
        assertEquals(2, callCount)
    }

    @Test
    fun `http 408 retries once`() = runTest {
        assertRetriesOnce(StationRefreshFailureReason.Http(408))
    }

    @Test
    fun `http 429 retries once`() = runTest {
        assertRetriesOnce(StationRefreshFailureReason.Http(429))
    }

    @Test
    fun `http 500 and 599 retry once`() = runTest {
        assertRetriesOnce(StationRefreshFailureReason.Http(500))
        assertRetriesOnce(StationRefreshFailureReason.Http(599))
    }

    @Test
    fun `http 404 does not retry`() = runTest {
        assertDoesNotRetry(StationRefreshFailureReason.Http(404))
    }

    @Test
    fun `retryable failure retries once then reports both failures`() = runTest {
        var callCount = 0

        val result = policy.execute<String> {
            callCount += 1
            val reason = if (callCount == 1) StationRefreshFailureReason.Timeout else StationRefreshFailureReason.Network
            throw StationRefreshException(reason)
        }

        val failure = assertIs<RetryExecutionResult.Failure>(result)
        assertEquals(StationRefreshFailureReason.Network, failure.exception.reason)
        assertEquals(StationRefreshFailureReason.Timeout, failure.retryReason)
        assertEquals(2, callCount)
    }

    @Test
    fun `unexpected retry exception propagates`() = runTest {
        var callCount = 0

        assertFailsWith<IllegalStateException> {
            policy.execute {
                callCount += 1
                if (callCount == 1) {
                    throw StationRefreshException(StationRefreshFailureReason.Network)
                }
                throw IllegalStateException("unexpected")
            }
        }

        assertEquals(2, callCount)
    }

    @Test
    fun `invalid payload does not retry`() = runTest {
        assertDoesNotRetry(StationRefreshFailureReason.InvalidPayload)
    }

    @Test
    fun `unknown failure does not retry`() = runTest {
        assertDoesNotRetry(StationRefreshFailureReason.Unknown)
    }

    @Test
    fun `cancellation is never retried`() = runTest {
        var callCount = 0

        assertFailsWith<CancellationException> {
            policy.execute<String> {
                callCount += 1
                throw CancellationException("cancelled")
            }
        }

        assertEquals(1, callCount)
    }

    @Test
    fun `non station refresh exception is not retried`() = runTest {
        var callCount = 0

        assertFailsWith<IllegalStateException> {
            policy.execute {
                callCount += 1
                throw IllegalStateException("unexpected")
            }
        }

        assertEquals(1, callCount)
    }

    @Test
    fun `retry waits 500ms before second attempt`() = runTest {
        var callCount = 0
        val attemptTimes = mutableListOf<Long>()

        policy.execute {
            callCount += 1
            attemptTimes += testScheduler.currentTime
            if (callCount == 1) {
                throw StationRefreshException(StationRefreshFailureReason.Network)
            }
            "ok"
        }

        assertEquals(listOf(0L, 500L), attemptTimes)
    }

    private suspend fun assertRetriesOnce(reason: StationRefreshFailureReason) {
        var callCount = 0

        val result = policy.execute {
            callCount += 1
            if (callCount == 1) throw StationRefreshException(reason)
            "ok"
        }

        assertEquals(RetryExecutionResult.Success("ok", reason), result)
        assertEquals(2, callCount)
    }

    private suspend fun assertDoesNotRetry(reason: StationRefreshFailureReason) {
        var callCount = 0

        val result = policy.execute<String> {
            callCount += 1
            throw StationRefreshException(reason)
        }

        val failure = assertIs<RetryExecutionResult.Failure>(result)
        assertEquals(reason, failure.exception.reason)
        assertEquals(null, failure.retryReason)
        assertEquals(1, callCount)
    }
}
