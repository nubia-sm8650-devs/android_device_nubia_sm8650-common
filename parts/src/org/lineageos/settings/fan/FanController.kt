/*
 * SPDX-FileCopyrightText: 2025 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.fan

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import org.lineageos.settings.utils.*

object FanController {

    const val KEY_FAN_ENABLE = "fan_enable"
    const val KEY_FAN_SPEED = "fan_speed_level"
    const val KEY_FAN_ENABLE_WHILE_CHARGING = "fan_enable_while_charging"

    const val FAN_ENABLE_NODE = "/sys/kernel/fan/fan_enable"
    const val FAN_SPEED_NODE = "/sys/kernel/fan/fan_speed_level"

    const val FAN_MIN_SPEED = 1
    const val FAN_MAX_SPEED = 5
    const val FAN_DEFAULT_SPEED = 3

    /*
     * Enable or disable the fan
     * @return puts the value in place
     */
    fun setFanEnabled(context: Context, enabled: Boolean) {
        putInt(context, KEY_FAN_ENABLE, if (enabled) 1 else 0)
        writeLine(FAN_ENABLE_NODE, if (enabled) "1" else "0")
    }

    /*
     * Set the fan speed level
     * @return puts the value in place
     */
    fun setFanSpeed(context: Context, speed: Int) {
        putInt(context, KEY_FAN_SPEED, speed)
        writeLine(FAN_SPEED_NODE, speed.toString())
    }

    /*
     * Apply both fan state and speed settings
     * @return puts the value in place
     */
    fun applySettings(context: Context, enabled: Boolean, speed: Int) {
        setFanEnabled(context, enabled)
        setFanSpeed(context, speed)
    }

    /*
     * Restore settings on boot / resume
     * @return puts the value in place
     */
    fun restoreSettings(context: Context) {
        val fanEnabled = getInt(context, KEY_FAN_ENABLE, 0) == 1
        val fanSpeed = getInt(context, KEY_FAN_SPEED, FAN_DEFAULT_SPEED)

        applySettings(context, fanEnabled, fanSpeed)
    }

    /*
     * Check whether the fan should be enabled while charging
     * @return true if the fan should be controlled by charging state
     */
    fun isEnabledWhileCharging(context: Context): Boolean {
        return getInt(context, KEY_FAN_ENABLE_WHILE_CHARGING, 0) == 1
    }

    /*
     * Check whether the fan is currently controlled by charging
     * @return true if enabled, plugged in and below 100%
     */
    fun isChargingMode(context: Context): Boolean {
        if (!isEnabledWhileCharging(context)) return false
        val battery =
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?: return false

        return battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0 &&
            battery.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) <
                battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    }

    /*
     * Apply fan state based on charging status
     * @return puts the value in place
     */
    fun updateFan(context: Context) {
        val charging = isChargingMode(context)
        val normal =
            getInt(context, KEY_FAN_ENABLE, 0) == 1 &&
                context.getSystemService(android.os.PowerManager::class.java).isInteractive

        writeLine(FAN_ENABLE_NODE, if (charging || normal) "1" else "0")
        if (charging || normal) {
            val speed =
                if (charging) FAN_MAX_SPEED
                else getInt(context, KEY_FAN_SPEED, FAN_DEFAULT_SPEED)
            writeLine(FAN_SPEED_NODE, speed.toString())
        }
    }
}
