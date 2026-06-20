package com.redwooddigital.callshield.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.StoredNumberInput
import com.redwooddigital.callshield.ui.PhoneNumberEntryFormatter

/**
 * A labelled phone/prefix entry with friendly display formatting, optional paste
 * and contact-pick assists, inline validation, and a submit button.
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
    allowPaste: Boolean = false,
    onPickContact: (() -> Unit)? = null,
    errorText: String = "Enter a phone number like (555) 123-4567. For numbers outside the US, add the country code.",
    formatInput: (String) -> String = PhoneNumberEntryFormatter::formatForEditing,
    valueForSubmit: (String) -> String = PhoneNumberEntryFormatter::valueForSubmit,
) {
    var text by remember(resetKey) {
        mutableStateOf(formatInput(initialValue))
    }
    var error by remember(resetKey) { mutableStateOf<String?>(null) }
    val clipboardManager = LocalClipboardManager.current

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = formatInput(it)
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
        if (allowPaste || onPickContact != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (allowPaste) {
                    SecondaryButton(
                        text = "Paste",
                        onClick = {
                            val pasted = clipboardManager.getText()?.text.orEmpty()
                            if (pasted.isBlank()) {
                                error = "Nothing is copied yet."
                            } else {
                                text = formatInput(pasted)
                                error = null
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (onPickContact != null) {
                    SecondaryButton(
                        text = "Pick contact",
                        onClick = onPickContact,
                        icon = Icons.Filled.Phone,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrimaryButton(
                text = buttonText,
                onClick = {
                    val raw = valueForSubmit(text)
                    if (StoredNumberInput.normalizedOrNull(raw) == null) {
                        error = errorText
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
