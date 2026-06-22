package com.redwooddigital.callshield.role

data class ScreeningRoleState(
    val isAvailable: Boolean,
    val isHeld: Boolean,
    val requestWasDenied: Boolean,
    /** True only when this phone is set up with more than one profile/user. */
    val isMultiUser: Boolean = false,
)

data class ScreeningRoleUi(
    val title: String,
    val body: String,
    val profileGuidance: String,
    val actionText: String,
    val actionEnabled: Boolean,
)

object ScreeningRoleOnboarding {
    // Standard Android: calls are only screened in the profile that's currently in
    // use. That almost never matters on a typical single-profile phone, so this
    // note is shown ONLY when the phone has more than one profile/user. No platform
    // name — works the same on stock Android, GrapheneOS, etc.
    private const val MULTI_PROFILE_GUIDANCE =
        "This phone has more than one profile. Turn CallShield on in each profile where you answer calls — Android only screens calls in the profile you're currently using."

    fun render(state: ScreeningRoleState): ScreeningRoleUi {
        val guidance = if (state.isMultiUser) MULTI_PROFILE_GUIDANCE else ""
        return when {
            !state.isAvailable -> ScreeningRoleUi(
                title = "Call protection is unavailable here",
                body = "This phone doesn't offer call screening, so CallShield can't block calls here.",
                profileGuidance = guidance,
                actionText = "Unavailable",
                actionEnabled = false,
            )

            state.isHeld -> ScreeningRoleUi(
                title = "CallShield is on",
                body = "CallShield is checking incoming calls before they ring.",
                profileGuidance = guidance,
                actionText = "On",
                actionEnabled = false,
            )

            state.requestWasDenied -> ScreeningRoleUi(
                title = "CallShield is off",
                body = "Turn on call protection so CallShield can block unwanted calls.",
                profileGuidance = guidance,
                actionText = "Try again",
                actionEnabled = true,
            )

            else -> ScreeningRoleUi(
                title = "Turn on CallShield",
                body = "Allow CallShield to check incoming calls before they ring.",
                profileGuidance = guidance,
                actionText = "Turn on",
                actionEnabled = true,
            )
        }
    }
}
