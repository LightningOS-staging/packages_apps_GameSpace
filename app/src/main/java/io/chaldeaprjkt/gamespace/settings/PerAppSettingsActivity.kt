/*
 * Copyright (C) 2021 Chaldeaprjkt
 * Copyright (C) 2022-2026 crDroid Android Project
 * Copyright (C) 2025 AxionOS
 * Copyright (C) 2026 LightningOS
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
package io.chaldeaprjkt.gamespace.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import dagger.hilt.android.AndroidEntryPoint
import io.chaldeaprjkt.gamespace.R
import io.chaldeaprjkt.gamespace.data.GameLibrary
import io.chaldeaprjkt.gamespace.data.PlayTime
import io.chaldeaprjkt.gamespace.data.SystemSettings
import io.chaldeaprjkt.gamespace.gamebar.GameModeSelector
import io.chaldeaprjkt.gamespace.gamebar.fromSystemGameMode
import io.chaldeaprjkt.gamespace.gamebar.toSystemGameMode
import io.chaldeaprjkt.gamespace.ui.*
import io.chaldeaprjkt.gamespace.ui.viewmodel.PerAppSettingsViewModel
import io.chaldeaprjkt.gamespace.utils.GameModeUtils
import io.chaldeaprjkt.gamespace.utils.isBypassChargeSupported
import javax.inject.Inject

@AndroidEntryPoint(ComponentActivity::class)
class PerAppSettingsActivity : Hilt_PerAppSettingsActivity() {

    @Inject lateinit var systemSettings: SystemSettings
    @Inject lateinit var gameModeUtils: GameModeUtils

    private val viewModel: PerAppSettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val packageName = intent.getStringExtra(EXTRA_PACKAGE) ?: run {
            finish()
            return
        }

        viewModel.loadGame(packageName)
        hideSystemBars()
        setContent { GameSpaceTheme { GameScreen() } }
    }

    private fun remove() {
        viewModel.unregisterGame()
        GameLibrary.unregister(this, systemSettings, gameModeUtils, viewModel.packageName)
        finish()
    }

    @Composable
    private fun GameScreen() {
        val game = viewModel.packageName
        val flags = viewModel.appSettings
        var mode by remember { mutableStateOf(fromSystemGameMode(viewModel.preferredMode)) }
        val maxRate = display.supportedModes.maxOf { it.refreshRate }
        val caps = listOf(0, 30, 40, 45, 60, 90, 120)
            .filter { it <= maxRate + 1 }
            .map { it to if (it == 0) stringResource(R.string.per_app_fps_none) else stringResource(R.string.per_app_fps_value, it) }
        val scales = listOf(100, 90, 80, 70, 60, 50).map { it to "$it%" }
        TwoPane(
            onBack = ::finish,
            side = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(36.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    viewModel.gameIcon?.let {
                        val bitmap = remember(it) { it.toBitmap(192, 192).asImageBitmap() }
                        Image(bitmap, contentDescription = null, modifier = Modifier.size(84.dp))
                    }
                }
                Text(viewModel.gameLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.per_app_note), style = MaterialTheme.typography.bodySmall)
            },
        ) {
            item {
                GameModeSelector(mode) {
                    mode = it
                    viewModel.updatePreferredMode(it.toSystemGameMode())
                }
            }
            item {
                ChoiceRow(
                    Icons.Rounded.Speed,
                    stringResource(R.string.per_app_fps_title),
                    caps,
                    { viewModel.fpsCap },
                    viewModel::updateFpsCap,
                )
            }
            item {
                ChoiceRow(
                    Icons.Rounded.AspectRatio,
                    stringResource(R.string.per_app_resolution_title),
                    scales,
                    { viewModel.renderScale },
                    viewModel::updateRenderScale,
                )
            }
            item {
                SwitchRow(
                    Icons.Rounded.DoNotDisturbOn,
                    stringResource(R.string.per_app_dnd_title),
                    stringResource(R.string.per_app_dnd_summary),
                    { flags.blockNotifications(game) },
                ) { flags.setBlockNotifications(game, it) }
            }
            item {
                SwitchRow(
                    Icons.Rounded.CallEnd,
                    stringResource(R.string.per_app_calls_title),
                    stringResource(R.string.per_app_calls_summary),
                    { flags.rejectCalls(game) },
                ) { flags.setRejectCalls(game, it) }
            }
            item {
                SwitchRow(
                    Icons.Rounded.BrightnessHigh,
                    stringResource(R.string.per_app_brightness_title),
                    stringResource(R.string.per_app_brightness_summary),
                    { flags.lockBrightness(game) },
                ) { flags.setLockBrightness(game, it) }
            }
            if (isBypassChargeSupported) {
                item {
                    SwitchRow(
                        Icons.Rounded.Power,
                        stringResource(R.string.bypass_charge_enabled_title),
                        stringResource(R.string.bypass_charge_enabled_summary),
                        { flags.bypassCharge(game) ?: systemSettings.bypassChargeEnabled },
                    ) { flags.setBypassCharge(game, it) }
                }
            }
            item {
                SwitchRow(
                    Icons.Rounded.NetworkCheck,
                    stringResource(R.string.per_app_network_title),
                    stringResource(R.string.per_app_network_summary),
                    { viewModel.netPriority },
                    viewModel::updateNetPriority,
                )
            }
            if (viewModel.angleFeatureAvailable) {
                item {
                    ChoiceRow(
                        Icons.Rounded.Memory,
                        stringResource(R.string.per_app_angle_title),
                        viewModel.angleDriverOptions,
                        { viewModel.angleDriverChoice },
                        viewModel::updateAngleDriverChoice,
                    )
                }
            }
            item {
                SettingRow(
                    Icons.Rounded.History,
                    stringResource(R.string.play_time_title),
                    PlayTime.describeWeek(this@PerAppSettingsActivity, game),
                )
            }
            item {
                SettingRow(
                    Icons.Rounded.Delete,
                    stringResource(R.string.per_app_remove_title),
                    stringResource(R.string.per_app_unregister, viewModel.gameLabel),
                    ::remove,
                )
            }
        }
    }

    companion object {
        const val EXTRA_PACKAGE = "package_name"
    }
}
