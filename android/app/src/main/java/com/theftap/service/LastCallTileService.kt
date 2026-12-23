package com.theftap.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.theftap.data.BlackoutStore
import com.theftap.model.TavernMode

/**
 * PHASE 2: Quick Settings Pull-Down Tile for instant Last Call / On the Clock switching.
 * Syncs live with BlackoutStore and renders our monochrome 'The Cover' icon.
 */
class LastCallTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        BlackoutStore.init(applicationContext)
        renderTile(BlackoutStore.config.value.mode)
    }

    override fun onClick() {
        super.onClick()
        BlackoutStore.init(applicationContext)
        val nextMode = BlackoutStore.cycleMode(applicationContext)
        renderTile(nextMode)
    }

    private fun renderTile(mode: TavernMode) {
        val tile = qsTile ?: return
        tile.label = when (mode) {
            TavernMode.OPEN_BAR -> "Last Call"
            TavernMode.LAST_CALL -> "Last Call ON"
            TavernMode.ON_THE_CLOCK -> "On the Clock"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = mode.tileSubtitle
        }
        tile.state = if (mode == TavernMode.OPEN_BAR) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.updateTile()
    }
}
