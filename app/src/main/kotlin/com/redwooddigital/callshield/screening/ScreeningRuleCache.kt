package com.redwooddigital.callshield.screening

object ScreeningRuleCache {
    fun replace(ruleSets: ScreeningRuleSets): ScreeningRuleSets {
        val normalized = ruleSets.normalized()
        BlockDecider.replaceRuleSets(normalized)
        return normalized
    }

    fun refreshFrom(loadRuleSets: () -> ScreeningRuleSets): ScreeningRuleSets =
        replace(loadRuleSets())
}
