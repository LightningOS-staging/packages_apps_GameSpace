/*
 * Copyright (C) 2021 Chaldeaprjkt
 * Copyright (C) 2026 LightningOS
 *               2022-2026 crDroid Android Project
 * Copyright (C) 2023 risingOS Android Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.chaldeaprjkt.gamespace.data

import android.net.NetworkPolicyManager
import android.content.Context
import android.media.AudioManager
import com.google.gson.Gson
import javax.inject.Inject

class GameSession @Inject constructor(
    private val context: Context,
    private val appSettings: AppSettings,
    private val systemSettings: SystemSettings,
    private val gson: Gson,
) {

    private val db by lazy { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    private val audioManager by lazy { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    private val networkPolicy by lazy { context.getSystemService(NetworkPolicyManager::class.java)!! }

    private var state
        get() = db.getString(KEY_SAVED_SESSION, "")
            .takeIf { !it.isNullOrEmpty() }
            ?.let {
                try {
                    gson.fromJson(it, SessionState::class.java)
                } catch (e: RuntimeException) {
                    null
                }
            }
        set(value) = db.edit()
            .putString(KEY_SAVED_SESSION, value?.let {
                try {
                    gson.toJson(value)
                } catch (e: RuntimeException) {
                    ""
                }
            } ?: "")
            .apply()

    fun register(sessionName: String) {
        if (state?.packageName != sessionName) unregister()

        state = SessionState(
            packageName = sessionName,
            autoBrightness = systemSettings.autoBrightness,
            statusbarBrightness = systemSettings.statusbarBrightness,
            headsup = systemSettings.headsup,
            threeScreenshot = systemSettings.threeScreenshot,
            ringerMode = audioManager.ringerModeInternal,
            pulseBassHaptics = systemSettings.pulseBassHaptics,
            restrictBackground = if (appSettings.netPriority(sessionName)) {
                networkPolicy.restrictBackground
            } else {
                null
            },
            lockedBrightness = appSettings.lockBrightness(sessionName),
            bypassCharge = appSettings.bypassCharge(sessionName)
                ?.let { systemSettings.bypassChargeEnabled },
        )
        appSettings.bypassCharge(sessionName)?.let { systemSettings.bypassChargeEnabled = it }
        if (appSettings.netPriority(sessionName)) {
            networkPolicy.restrictBackground = true
        }
        if (appSettings.lockBrightness(sessionName)) {
            systemSettings.autoBrightness = false
            systemSettings.statusbarBrightness = false
        }
        if (appSettings.danmakuNotification) {
            systemSettings.headsup = false
        }
        if (appSettings.noThreeScreenshot) {
            systemSettings.threeScreenshot = 0
        }
        if (appSettings.ringerMode != 3) {
            audioManager.ringerModeInternal = appSettings.ringerMode
        }
        if (appSettings.stayAwake) {
            systemSettings.stayAwake = true
        }
        if (appSettings.noPulseBassHaptics) {
            systemSettings.pulseBassHaptics = 0
        }
    }

    fun unregister() {
        val orig = state?.copy() ?: return
        if (orig.lockedBrightness != false) {
            orig.autoBrightness?.let { systemSettings.autoBrightness = it }
            orig.statusbarBrightness?.let { systemSettings.statusbarBrightness = it }
        }
        if (appSettings.danmakuNotification) {
            orig.headsup?.let { systemSettings.headsup = it }
        }
        if (appSettings.noThreeScreenshot) {
            systemSettings.threeScreenshot = orig.threeScreenshot
        }
        if (appSettings.ringerMode != 3) {
            audioManager.ringerModeInternal = orig.ringerMode
        }
        if (appSettings.noPulseBassHaptics) {
            systemSettings.pulseBassHaptics = orig.pulseBassHaptics
        }
        systemSettings.stayAwake = false
        orig.bypassCharge?.let { systemSettings.bypassChargeEnabled = it }
        orig.restrictBackground?.let { networkPolicy.restrictBackground = it }
        state = null
    }

    fun finalize() {
        unregister()
    }

    companion object {
        const val PREFS_NAME = "persisted_session"
        const val KEY_SAVED_SESSION = "session"
    }
}
