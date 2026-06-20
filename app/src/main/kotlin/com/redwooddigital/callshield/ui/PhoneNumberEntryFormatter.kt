package com.redwooddigital.callshield.ui

/**
 * Friendly phone-number entry helpers for UI text fields.
 *
 * The data layer still stores normalized international numbers. The UI should
 * not force most US users to type "+1"; a ten-digit number is submitted as a
 * US number, while explicit international numbers keep their leading plus.
 */
object PhoneNumberEntryFormatter {
    fun formatForEditing(raw: String): String {
        val hasLeadingPlus = raw.trimStart().startsWith("+")
        val digits = raw.filter(Char::isDigit).take(15)
        if (digits.isEmpty()) return if (hasLeadingPlus) "+" else ""

        return when {
            hasLeadingPlus && digits.startsWith("1") -> formatNanpWithCountryCode(digits)
            !hasLeadingPlus && digits.length <= 10 -> formatNanpLocal(digits)
            !hasLeadingPlus && digits.length == 11 && digits.startsWith("1") ->
                formatNanpWithCountryCode(digits)
            hasLeadingPlus -> formatInternational(digits)
            else -> digits
        }
    }

    fun valueForSubmit(displayValue: String): String {
        val hasLeadingPlus = displayValue.trimStart().startsWith("+")
        val digits = displayValue.filter(Char::isDigit)
        return when {
            hasLeadingPlus && digits.isNotEmpty() -> "+$digits"
            digits.length == 10 -> "+1$digits"
            digits.length == 11 && digits.startsWith("1") -> "+$digits"
            else -> displayValue.trim()
        }
    }

    private fun formatNanpLocal(digits: String): String =
        when {
            digits.length <= 3 -> digits
            digits.length <= 6 -> "(${digits.take(3)}) ${digits.drop(3)}"
            else -> "(${digits.take(3)}) ${digits.substring(3, 6)}-${digits.drop(6)}"
        }

    private fun formatNanpWithCountryCode(digits: String): String {
        val subscriber = digits.drop(1)
        return if (subscriber.isEmpty()) {
            "+1"
        } else {
            "+1 ${formatNanpLocal(subscriber)}"
        }
    }

    private fun formatInternational(digits: String): String =
        buildString {
            append("+")
            digits.forEachIndexed { index, digit ->
                if (index > 0 && index % 3 == 0) append(" ")
                append(digit)
            }
        }
}
