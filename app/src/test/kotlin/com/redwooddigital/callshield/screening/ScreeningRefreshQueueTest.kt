package com.redwooddigital.callshield.screening

import java.util.Collections
import java.util.concurrent.Executors
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeningRefreshQueueTest {
    @Test
    fun blockingRefreshRunsAfterEarlierAsyncRefresh() {
        val executor = Executors.newSingleThreadExecutor()
        val queue = ScreeningRefreshQueue(executor)
        val events = Collections.synchronizedList(mutableListOf<String>())
        val asyncStarted = CountDownLatch(1)
        val releaseAsync = CountDownLatch(1)
        var blockingResult = false

        queue.refreshAsync {
            events += "async"
            asyncStarted.countDown()
            assertTrue(releaseAsync.await(2, TimeUnit.SECONDS))
            true
        }
        assertTrue(asyncStarted.await(2, TimeUnit.SECONDS))

        val blockingThread = Thread {
            blockingResult = queue.refreshBlocking {
                events += "blocking"
                true
            }
        }
        blockingThread.start()
        Thread.sleep(50)

        assertEquals(listOf("async"), events.toList())

        releaseAsync.countDown()
        blockingThread.join(2_000)

        assertEquals(listOf("async", "blocking"), events.toList())
        assertTrue(blockingResult)
        executor.shutdownNow()
    }
}
