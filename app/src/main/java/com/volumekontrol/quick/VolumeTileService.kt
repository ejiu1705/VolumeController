package com.volumekontrol.quick

import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick Settings Tile untuk Pusat Kontrol (Control Center) Android 13.
 * Ketuk ubin "Volume" di Control Center untuk langsung membuka panel pengatur volume.
 */
class VolumeTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val targetClass = if (PrefsHelper.isInstantSystemUi(this)) {
            InstantSystemVolumeActivity::class.java
        } else {
            VolumePanelActivity::class.java
        }

        val intent = Intent(this, targetClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(VolumePanelActivity.EXTRA_FROM_TILE, true)
        }

        @Suppress("DEPRECATION")
        startActivityAndCollapse(intent)
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        val currentMedia = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxMedia = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val pct = (currentMedia * 100) / maxMedia

        tile.state = if (currentMedia > 0) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "$pct%"
        }
        tile.updateTile()
    }
}
