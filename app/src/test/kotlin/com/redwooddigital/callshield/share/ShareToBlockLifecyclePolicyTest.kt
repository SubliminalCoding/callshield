package com.redwooddigital.callshield.share

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareToBlockLifecyclePolicyTest {
    @Test
    fun workCanOnlyStartWhileActivityIsAliveAndExecutorIsOpen() {
        assertTrue(
            ShareToBlockLifecyclePolicy.canStartWork(
                activityAlive = true,
                executorShutdown = false,
            )
        )
        assertFalse(
            ShareToBlockLifecyclePolicy.canStartWork(
                activityAlive = false,
                executorShutdown = false,
            )
        )
        assertFalse(
            ShareToBlockLifecyclePolicy.canStartWork(
                activityAlive = true,
                executorShutdown = true,
            )
        )
    }
}
