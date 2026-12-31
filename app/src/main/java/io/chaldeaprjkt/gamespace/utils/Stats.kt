/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package io.chaldeaprjkt.gamespace.utils

import android.os.SystemClock
import android.os.health.SystemHealthManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class Load(val cpu: Int? = null, val gpu: Int? = null)

private val GPU_NODES = listOf(
    "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
    "/sys/kernel/ged/hal/gpu_utilization",
)

private fun readLine(path: String): String? =
    runCatching { File(path).useLines { it.first() } }.getOrNull()

private fun readIdle(): Pair<Long, Int>? = runCatching {
    val cores = File("/sys/devices/system/cpu")
        .listFiles { file -> file.name.matches(Regex("cpu\\d+")) }!!
        .filter { readLine("$it/online")?.trim() != "0" }
        .mapNotNull { File(it, "cpuidle").listFiles()?.takeIf { states -> states.isNotEmpty() } }
    val idle = cores.sumOf { states ->
        states.sumOf { readLine("$it/time")?.trim()?.toLongOrNull() ?: 0L }
    }
    if (cores.isEmpty()) null else idle to cores.size
}.getOrNull()

fun cpuLoad(idleMicros: Long, wallMicros: Long, cores: Int): Int =
    (100 - idleMicros * 100 / (wallMicros * cores)).toInt().coerceIn(0, 100)

private fun readGpu(health: SystemHealthManager): Int? =
    GPU_NODES.firstNotNullOfOrNull { node ->
        readLine(node)?.trim()?.takeWhile { it.isDigit() }?.toIntOrNull()?.coerceIn(0, 100)
    } ?: runCatching { health.getGpuHeadroom(null) }.getOrNull()
        ?.takeUnless { it.isNaN() }
        ?.let { (100 - it).toInt().coerceIn(0, 100) }

@Composable
fun rememberLoad(): Load {
    val context = LocalContext.current
    val load by produceState(Load()) {
        val health = context.getSystemService(SystemHealthManager::class.java)!!
        var lastIdle: Pair<Long, Int>? = null
        var lastTime = 0L
        while (true) {
            value = withContext(Dispatchers.IO) {
                val idle = readIdle()
                val time = SystemClock.elapsedRealtimeNanos() / 1000
                val previous = lastIdle
                val cpu = if (idle != null && previous != null && idle.second == previous.second) {
                    cpuLoad(idle.first - previous.first, time - lastTime, idle.second)
                } else {
                    null
                }
                lastIdle = idle
                lastTime = time
                Load(cpu, readGpu(health))
            }
            delay(1000)
        }
    }
    return load
}
