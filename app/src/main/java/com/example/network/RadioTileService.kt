package com.example.network

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.N)
class RadioTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        tile.state = Tile.STATE_INACTIVE
        tile.label = "Radio Info"
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        RadioInfoLauncher.launchRadioInfo(this)
    }
}
