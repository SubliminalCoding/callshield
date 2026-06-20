package com.redwooddigital.callshield.reliability

object BatteryOptimizationPromptPolicy {
    fun shouldPrompt(isIgnoringBatteryOptimizations: Boolean): Boolean =
        !isIgnoringBatteryOptimizations
}
