/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package io.chaldeaprjkt.gamespace.lobby

import io.chaldeaprjkt.gamespace.preferences.appselector.AppSelectorActivity
import io.chaldeaprjkt.gamespace.ui.hideSystemBars
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.mutableStateOf
import dagger.hilt.android.AndroidEntryPoint
import io.chaldeaprjkt.gamespace.data.SystemSettings
import io.chaldeaprjkt.gamespace.data.UserGame
import io.chaldeaprjkt.gamespace.settings.PerAppSettingsActivity
import io.chaldeaprjkt.gamespace.settings.GameSettingsActivity
import io.chaldeaprjkt.gamespace.utils.GameModeUtils
import javax.inject.Inject

@AndroidEntryPoint(ComponentActivity::class)
class LobbyActivity : Hilt_LobbyActivity() {

    @Inject lateinit var systemSettings: SystemSettings
    @Inject lateinit var gameModeUtils: GameModeUtils

    private val games = mutableStateOf<List<LobbyGame>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()
        setContent {
            MaterialTheme(colorScheme = dynamicDarkColorScheme(this)) {
                LobbyScreen(
                    games = games.value,
                    onModeChange = ::changeMode,
                    onPlay = ::play,
                    onGameSettings = ::openGameSettings,
                    onAddGame = { startActivity(Intent(this, AppSelectorActivity::class.java)) },
                    onSettings = { startActivity(Intent(this, GameSettingsActivity::class.java)) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun reload() {
        val fallback = dynamicDarkColorScheme(this).primaryContainer
        games.value = systemSettings.userGames
            .mapNotNull { loadLobbyGame(this, it, fallback) }
            .sortedBy { it.label.lowercase() }
    }

    private fun changeMode(game: UserGame, mode: Int) {
        gameModeUtils.setGameModeFor(game.packageName, systemSettings, mode)
        gameModeUtils.applyGameMode(game.packageName, mode)
        reload()
    }

    private fun play(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun openGameSettings(packageName: String) {
        startActivity(
            Intent(this, PerAppSettingsActivity::class.java)
                .putExtra(PerAppSettingsActivity.EXTRA_PACKAGE, packageName)
        )
    }
}
