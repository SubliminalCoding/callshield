package com.redwooddigital.callshield.role

data class ScreeningRoleState(
    val isAvailable: Boolean,
    val isHeld: Boolean,
    val requestWasDenied: Boolean,
)

data class ScreeningRoleUi(
    val title: String,
    val body: String,
    val profileGuidance: String,
    val actionText: String,
    val actionEnabled: Boolean,
)

object ScreeningRoleOnboarding {
    private const val GRAPHENEOS_PROFILE_GUIDANCE =
        "GrapheneOS profiles are separate. Install CallShield and grant this role in both the owner profile and any secondary profile where you answer calls. Android only sends calls to the foreground profile; a backgrounded secondary profile will not screen or block calls."

    fun render(state: ScreeningRoleState): ScreeningRoleUi =
        when {
            !state.isAvailable -> ScreeningRoleUi(
                title = "Call screening unavailable",
                body = "This Android profile does not expose the call screening role, so CallShield cannot screen calls here.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Role unavailable",
                actionEnabled = false,
            )

            state.isHeld -> ScreeningRoleUi(
                title = "Call screening is active",
                body = "CallShield holds the screening role in this profile and can screen incoming calls while this profile is foreground.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Role granted",
                actionEnabled = false,
            )

            state.requestWasDenied -> ScreeningRoleUi(
                title = "Call screening not granted",
                body = "CallShield cannot block calls until this profile grants the call screening role. You can request it again.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Request again",
                actionEnabled = true,
            )

            else -> ScreeningRoleUi(
                title = "Call screening not granted",
                body = "Grant the call screening role in this profile so CallShield can screen incoming calls.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Grant role",
                actionEnabled = true,
            )
        }
}
