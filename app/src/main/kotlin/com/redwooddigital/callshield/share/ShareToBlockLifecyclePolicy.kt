package com.redwooddigital.callshield.share

internal object ShareToBlockLifecyclePolicy {
    fun canStartWork(activityAlive: Boolean, executorShutdown: Boolean): Boolean =
        activityAlive && !executorShutdown
}
