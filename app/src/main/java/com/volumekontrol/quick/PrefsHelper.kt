package com.volumekontrol.quick

import android.content.Context
import android.content.SharedPreferences

object PrefsHelper {
    private const val PREF_NAME = "volume_quick_prefs"
    private const val KEY_FLOATING_BALL = "floating_ball_enabled"
    private const val KEY_INSTANT_SYSTEM_UI = "instant_system_ui"
    private const val KEY_BALL_X = "ball_x"
    private const val KEY_BALL_Y = "ball_y"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isFloatingBallEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FLOATING_BALL, false)

    fun setFloatingBallEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FLOATING_BALL, enabled).apply()
    }

    fun isInstantSystemUi(context: Context): Boolean =
        prefs(context).getBoolean(KEY_INSTANT_SYSTEM_UI, false)

    fun setInstantSystemUi(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_INSTANT_SYSTEM_UI, enabled).apply()
    }

    fun getBallPosition(context: Context): Pair<Int, Int> {
        val p = prefs(context)
        return Pair(p.getInt(KEY_BALL_X, 0), p.getInt(KEY_BALL_Y, 320))
    }

    fun saveBallPosition(context: Context, x: Int, y: Int) {
        prefs(context).edit().putInt(KEY_BALL_X, x).putInt(KEY_BALL_Y, y).apply()
    }
}
