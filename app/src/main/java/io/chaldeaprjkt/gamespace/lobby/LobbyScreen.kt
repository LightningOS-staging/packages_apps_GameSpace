/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package io.chaldeaprjkt.gamespace.lobby

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.rounded.SportsEsports
import io.chaldeaprjkt.gamespace.gamebar.StatusReadings
import io.chaldeaprjkt.gamespace.gamebar.tint
import io.chaldeaprjkt.gamespace.gamebar.onTint
import io.chaldeaprjkt.gamespace.data.PlayTime
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import io.chaldeaprjkt.gamespace.R
import io.chaldeaprjkt.gamespace.data.UserGame
import io.chaldeaprjkt.gamespace.gamebar.GameModeSelector
import io.chaldeaprjkt.gamespace.gamebar.StatRing
import io.chaldeaprjkt.gamespace.gamebar.fromSystemGameMode
import io.chaldeaprjkt.gamespace.gamebar.rememberBatteryInfo
import io.chaldeaprjkt.gamespace.gamebar.toSystemGameMode
import io.chaldeaprjkt.gamespace.utils.rememberLoad

class LobbyGame(
    val game: UserGame,
    val label: String,
    val category: String,
    val icon: Drawable,
    val color: Color,
    val playTime: String,
)

fun loadLobbyGame(context: android.content.Context, game: UserGame, fallback: Color): LobbyGame? {
    val pm = context.packageManager
    val info = try {
        pm.getApplicationInfo(game.packageName, PackageManager.ApplicationInfoFlags.of(0))
    } catch (e: PackageManager.NameNotFoundException) {
        return null
    }
    val icon = info.loadIcon(pm)
    val color = Palette.from(icon.toBitmap(96, 96)).generate().getDominantColor(fallback.toArgb())
    return LobbyGame(
        game = game,
        label = info.loadLabel(pm).toString(),
        category = ApplicationInfo.getCategoryTitle(context, info.category)?.toString().orEmpty(),
        icon = icon,
        color = Color(color),
        playTime = PlayTime.describeWeek(context, game.packageName),
    )
}

@Composable
fun LobbyScreen(
    games: List<LobbyGame>,
    onModeChange: (UserGame, Int) -> Unit,
    onPlay: (String) -> Unit,
    onGameSettings: (String) -> Unit,
    onAddGame: () -> Unit,
    onSettings: () -> Unit,
) {
    var selected by remember { mutableIntStateOf(0) }
    val current = games.getOrNull(selected.coerceIn(0, (games.size - 1).coerceAtLeast(0)))
    val accent = current?.color ?: MaterialTheme.colorScheme.primary

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.3f), Color.Transparent), radius = 1200f))
                .safeDrawingPadding()
                .padding(horizontal = 26.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LobbyStatus()
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (current == null) {
                    LobbyEmpty(onAddGame)
                } else {
                    LobbyHero(current, onModeChange, onPlay, onGameSettings)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    LazyRow(
                        modifier = Modifier.weight(1f, fill = false),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        itemsIndexed(games, key = { _, item -> item.game.packageName }) { index, item ->
                            val shape = RoundedCornerShape(22.dp)
                            GameArt(
                                item,
                                width = 86.dp,
                                height = 62.dp,
                                modifier = Modifier
                                    .then(
                                        if (item === current) {
                                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, shape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clip(shape)
                                    .clickable(onClickLabel = item.label) { selected = index },
                            )
                        }
                    }
                    if (current != null) {
                        FilledTonalIconButton(
                            onClick = onAddGame,
                            modifier = Modifier.padding(start = 10.dp).size(62.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add_game))
                        }
                    }
                }
                FilledTonalIconButton(onClick = onSettings, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.tile_settings))
                }
            }
        }
    }
}

@Composable
private fun LobbyEmpty(onAddGame: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            Icons.Rounded.SportsEsports,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(72.dp),
        )
        Text(
            stringResource(R.string.lobby_empty),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(stringResource(R.string.lobby_empty_summary), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onAddGame, modifier = Modifier.height(54.dp).width(240.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Text(stringResource(R.string.add_game), fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun LobbyStatus() {
    val battery = rememberBatteryInfo()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            stringResource(R.string.lobby_title),
            modifier = Modifier.weight(1f).padding(start = 8.dp),
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp,
        )
        StatusReadings(battery)
    }
}

@Composable
private fun LobbyHero(
    current: LobbyGame,
    onModeChange: (UserGame, Int) -> Unit,
    onPlay: (String) -> Unit,
    onGameSettings: (String) -> Unit,
) {
    val packageName = current.game.packageName
    var mode by remember(packageName, current.game.mode) {
        mutableStateOf(fromSystemGameMode(current.game.mode))
    }
    val load = rememberLoad()
    Row(verticalAlignment = Alignment.CenterVertically) {
        GameArt(current, width = 250.dp, height = 212.dp, modifier = Modifier.clip(RoundedCornerShape(44.dp)))
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                listOf(current.category, current.playTime).filter { it.isNotEmpty() }.joinToString(" \u00B7 "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                current.label,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            GameModeSelector(mode, 52.dp) {
                mode = it
                onModeChange(current.game, it.toSystemGameMode())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onPlay(packageName) },
                    modifier = Modifier.weight(1f).height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mode.tint(), contentColor = mode.onTint()),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Text(stringResource(R.string.lobby_play), fontWeight = FontWeight.ExtraBold)
                }
                FilledTonalIconButton(onClick = { onGameSettings(packageName) }, modifier = Modifier.size(54.dp)) {
                    Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.per_app_title))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            load.cpu?.let { StatRing(it / 100f, "CPU", "$it%", mode.tint(), 84.dp) }
            load.gpu?.let { StatRing(it / 100f, "GPU", "$it%", mode.tint(), 84.dp) }
        }
    }
}

@Composable
private fun GameArt(game: LobbyGame, width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val painter = remember(game.game.packageName, context) {
        BitmapPainter(game.icon.toBitmap(192, 192).asImageBitmap())
    }
    Box(
        modifier = modifier
            .size(width, height)
            .background(Brush.linearGradient(listOf(game.color, game.color.copy(alpha = 0.35f)))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painter,
            contentDescription = game.label,
            modifier = Modifier.size(height * 0.55f).clip(CircleShape),
        )
    }
}
