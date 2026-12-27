/*
 * SPDX-FileCopyrightText: 2025 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.fan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.preference.Preference
import com.android.settingslib.widget.MainSwitchPreference
import com.android.settingslib.widget.SettingsBasePreferenceFragment
import com.android.settingslib.widget.SliderPreference
import org.lineageos.settings.R
import org.lineageos.settings.utils.*

class FanFragment : SettingsBasePreferenceFragment(), Preference.OnPreferenceChangeListener {

    private lateinit var mSwitchBar: MainSwitchPreference
    private lateinit var mFanSpeedBar: SliderPreference

    private val mBatteryReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = updateSpeedBar()
        }

    override fun onResume() {
        super.onResume()
        requireContext()
            .registerReceiver(mBatteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        updateSpeedBar()
    }

    override fun onPause() {
        requireContext().unregisterReceiver(mBatteryReceiver)
        super.onPause()
    }

    private fun updateSpeedBar() {
        val fanEnabled = getInt(requireContext(), FanController.KEY_FAN_ENABLE, 0) == 1
        val charging = FanController.isChargingMode(requireContext())
        val savedSpeed =
            getInt(requireContext(), FanController.KEY_FAN_SPEED, FanController.FAN_DEFAULT_SPEED)

        // Lock at max while charging, only the display changes, not the saved speed
        mFanSpeedBar.setValue(if (charging) FanController.FAN_MAX_SPEED else savedSpeed)
        mFanSpeedBar.isEnabled = fanEnabled && !charging
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.fan_preferences)

        val fanEnabled = getInt(requireContext(), FanController.KEY_FAN_ENABLE, 0) == 1
        val savedSpeed =
            getInt(requireContext(), FanController.KEY_FAN_SPEED, FanController.FAN_DEFAULT_SPEED)

        mSwitchBar =
            findPreference<MainSwitchPreference>(FanController.KEY_FAN_ENABLE)!!.apply {
                setChecked(fanEnabled)
                onPreferenceChangeListener = this@FanFragment
            }

        findPreference<androidx.preference.TwoStatePreference>(
                FanController.KEY_FAN_ENABLE_WHILE_CHARGING
            )
            ?.apply {
                isChecked = FanController.isEnabledWhileCharging(requireContext())
                onPreferenceChangeListener = this@FanFragment
            }

        mFanSpeedBar =
            findPreference<SliderPreference>(FanController.KEY_FAN_SPEED)!!.apply {
                setMin(FanController.FAN_MIN_SPEED)
                setMax(FanController.FAN_MAX_SPEED)
                setSliderIncrement(1)
                setValue(savedSpeed)
                setShowSliderValue(true)
                isEnabled = fanEnabled
                onPreferenceChangeListener = this@FanFragment
            }
    }

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        return when (preference.key) {
            FanController.KEY_FAN_ENABLE -> {
                val isEnabled = newValue as Boolean
                val speed =
                    getInt(
                        requireContext(),
                        FanController.KEY_FAN_SPEED,
                        FanController.FAN_DEFAULT_SPEED,
                    )

                FanController.applySettings(requireContext(), isEnabled, speed)
                FanController.updateFan(requireContext())
                updateSpeedBar()
                true
            }

            FanController.KEY_FAN_ENABLE_WHILE_CHARGING -> {
                val enabled = newValue as Boolean
                putInt(
                    requireContext(),
                    FanController.KEY_FAN_ENABLE_WHILE_CHARGING,
                    if (enabled) 1 else 0,
                )
                FanController.updateFan(requireContext())
                updateSpeedBar()
                true
            }

            FanController.KEY_FAN_SPEED -> {
                val speed = newValue as Int

                FanController.setFanSpeed(requireContext(), speed)
                FanController.updateFan(requireContext())
                true
            }

            else -> false
        }
    }
}
