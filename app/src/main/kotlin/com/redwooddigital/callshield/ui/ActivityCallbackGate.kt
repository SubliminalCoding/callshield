package com.redwooddigital.callshield.ui

class ActivityCallbackGate {
    var isAlive: Boolean = true
        private set

    fun markDestroyed() {
        isAlive = false
    }

    fun runIfAlive(block: () -> Unit): Boolean {
        if (!isAlive) return false
        block()
        return true
    }
}
