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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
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
    isValidForSubmit: (String) -> Boolean = { StoredNumberInput.normalizedOrNull(it) != null },
) {
    // Use TextFieldValue (not a bare String) so we control the cursor. After the
    // as-you-type formatter inserts "(", ")", spaces or "-", a String field would
    // leave the cursor at a stale index and the next digit would land mid-string,
    // scrambling the order. We pin the caret to the end after every reformat,
    // which is correct for sequential phone entry.
    fun formatted(raw: String): TextFieldValue {
        val display = formatInput(raw)
        return TextFieldValue(text = display, selection = TextRange(display.length))
    }

    var text by remember(resetKey) { mutableStateOf(formatted(initialValue)) }
    var error by remember(resetKey) { mutableStateOf<String?>(null) }
    val clipboardManager = LocalClipboardManager.current

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = formatted(it.text)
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
                                text = formatted(pasted)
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
                    val raw = valueForSubmit(text.text)
                    if (!isValidForSubmit(raw)) {
                        error = errorText
                        return@PrimaryButton
                    }
                    error = null
                    onSubmit(raw)
                    text = formatted("")
                },
                modifier = Modifier.weight(1f),
            )
            if (secondaryButtonText != null && onSecondary != null) {
                SecondaryButton(
                    text = secondaryButtonText,
                    onClick = {
                        error = null
                        text = formatted("")
                        onSecondary()
                    },
                )
            }
        }
    }
}
