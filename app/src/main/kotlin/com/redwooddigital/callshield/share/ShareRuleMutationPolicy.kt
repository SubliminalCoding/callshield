package com.redwooddigital.callshield.share

internal object ShareRuleMutationPolicy {
    fun commitCreatedBlock(
        saveRule: () -> Boolean,
        refreshRules: () -> Boolean,
    ): Boolean {
        if (!saveRule()) return false
        return refreshRules()
    }

    fun commitUndoCreatedBlock(
        deleteRule: () -> Unit,
        refreshRules: () -> Boolean,
    ): Boolean {
        deleteRule()
        return refreshRules()
    }
}
