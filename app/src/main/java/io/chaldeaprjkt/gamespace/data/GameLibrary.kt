/*
 * Copyright (C) 2021 Chaldeaprjkt
 * Copyright (C) 2026 crDroid Android Project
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

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.UserHandle
import android.provider.Settings
import io.chaldeaprjkt.gamespace.utils.GameModeUtils

object GameLibrary {
    private const val KEY_DENIED_LIST = "gamespace_denied_list"

    private fun readDenied(context: Context): MutableSet<String> =
        Settings.System.getStringForUser(context.contentResolver, KEY_DENIED_LIST, UserHandle.USER_CURRENT)
            ?.split(';')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toMutableSet()
            ?: mutableSetOf()

    private fun writeDenied(context: Context, denied: Set<String>) {
        Settings.System.putStringForUser(
            context.contentResolver,
            KEY_DENIED_LIST,
            denied.joinToString(";"),
            UserHandle.USER_CURRENT,
        )
    }

    private fun isGameCategory(context: Context, packageName: String): Boolean = try {
        context.packageManager
            .getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            .category == ApplicationInfo.CATEGORY_GAME
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    fun register(
        context: Context,
        systemSettings: SystemSettings,
        gameModeUtils: GameModeUtils,
        packageName: String,
    ) {
        val denied = readDenied(context)
        if (denied.remove(packageName)) writeDenied(context, denied)

        val games = systemSettings.userGames
        if (games.none { it.packageName == packageName }) {
            systemSettings.userGames = games + UserGame(packageName)
        }
        gameModeUtils.setIntervention(packageName, GameConfig.ModeBuilder.build())
    }

    fun unregister(
        context: Context,
        systemSettings: SystemSettings,
        gameModeUtils: GameModeUtils,
        packageName: String,
    ) {
        if (isGameCategory(context, packageName)) {
            val denied = readDenied(context)
            if (denied.add(packageName)) writeDenied(context, denied)
        }
        systemSettings.userGames = systemSettings.userGames.filter { it.packageName != packageName }
        gameModeUtils.setIntervention(packageName, null)
    }
}
