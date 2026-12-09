package com.redwooddigital.callshield.screening

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.redwooddigital.callshield.R
import com.redwooddigital.callshield.data.ScreeningModeSettings

/**
 * Quick Settings tile: one tap to only let contacts (and your allow list) ring,
 * e.g. for a meeting or focus time. Same setting as the in-app switch.
 */
class ContactsOnlyTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        render()
    }

    override fun onClick() {
        super.onClick()
        val settings = ScreeningModeSettings(this)
        settings.setContactsOnlyMode(!settings.isContactsOnlyMode())
        ScreeningRulesRefresher.refreshAsync(this)
        render()
    }

    private fun render() {
        val tile = qsTile ?: return
        val on = ScreeningModeSettings(this).isContactsOnlyMode()
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = LABEL
        tile.icon = Icon.createWithResource(this, R.drawable.ic_notification_shield)
        tile.subtitle = if (on) "On" else "Off"
        tile.contentDescription = if (on) "$LABEL, on" else "$LABEL, off"
        tile.updateTile()
    }

    companion object {
        const val LABEL = "Contacts only"

        /** Ask the system to redraw the tile after the setting changes in the app. */
        fun requestRefresh(context: Context) {
            runCatching {
                requestListeningState(
                    context,
                    ComponentName(context, ContactsOnlyTileService::class.java),
                )
            }
        }
    }
}
