package com.volumekontrol.quick

import android.media.AudioManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * Activity transparan yang langsung memunculkan slider volume bawaan Android 13
 * lalu menutup dirinya sendiri. Cocok untuk pintasan cepat dari Control Center
 * atau Bola Lintasan.
 */
class InstantSystemVolumeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_SAME,
            AudioManager.FLAG_SHOW_UI
        )
        finish()
        overridePendingTransition(0, 0)
    }
}
