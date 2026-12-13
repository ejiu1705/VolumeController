package com.volumekontrol.quick

import android.Manifest
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.volumekontrol.quick.databinding.ActivityVolumePanelBinding

/**
 * Panel Pengatur Volume utama untuk Android 13.
 * Mendukung:
 * 1. Control Center (Quick Settings Tile)
 * 2. Baris Samping Cerdas (Smart Sidebar ColorOS / Realme UI - mode jendela mengambang)
 * 3. Bola Lintasan / Bola Mengambang (Floating Volume Ball)
 */
class VolumePanelActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_FROM_TILE = "extra_from_tile"
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
    }

    private lateinit var binding: ActivityVolumePanelBinding
    private lateinit var audioManager: AudioManager
    private lateinit var notificationManager: NotificationManager

    private var isUpdatingUi = false

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        if (Settings.canDrawOverlays(this)) {
            startFloatingBallService()
        }
    }

    private val overlayPermLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(this)) {
            ensureNotificationPermissionAndStartBall()
        } else {
            isUpdatingUi = true
            binding.switchFloatingBall.isChecked = false
            isUpdatingUi = false
            Toast.makeText(this, R.string.toast_overlay_denied, Toast.LENGTH_SHORT).show()
        }
    }

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshAllVolumes()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        binding = ActivityVolumePanelBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupOutsideDismiss()
        setupSliders()
        setupRingerButtons()
        setupFeatureSwitches()
        refreshAllVolumes()
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter().apply {
            addAction(ACTION_VOLUME_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(
            this,
            volumeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        refreshAllVolumes()
        syncSwitches()
    }

    override fun onPause() {
        super.onPause()
        runCatching { unregisterReceiver(volumeReceiver) }
    }

    private fun setupOutsideDismiss() {
        binding.rootContainer.setOnClickListener {
            finish()
        }
        binding.panelCard.setOnClickListener {
            // Cegah klik pada kartu menutup panel
        }
        binding.btnClose.setOnClickListener {
            finish()
        }
    }

    private fun setupSliders() {
        bindStreamSlider(
            streamType = AudioManager.STREAM_MUSIC,
            seekBar = binding.seekMedia,
            pctView = binding.tvMediaPct
        )
        bindStreamSlider(
            streamType = AudioManager.STREAM_RING,
            seekBar = binding.seekRing,
            pctView = binding.tvRingPct
        )
        bindStreamSlider(
            streamType = AudioManager.STREAM_NOTIFICATION,
            seekBar = binding.seekNotif,
            pctView = binding.tvNotifPct
        )
        bindStreamSlider(
            streamType = AudioManager.STREAM_ALARM,
            seekBar = binding.seekAlarm,
            pctView = binding.tvAlarmPct
        )
        bindStreamSlider(
            streamType = AudioManager.STREAM_VOICE_CALL,
            seekBar = binding.seekCall,
            pctView = binding.tvCallPct
        )
    }

    private fun bindStreamSlider(streamType: Int, seekBar: SeekBar, pctView: TextView) {
        val max = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
        seekBar.max = max
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val pct = (progress * 100) / max
                pctView.text = "$pct%"
                if (fromUser && !isUpdatingUi) {
                    try {
                        audioManager.setStreamVolume(streamType, progress, 0)
                    } catch (_: SecurityException) {
                        Toast.makeText(
                            this@VolumePanelActivity,
                            R.string.toast_dnd_required,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            override fun onStartTrackingTouch(sb: SeekBar?) = Unit
            override fun onStopTrackingTouch(sb: SeekBar?) {
                refreshRingerSelection()
            }
        })
    }

    private fun setupRingerButtons() {
        binding.btnModeNormal.setOnClickListener {
            setRingerModeSafe(AudioManager.RINGER_MODE_NORMAL)
        }
        binding.btnModeVibrate.setOnClickListener {
            setRingerModeSafe(AudioManager.RINGER_MODE_VIBRATE)
        }
        binding.btnModeSilent.setOnClickListener {
            setRingerModeSafe(AudioManager.RINGER_MODE_SILENT)
        }
        binding.btnSystemSlider.setOnClickListener {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI
            )
        }
    }

    private fun setRingerModeSafe(mode: Int) {
        if (mode == AudioManager.RINGER_MODE_SILENT &&
            !notificationManager.isNotificationPolicyAccessGranted
        ) {
            Toast.makeText(this, R.string.toast_dnd_required, Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            return
        }
        try {
            audioManager.ringerMode = mode
            refreshAllVolumes()
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.toast_dnd_required, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupFeatureSwitches() {
        binding.switchFloatingBall.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingUi) return@setOnCheckedChangeListener
            if (isChecked) {
                if (!Settings.canDrawOverlays(this)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    overlayPermLauncher.launch(intent)
                } else {
                    ensureNotificationPermissionAndStartBall()
                }
            } else {
                PrefsHelper.setFloatingBallEnabled(this, false)
                stopService(Intent(this, FloatingBallService::class.java))
            }
        }

        binding.switchInstantSystem.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingUi) return@setOnCheckedChangeListener
            PrefsHelper.setInstantSystemUi(this, isChecked)
        }
    }

    private fun ensureNotificationPermissionAndStartBall() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startFloatingBallService()
        }
    }

    private fun startFloatingBallService() {
        PrefsHelper.setFloatingBallEnabled(this, true)
        val serviceIntent = Intent(this, FloatingBallService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        Toast.makeText(this, R.string.toast_ball_started, Toast.LENGTH_SHORT).show()
    }

    private fun syncSwitches() {
        isUpdatingUi = true
        val ballEnabled = PrefsHelper.isFloatingBallEnabled(this) && Settings.canDrawOverlays(this)
        binding.switchFloatingBall.isChecked = ballEnabled
        binding.switchInstantSystem.isChecked = PrefsHelper.isInstantSystemUi(this)
        isUpdatingUi = false
    }

    private fun refreshAllVolumes() {
        isUpdatingUi = true
        updateSlider(AudioManager.STREAM_MUSIC, binding.seekMedia, binding.tvMediaPct)
        updateSlider(AudioManager.STREAM_RING, binding.seekRing, binding.tvRingPct)
        updateSlider(AudioManager.STREAM_NOTIFICATION, binding.seekNotif, binding.tvNotifPct)
        updateSlider(AudioManager.STREAM_ALARM, binding.seekAlarm, binding.tvAlarmPct)
        updateSlider(AudioManager.STREAM_VOICE_CALL, binding.seekCall, binding.tvCallPct)
        refreshRingerSelection()
        isUpdatingUi = false
    }

    private fun updateSlider(streamType: Int, seekBar: SeekBar, pctView: TextView) {
        val max = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(streamType).coerceIn(0, max)
        seekBar.max = max
        seekBar.progress = cur
        pctView.text = "${(cur * 100) / max}%"
    }

    private fun refreshRingerSelection() {
        val mode = audioManager.ringerMode
        binding.btnModeNormal.isSelected = mode == AudioManager.RINGER_MODE_NORMAL
        binding.btnModeVibrate.isSelected = mode == AudioManager.RINGER_MODE_VIBRATE
        binding.btnModeSilent.isSelected = mode == AudioManager.RINGER_MODE_SILENT
    }
}
