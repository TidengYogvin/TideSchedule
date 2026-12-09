package com.tideng.schedule.data

import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 预抓请求间隔必须落在 1.5–3 秒，且每次重新取值，不能固定成常数。
 */
class PrefetchDelayTest {

    @Test
    fun delayAlwaysWithinOnePointFiveToThreeSeconds() {
        val random = Random(20261209)
        repeat(10_000) {
            val delay = prefetchDelayMs(random)
            assertTrue("delay=$delay 超出 1500–3000ms", delay in 1500L..3000L)
        }
    }

    @Test
    fun delayIsReRandomizedEachTime() {
        val random = Random(7)
        val samples = List(64) { prefetchDelayMs(random) }
        assertTrue("间隔不应固定，实际取值=$samples", samples.distinct().size > 1)
    }
}
