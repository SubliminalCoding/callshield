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
        "GrapheneOS keeps profiles separate. Install CallShield and turn it on in the owner profile and each secondary profile where you answer calls. Android sends calls only to the foreground profile; a backgrounded secondary profile will not screen or block calls."

    fun render(state: ScreeningRoleState): ScreeningRoleUi =
        when {
            !state.isAvailable -> ScreeningRoleUi(
                title = "Call protection is unavailable here",
                body = "This Android profile does not offer call screening, so CallShield cannot block calls here.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Unavailable",
                actionEnabled = false,
            )

            state.isHeld -> ScreeningRoleUi(
                title = "CallShield is on",
                body = "CallShield can check incoming calls while this profile is open.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "On",
                actionEnabled = false,
            )

            state.requestWasDenied -> ScreeningRoleUi(
                title = "CallShield is off",
                body = "Turn on call protection in this profile before CallShield can block unwanted calls here.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Try again",
                actionEnabled = true,
            )

            else -> ScreeningRoleUi(
                title = "Turn on CallShield",
                body = "Allow CallShield to check incoming calls in this profile before they ring.",
                profileGuidance = GRAPHENEOS_PROFILE_GUIDANCE,
                actionText = "Turn on",
                actionEnabled = true,
            )
        }
}
