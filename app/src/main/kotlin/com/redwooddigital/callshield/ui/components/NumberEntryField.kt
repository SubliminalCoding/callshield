package com.redwooddigital.callshield.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.StoredNumberInput

/**
 * A labelled phone/prefix entry with inline E.164 validation and a submit button.
 * Polished friendly entry (auto-format, paste, contact picker) arrives in the
 * dedicated blocklist bead; this is the foundation-rough but fully-working seam.
 *
 * [initialValue]/[resetKey]: when [resetKey] changes the field re-seeds from
 * [initialValue] (used to prefill when editing an existing entry).
 */
@Composable
fun NumberEntryField(
    label: String,
    placeholder: String,
    buttonText: String,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialValue: String = "",
    resetKey: Any? = null,
    secondaryButtonText: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    var text by remember(resetKey) { mutableStateOf(initialValue) }
    var error by remember(resetKey) { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                error = null
            },
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = androidx.compose.material3.MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrimaryButton(
                text = buttonText,
                onClick = {
                    val raw = text.trim()
                    if (StoredNumberInput.normalizedOrNull(raw) == null) {
                        error = "Enter a phone number like +1 555 123 4567"
                        return@PrimaryButton
                    }
                    error = null
                    onSubmit(raw)
                    text = ""
                },
                modifier = Modifier.weight(1f),
            )
            if (secondaryButtonText != null && onSecondary != null) {
                SecondaryButton(
                    text = secondaryButtonText,
                    onClick = {
                        error = null
                        text = ""
                        onSecondary()
                    },
                )
            }
        }
    }
}
