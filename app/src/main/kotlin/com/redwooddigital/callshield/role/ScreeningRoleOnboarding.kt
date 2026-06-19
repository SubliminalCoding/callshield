package com.redwooddigital.callshield.role

data class ScreeningRoleState(
    val isAvailable: Boolean,
    val isHeld: Boolean,
    val requestWasDenied: Boolean,
)

data class ScreeningRoleUi(
    val title: String,
    val body: String,
    val actionText: String,
    val actionEnabled: Boolean,
)

object ScreeningRoleOnboarding {
    fun render(state: ScreeningRoleState): ScreeningRoleUi =
        when {
            !state.isAvailable -> ScreeningRoleUi(
                title = "Call screening unavailable",
                body = "This Android profile does not expose the call screening role, so CallShield cannot screen calls here.",
                actionText = "Role unavailable",
                actionEnabled = false,
            )

            state.isHeld -> ScreeningRoleUi(
                title = "Call screening is active",
                body = "CallShield holds the screening role in this profile and can screen incoming calls while this profile is foreground.",
                actionText = "Role granted",
                actionEnabled = false,
            )

            state.requestWasDenied -> ScreeningRoleUi(
                title = "Call screening not granted",
                body = "CallShield cannot block calls until this profile grants the call screening role. You can request it again.",
                actionText = "Request again",
                actionEnabled = true,
            )

            else -> ScreeningRoleUi(
                title = "Call screening not granted",
                body = "Grant the call screening role in this profile so CallShield can screen incoming calls.",
                actionText = "Grant role",
                actionEnabled = true,
            )
        }
}
