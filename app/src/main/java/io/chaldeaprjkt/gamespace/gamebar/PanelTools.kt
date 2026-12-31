/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package io.chaldeaprjkt.gamespace.gamebar

import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.DeviceThermostat
import android.content.Context
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import android.content.pm.ApplicationInfo
import android.content.Intent
import android.media.AudioManager
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.chaldeaprjkt.gamespace.R
import io.chaldeaprjkt.gamespace.gamebar.fps.FpsInteractor
import io.chaldeaprjkt.gamespace.utils.rememberLoad
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt

enum class PanelTool(
    @StringRes val label: Int,
    val icon: ImageVector,
    val category: String? = null,
) {
    Screenshot(R.string.tile_screenshot, Icons.Rounded.Screenshot),
    Record(R.string.tile_screen_record, Icons.Rounded.Videocam),
    Chat(R.string.tool_chat, Icons.Rounded.ChatBubble),
    Browser(R.string.tool_browser, Icons.Rounded.Language, Intent.CATEGORY_APP_BROWSER),
    Crosshair(R.string.tool_crosshair, Icons.Rounded.Add),
    Timer(R.string.tool_timer, Icons.Rounded.Timer),
    Music(R.string.tool_music, Icons.Rounded.MusicNote, Intent.CATEGORY_APP_MUSIC),
    Overlay(R.string.tool_overlay, Icons.Rounded.Speed),
}

class QuickToggle(
    @StringRes val label: Int,
    val icon: ImageVector,
    val checked: Boolean,
    val onClick: () -> Unit,
)

@Composable
fun QuickToggleGrid(toggles: List<QuickToggle>, mode: GameMode) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        toggles.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { toggle ->
                    ActionTile(
                        label = stringResource(toggle.label),
                        icon = toggle.icon,
                        checked = toggle.checked,
                        height = 66.dp,
                        iconTint = if (toggle.checked) mode.onTint() else MaterialTheme.colorScheme.onSurface,
                        checkedColor = mode.tint(),
                        textColor = if (toggle.checked) mode.onTint() else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        onClick = toggle.onClick,
                    )
                }
                repeat(4 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ActionTile(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    height: Dp,
    iconTint: Color,
    checkedColor: Color,
    textColor: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(if (checked) 20.dp else 30.dp))
            .background(if (checked) checkedColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
            .toggleable(value = checked, role = Role.Button) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, color = textColor, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
fun StatusReadings(battery: BatteryInfo) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(rememberCurrentTime(), style = MaterialTheme.typography.labelLarge)
        Reading(Icons.Rounded.DeviceThermostat, "${battery.temperatureC.toInt()}\u00B0")
        Reading(Icons.Rounded.BatteryStd, "${battery.level}%")
    }
}

@Composable
private fun Reading(icon: ImageVector, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}

fun defaultAppFor(context: Context, category: String): String? {
    val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)
    val pm = context.packageManager
    val preferred = pm.resolveActivity(intent, 0)?.activityInfo?.packageName
    if (preferred != null && preferred != "android") return preferred
    return pm.queryIntentActivities(intent, 0).firstOrNull()?.activityInfo?.packageName
}

@Composable
fun ToolsPanel(
    chatApp: String,
    onChatApp: (String) -> Unit,
    onStyle: (String) -> Unit,
    onTool: (PanelTool) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    val chatReady = remember(chatApp) {
        context.packageManager.getLaunchIntentForPackage(chatApp) != null
    }
    if (picking) {
        ChatAppPicker {
            onChatApp(it)
            picking = false
            onTool(PanelTool.Chat)
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.tools_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_dismiss))
            }
        }
        PanelTool.values().toList().chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { tool ->
                    val checked = when (tool) {
                        PanelTool.Crosshair -> HudState.crosshair
                        PanelTool.Timer -> HudState.timerStart != 0L
                        PanelTool.Overlay -> HudState.overlay
                        else -> false
                    }
                    ToolButton(tool, checked, Modifier.weight(1f)) {
                        if (tool == PanelTool.Chat && !chatReady) picking = true else onTool(tool)
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (HudState.overlay) {
                listOf(
                    "pill" to R.string.overlay_style_pill,
                    "stack" to R.string.overlay_style_stack,
                    "graph" to R.string.overlay_style_graph,
                ).forEach { (value, label) ->
                    FilterChip(
                        selected = HudState.style == value,
                        onClick = { onStyle(value) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (chatReady) {
                TextButton(onClick = { picking = true }) {
                    Text(stringResource(R.string.tool_change_chat))
                }
            }
        }
    }
}

@Composable
private fun ChatAppPicker(onPick: (String) -> Unit) {
    val context = LocalContext.current
    val apps = remember {
        val pm = context.packageManager
        pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )
            .map { it.activityInfo }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .map { Triple(it, it.loadLabel(pm).toString(), it.loadIcon(pm).toBitmap(96, 96).asImageBitmap()) }
            .sortedWith(
                compareBy(
                    { it.first.applicationInfo.category != ApplicationInfo.CATEGORY_SOCIAL },
                    { it.second.lowercase() },
                )
            )
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.tool_pick_chat),
            style = MaterialTheme.typography.titleMedium,
        )
        LazyVerticalGrid(columns = GridCells.Fixed(5), modifier = Modifier.height(240.dp)) {
            items(apps) { (info, label, icon) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onPick(info.packageName) }.padding(8.dp),
                ) {
                    Image(icon, contentDescription = null, modifier = Modifier.size(44.dp))
                    Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ToolButton(tool: PanelTool, checked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    ActionTile(
        label = stringResource(tool.label),
        icon = tool.icon,
        checked = checked,
        height = 88.dp,
        iconTint = if (checked) colors.onPrimary else colors.primary,
        checkedColor = colors.primary,
        textColor = if (checked) colors.onPrimary else colors.onSurface,
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
fun PanelStats(fpsInteractor: FpsInteractor, mode: GameMode) {
    val history by fpsInteractor.fpsHistory.collectAsStateWithLifecycle()
    val temperature = rememberBatteryInfo().temperatureC
    val load = rememberLoad()
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
        load.cpu?.let { StatRing(it / 100f, "CPU", "$it%", mode.tint(), 72.dp) }
        load.gpu?.let { StatRing(it / 100f, "GPU", "$it%", mode.tint(), 72.dp) }
        history.lastOrNull()?.let {
            StatRing(it / fpsInteractor.maxRefreshRate, "FPS", "${it.roundToInt()}", mode.tint(), 72.dp)
        }
        StatRing(temperature / 60f, "Temp", "${temperature.roundToInt()}\u00B0", mode.tint(), 72.dp)
    }
}

@Composable
fun VolumeSlider() {
    val context = LocalContext.current
    val audio = remember(context) { context.getSystemService(AudioManager::class.java) }
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat() }
    var volume by remember {
        mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat())
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Slider(
            value = volume,
            onValueChange = {
                volume = it
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, it.roundToInt(), 0)
            },
            valueRange = 0f..max,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp).size(22.dp),
        )
    }
}
