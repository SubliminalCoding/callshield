package com.redwooddigital.callshield.share

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.StoredNumberRepositories
import com.redwooddigital.callshield.screening.ScreeningRulesRefresher
import com.redwooddigital.callshield.ui.ActivityCallbackGate
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.SecondaryButton
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.theme.CallShieldTheme
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

class ShareToBlockActivity : ComponentActivity() {
    private val databaseExecutor = Executors.newSingleThreadExecutor()
    private val callbackGate = ActivityCallbackGate()
    private val repository by lazy { StoredNumberRepositories.forContext(this) }
    private var uiState by mutableStateOf(ShareToBlockUiState())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        uiState = ShareToBlockUiState(sharedNumber = SharedPhoneNumberExtractor.extract(intent.sharedText()))
        setContent {
            CallShieldTheme {
                ShareToBlockScreen(
                    state = uiState,
                    onConfirm = ::blockSharedNumber,
                    onUndo = ::undoSharedNumber,
                    onClose = ::finish,
                )
            }
        }
    }

    override fun onDestroy() {
        callbackGate.markDestroyed()
        databaseExecutor.shutdown()
        super.onDestroy()
    }

    private fun blockSharedNumber() {
        val number = uiState.sharedNumber ?: return
        uiState = uiState.copy(isWorking = true, message = null)
        val appContext = applicationContext
        executeDatabaseTask {
            val existingEntry = repository.blockedEntries()
                .firstOrNull { it.normalizedNumber == number.normalizedNumber }
            val plan = ShareBlockPlan.forExistingEntry(existingEntry)
            val saved = if (plan.createdBlockedRule) {
                ShareRuleMutationPolicy.commitCreatedBlock(
                    saveRule = { repository.upsertBlockedNumber(number.normalizedNumber) },
                    refreshRules = { ScreeningRulesRefresher.refreshBlocking(appContext) },
                )
            } else {
                true
            }
            runOnUiThreadIfAlive {
                uiState = uiState.copy(
                    isWorking = false,
                    saved = saved,
                    shareBlockPlan = if (saved) plan else null,
                    message = if (saved) {
                        if (plan.createdBlockedRule) {
                            "${number.normalizedNumber} was added to your blocklist."
                        } else {
                            "${number.normalizedNumber} was already on your blocklist."
                        }
                    } else {
                        "That number could not be blocked."
                    },
                )
            }
        }
    }

    private fun undoSharedNumber() {
        val number = uiState.sharedNumber ?: return
        val plan = uiState.shareBlockPlan ?: return
        uiState = uiState.copy(isWorking = true, message = null)
        val appContext = applicationContext
        executeDatabaseTask {
            val refreshed = if (plan.createdBlockedRule) {
                ShareRuleMutationPolicy.commitUndoCreatedBlock(
                    deleteRule = { repository.deleteBlockedNumber(number.normalizedNumber) },
                    refreshRules = { ScreeningRulesRefresher.refreshBlocking(appContext) },
                )
            } else {
                true
            }
            runOnUiThreadIfAlive {
                uiState = uiState.copy(
                    isWorking = false,
                    saved = false,
                    shareBlockPlan = if (refreshed) null else plan,
                    message = if (!refreshed) {
                        "CallShield could not refresh screening yet."
                    } else if (plan.createdBlockedRule) {
                        "Removed from your blocklist."
                    } else {
                        "Kept your existing blocklist entry."
                    },
                )
            }
        }
    }

    private fun executeDatabaseTask(task: () -> Unit) {
        if (!ShareToBlockLifecyclePolicy.canStartWork(callbackGate.isAlive, databaseExecutor.isShutdown)) return
        try {
            databaseExecutor.execute {
                callbackGate.runIfAlive(task)
            }
        } catch (exception: RejectedExecutionException) {
            if (callbackGate.isAlive) throw exception
        }
    }

    private fun runOnUiThreadIfAlive(block: () -> Unit) {
        runOnUiThread {
            callbackGate.runIfAlive(block)
        }
    }
}

private data class ShareToBlockUiState(
    val sharedNumber: SharedPhoneNumber? = null,
    val isWorking: Boolean = false,
    val saved: Boolean = false,
    val shareBlockPlan: ShareBlockPlan? = null,
    val message: String? = null,
)

@Composable
private fun ShareToBlockScreen(
    state: ShareToBlockUiState,
    onConfirm: () -> Unit,
    onUndo: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            val number = state.sharedNumber
            SectionCard(
                title = when {
                    number == null -> "No phone number found"
                    state.saved -> "Number blocked"
                    else -> "Block this number?"
                },
                subtitle = when {
                    number == null -> "Share a phone number or tel link with CallShield."
                    state.saved -> "CallShield will stop matching calls before they ring."
                    else -> "Add this shared number to your blocklist."
                },
                icon = when {
                    number == null -> Icons.Filled.Warning
                    state.saved -> Icons.Filled.CheckCircle
                    else -> Icons.Filled.Clear
                },
            ) {
                if (number != null) {
                    Text(
                        text = number.displayNumber,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = number.normalizedNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                if (state.message != null) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when {
                        number == null -> {
                            PrimaryButton(
                                text = "Done",
                                onClick = onClose,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        state.saved -> {
                            SecondaryButton(
                                text = "Undo",
                                onClick = onUndo,
                                enabled = !state.isWorking,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            PrimaryButton(
                                text = "Done",
                                onClick = onClose,
                                enabled = !state.isWorking,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        else -> {
                            PrimaryButton(
                                text = "Block number",
                                onClick = onConfirm,
                                enabled = !state.isWorking,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            SecondaryButton(
                                text = "Cancel",
                                onClick = onClose,
                                enabled = !state.isWorking,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Intent.sharedText(): String? =
    listOfNotNull(
        dataString,
        getStringExtra(Intent.EXTRA_TEXT),
        getStringExtra(Intent.EXTRA_SUBJECT),
    ).firstOrNull { it.isNotBlank() }
