package com.redwooddigital.callshield.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareRuleMutationPolicyTest {

    @Test
    fun createdBlockReportsSuccessAfterSaveThenRefresh() {
        val events = mutableListOf<String>()

        val result = ShareRuleMutationPolicy.commitCreatedBlock(
            saveRule = { events += "save"; true },
            refreshRules = { events += "refresh"; true },
        )

        assertTrue(result)
        assertEquals(listOf("save", "refresh"), events)
    }

    @Test
    fun createdBlockDoesNotReportSuccessWhenRefreshFails() {
        val result = ShareRuleMutationPolicy.commitCreatedBlock(
            saveRule = { true },
            refreshRules = { false },
        )

        assertFalse(result)
    }

    @Test
    fun undoReportsCompletionAfterDeleteThenRefresh() {
        val events = mutableListOf<String>()

        val result = ShareRuleMutationPolicy.commitUndoCreatedBlock(
            deleteRule = { events += "delete" },
            refreshRules = { events += "refresh"; true },
        )

        assertTrue(result)
        assertEquals(listOf("delete", "refresh"), events)
    }
}
