/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package io.chaldeaprjkt.gamespace.data

import android.content.Context
import io.chaldeaprjkt.gamespace.R
import java.time.LocalDate

object PlayTime {
    private const val DAYS = 7

    private fun prefs(context: Context) =
        context.getSharedPreferences("play_time", Context.MODE_PRIVATE)

    fun add(context: Context, packageName: String, millis: Long) {
        val db = prefs(context)
        val today = LocalDate.now().toEpochDay()
        val key = "$packageName/$today"
        val editor = db.edit().putLong(key, db.getLong(key, 0L) + millis)
        db.all.keys
            .filter { it.substringAfterLast('/').toLong() <= today - DAYS }
            .forEach { editor.remove(it) }
        editor.apply()
    }

    fun week(context: Context, packageName: String? = null): Long =
        sumWeek(prefs(context).all, packageName, LocalDate.now().toEpochDay())

    fun sumWeek(entries: Map<String, *>, packageName: String?, today: Long): Long =
        entries.entries
            .filter { (key, _) ->
                key.substringAfterLast('/').toLong() > today - DAYS &&
                    (packageName == null || key.substringBeforeLast('/') == packageName)
            }
            .sumOf { it.value as Long }

    fun describeWeek(context: Context, packageName: String? = null): String {
        val minutes = week(context, packageName) / 60000
        return context.getString(R.string.play_time_week, minutes / 60, minutes % 60)
    }
}
