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
        "GrapheneOS profiles are separate. Install CallShield and turn on call screening in both the owner profile and any secondary profile where you answer calls. Android only sends calls to the profile currently on screen; a secondary profile in the background will not screen or block calls."

    fun render(state: ScreeningRoleState): ScreeningRoleUi =
        when {
            !state.isAvailable -> ScreeningRoleUi(
                title = "Call screening unavailable",
                body = "This Android profile does not offer call screening, so CallShield cannot block calls here.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Unavailable here",
                actionEnabled = false,
            )

            state.isHeld -> ScreeningRoleUi(
                title = "Call screening is active",
                body = "CallShield can screen incoming calls while this profile is open.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Screening is on",
                actionEnabled = false,
            )

            state.requestWasDenied -> ScreeningRoleUi(
                title = "Call screening is off",
                body = "CallShield cannot block calls in this profile until Android lets it screen calls. You can try again.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Request again",
                actionEnabled = true,
            )

            else -> ScreeningRoleUi(
                title = "Call screening is off",
                body = "Turn on call screening in this profile so CallShield can check incoming calls before they ring.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Turn on screening",
                actionEnabled = true,
            )
        }
}
