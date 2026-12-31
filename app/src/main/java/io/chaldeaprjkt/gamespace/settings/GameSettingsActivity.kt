/*
 * Copyright (C) 2021 Chaldeaprjkt
 * Copyright (C) 2022-2026 crDroid Android Project
 * Copyright (C) 2025-2026 AxionOS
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

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import io.chaldeaprjkt.gamespace.R
import io.chaldeaprjkt.gamespace.data.AppSettings
import io.chaldeaprjkt.gamespace.data.GameOptimizationManager
import io.chaldeaprjkt.gamespace.data.PlayTime
import io.chaldeaprjkt.gamespace.data.SystemSettings
import io.chaldeaprjkt.gamespace.preferences.appselector.AppSelectorActivity
import io.chaldeaprjkt.gamespace.ui.*
import io.chaldeaprjkt.gamespace.utils.hasVibrator
import io.chaldeaprjkt.gamespace.utils.isBypassChargeSupported
import javax.inject.Inject
import kotlin.math.roundToInt

@AndroidEntryPoint(ComponentActivity::class)
class GameSettingsActivity : Hilt_GameSettingsActivity() {

    @Inject lateinit var appSettings: AppSettings
    @Inject lateinit var systemSettings: SystemSettings
    @Inject lateinit var gameOptimization: GameOptimizationManager

    private val launcherAlias by lazy {
        ComponentName(this, "io.chaldeaprjkt.gamespace.LobbyLauncher")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()
        setContent { GameSpaceTheme { SettingsScreen() } }
    }

    private fun setLauncherIcon(enabled: Boolean) {
        packageManager.setComponentEnabledSetting(
            launcherAlias,
            if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            },
            PackageManager.DONT_KILL_APP,
        )
    }

    private fun options(values: List<String>, labels: Array<String>) = values.zip(labels)

    @Composable
    private fun SettingsScreen() {
        val calls = options(
            stringArrayResource(R.array.in_game_calls_values).toList(),
            stringArrayResource(R.array.in_game_calls_entries),
        )
        val ringer = options(
            stringArrayResource(R.array.ringer_mode_values).toList(),
            stringArrayResource(R.array.ringer_mode_entries),
        )
        val sides = options(
            stringArrayResource(R.array.panel_side_values).toList(),
            stringArrayResource(R.array.panel_side_entries),
        )
        val styles = options(
            stringArrayResource(R.array.overlay_style_values).toList(),
            stringArrayResource(R.array.overlay_style_entries),
        )
        TwoPane(
            onBack = ::finish,
            side = {
                Badge(Icons.Rounded.SportsEsports)
                Text(
                    stringResource(R.string.settings_screen_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            },
        ) {
            item { SectionTitle(stringResource(R.string.game_list_title)) }
            item {
                SwitchRow(
                    Icons.Rounded.AutoAwesome,
                    stringResource(R.string.auto_game_detect_title),
                    stringResource(R.string.auto_game_detect_summary),
                    { systemSettings.autoGameDetect },
                ) { systemSettings.autoGameDetect = it }
            }
            item {
                SettingRow(Icons.Rounded.Add, stringResource(R.string.add_game)) {
                    startActivity(Intent(this@GameSettingsActivity, AppSelectorActivity::class.java))
                }
            }
            item { QuickStartRow() }
            item { SettingRow(Icons.Rounded.History, stringResource(R.string.play_time_title), PlayTime.describeWeek(this@GameSettingsActivity)) }

            item { SectionTitle(stringResource(R.string.panel_section_title)) }
            item {
                SettingRow(
                    Icons.Rounded.Swipe,
                    stringResource(R.string.open_panel_title),
                    stringResource(R.string.open_panel_summary),
                )
            }
            item {
                ChoiceRow(
                    Icons.Rounded.ViewSidebar,
                    stringResource(R.string.panel_side_title),
                    sides,
                    { if (appSettings.x < 0) "left" else "right" },
                ) { appSettings.x = if (it == "left") -1 else 1 }
            }
            item {
                ChoiceRow(
                    Icons.Rounded.Speed,
                    stringResource(R.string.overlay_style_title),
                    styles,
                    { appSettings.overlayStyle },
                ) { appSettings.overlayStyle = it }
            }
            item { OpacityRow() }
            item {
                SwitchRow(
                    Icons.Rounded.RocketLaunch,
                    stringResource(R.string.lobby_icon_title),
                    stringResource(R.string.lobby_icon_summary),
                    {
                        packageManager.getComponentEnabledSetting(launcherAlias) !=
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    },
                    ::setLauncherIcon,
                )
            }

            item { SectionTitle(stringResource(R.string.in_game_preferences_title)) }
            item {
                SwitchRow(
                    Icons.Rounded.DeviceThermostat,
                    stringResource(R.string.heat_warning_title),
                    stringResource(R.string.heat_warning_summary),
                    { appSettings.heatWarning },
                ) { appSettings.heatWarning = it }
            }
            item {
                SwitchRow(
                    Icons.Rounded.BrightnessHigh,
                    stringResource(R.string.auto_brightness_disabled_title),
                    stringResource(R.string.auto_brightness_disabled_summary),
                    { appSettings.noAutoBrightness },
                ) { appSettings.noAutoBrightness = it }
            }
            item {
                SwitchRow(
                    Icons.Rounded.Visibility,
                    stringResource(R.string.stay_awake_title),
                    stringResource(R.string.stay_awake_summary),
                    { appSettings.stayAwake },
                ) { appSettings.stayAwake = it }
            }
            item {
                SwitchRow(
                    Icons.Rounded.DoNotDisturbOn,
                    stringResource(R.string.auto_dnd_title),
                    stringResource(R.string.auto_dnd_summary),
                    { appSettings.autoDnd },
                ) { appSettings.autoDnd = it }
            }
            item {
                SwitchRow(
                    Icons.Rounded.Forum,
                    stringResource(R.string.danmaku_notification_mode_title),
                    stringResource(R.string.danmaku_notification_mode_summary),
                    { appSettings.danmakuNotification },
                ) { appSettings.danmakuNotification = it }
            }
            item {
                SwitchRow(
                    Icons.Rounded.Call,
                    stringResource(R.string.call_overlay_enabled_title),
                    stringResource(R.string.call_overlay_enabled_summary),
                    { appSettings.callOverlayEnabled },
                ) { appSettings.callOverlayEnabled = it }
            }
            item {
                ChoiceRow(
                    Icons.Rounded.CallEnd,
                    stringResource(R.string.in_game_calls_title),
                    calls,
                    { appSettings.callsMode.toString() },
                ) { appSettings.callsMode = it.toInt() }
            }
            item {
                ChoiceRow(
                    Icons.Rounded.VolumeUp,
                    stringResource(R.string.ringer_mode_title),
                    ringer,
                    { appSettings.ringerMode.toString() },
                ) { appSettings.ringerMode = it.toInt() }
            }
            item {
                SwitchRow(
                    Icons.Rounded.Screenshot,
                    stringResource(R.string.three_screenshot_disabled_title),
                    stringResource(R.string.three_screenshot_disabled_summary),
                    { appSettings.noThreeScreenshot },
                ) { appSettings.noThreeScreenshot = it }
            }
            item {
                SwitchRow(
                    Icons.Rounded.PanTool,
                    stringResource(R.string.lock_gesture_title),
                    stringResource(R.string.lock_gesture_summary),
                    { appSettings.lockGesture },
                ) { appSettings.lockGesture = it }
            }
            if (hasVibrator) {
                item {
                    SwitchRow(
                        Icons.Rounded.Vibration,
                        stringResource(R.string.pulse_bass_haptics_disabled_title),
                        stringResource(R.string.pulse_bass_haptics_disabled_summary),
                        { appSettings.noPulseBassHaptics },
                    ) { appSettings.noPulseBassHaptics = it }
                }
            }
            if (isBypassChargeSupported) {
                item {
                    SwitchRow(
                        Icons.Rounded.Power,
                        stringResource(R.string.bypass_charge_enabled_title),
                        stringResource(R.string.bypass_charge_enabled_summary),
                        { systemSettings.bypassChargeEnabled },
                    ) { systemSettings.bypassChargeEnabled = it }
                }
            }

            item { SectionTitle(stringResource(R.string.game_optimization_title)) }
            item {
                SwitchRow(
                    Icons.Rounded.Memory,
                    stringResource(R.string.game_memory_management_title),
                    stringResource(R.string.game_memory_management_summary),
                    { gameOptimization.isMemoryManagementEnabled },
                ) { gameOptimization.isMemoryManagementEnabled = it }
            }
            item {
                SwitchRow(
                    Icons.Rounded.Cached,
                    stringResource(R.string.game_cache_management_title),
                    stringResource(R.string.game_cache_management_summary),
                    { gameOptimization.isCacheManagementEnabled },
                ) { gameOptimization.isCacheManagementEnabled = it }
            }
        }
    }

    @Composable
    private fun OpacityRow() {
        var alpha by remember { mutableFloatStateOf(appSettings.iconIdleAlpha.toFloat()) }
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(
                "${stringResource(R.string.icon_idle_opacity_title)}  ${alpha.roundToInt()}%",
                style = MaterialTheme.typography.titleMedium,
            )
            Slider(
                value = alpha,
                onValueChange = { alpha = it },
                onValueChangeFinished = { appSettings.iconIdleAlpha = alpha.roundToInt() },
                valueRange = 5f..100f,
            )
        }
    }

    @Composable
    private fun QuickStartRow() {
        var open by remember { mutableStateOf(false) }
        SettingRow(
            Icons.Rounded.Apps,
            stringResource(R.string.quick_start_apps_title),
            stringResource(R.string.quick_start_apps_summary),
        ) { open = true }
        if (!open) return
        val apps = remember {
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            packageManager.queryIntentActivities(launcher, 0)
                .map { it.activityInfo.applicationInfo }
                .distinctBy { it.packageName }
                .map { it.packageName to it.loadLabel(packageManager).toString() }
                .sortedBy { it.second.lowercase() }
        }
        var selected by remember {
            mutableStateOf(appSettings.quickStartApps.split(",").filter { it.isNotEmpty() }.toSet())
        }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(R.string.quick_start_apps_title)) },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.cancel)) }
            },
            confirmButton = {
                TextButton(onClick = {
                    appSettings.quickStartApps = selected.joinToString(",")
                    open = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
            text = {
                LazyColumn {
                    items(apps, key = { it.first }) { (packageName, label) ->
                        val checked = packageName in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(value = checked, role = Role.Checkbox) {
                                    selected = if (it) selected + packageName else selected - packageName
                                }
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Text(label)
                        }
                    }
                }
            },
        )
    }
}
