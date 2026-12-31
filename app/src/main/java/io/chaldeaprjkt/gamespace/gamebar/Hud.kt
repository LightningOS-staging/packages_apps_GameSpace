/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package io.chaldeaprjkt.gamespace.gamebar

import android.content.Context
import android.graphics.PixelFormat
import android.os.SystemClock
import android.text.format.DateUtils
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.android.axion.compose.lifecycle.repeatWhenAttached
import io.chaldeaprjkt.gamespace.R
import io.chaldeaprjkt.gamespace.data.AppSettings
import io.chaldeaprjkt.gamespace.utils.rememberLoad
import kotlinx.coroutines.delay

object HudState {
    var overlay by mutableStateOf(false)
    var style by mutableStateOf("pill")
    var crosshair by mutableStateOf(false)
    var timerStart by mutableLongStateOf(0L)
    var fps by mutableStateOf("--")

    val active get() = overlay || crosshair || timerStart != 0L
}

class Hud(
    private val context: Context,
    private val wm: WindowManager,
    private val appSettings: AppSettings,
) {
    private var view: ComposeView? = null

    fun update() {
        HudState.overlay = appSettings.overlay
        HudState.style = appSettings.overlayStyle
        HudState.crosshair = appSettings.crosshair
        if (!HudState.active) {
            remove()
        } else if (view == null) {
            view = createView().also { runCatching { wm.addView(it, layoutParams()) } }
        }
    }

    fun remove() {
        view?.let { runCatching { wm.removeViewImmediate(it) } }
        view = null
    }

    private fun createView() = ComposeView(context).apply {
        repeatWhenAttached {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    MaterialTheme(colorScheme = dynamicDarkColorScheme(context)) {
                        HudContent()
                    }
                }
            }
        }
    }

    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply {
        width = WindowManager.LayoutParams.MATCH_PARENT
        height = WindowManager.LayoutParams.MATCH_PARENT
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        preferMinimalPostProcessing = true
        setTrustedOverlay()
    }
}

private val HudBackground = Color(0xC0000000)

@Composable
private fun HudContent() {
    Box(modifier = Modifier.fillMaxSize()) {
        if (HudState.crosshair) Crosshair(Modifier.align(Alignment.Center))
        if (HudState.overlay) Readings()
        if (HudState.timerStart != 0L) Timer(Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun Crosshair(modifier: Modifier) {
    val color = Color(0xFF7EE8B0)
    Canvas(modifier = modifier.size(24.dp)) {
        val width = 2.dp.toPx()
        val gap = 3.dp.toPx()
        val c = center
        drawLine(color, Offset(0f, c.y), Offset(c.x - gap, c.y), width, StrokeCap.Round)
        drawLine(color, Offset(c.x + gap, c.y), Offset(size.width, c.y), width, StrokeCap.Round)
        drawLine(color, Offset(c.x, 0f), Offset(c.x, c.y - gap), width, StrokeCap.Round)
        drawLine(color, Offset(c.x, c.y + gap), Offset(c.x, size.height), width, StrokeCap.Round)
    }
}

@Composable
private fun Timer(modifier: Modifier) {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(500)
        }
    }
    Text(
        DateUtils.formatElapsedTime((now - HudState.timerStart).coerceAtLeast(0) / 1000),
        color = Color.White,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .padding(16.dp)
            .background(HudBackground, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.Readings() {
    val load = rememberLoad()
    val temperature = rememberBatteryInfo().temperatureC.toInt()
    val readings = listOfNotNull(
        "FPS" to HudState.fps,
        load.cpu?.let { "CPU" to "$it%" },
        load.gpu?.let { "GPU" to "$it%" },
        "Temp" to "$temperature\u00B0",
    )
    when (HudState.style) {
        "stack" -> Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .width(120.dp)
                .background(HudBackground, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            readings.forEach { (label, value) ->
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Reading(label, "", Modifier.weight(1f))
                    Reading("", value)
                }
            }
        }
        "graph" -> Graph(temperature, Modifier.align(Alignment.TopStart))
        else -> Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp)
                .background(HudBackground, RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            readings.forEach { (label, value) -> Reading(label, value) }
        }
    }
}

@Composable
private fun Reading(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label.isNotEmpty()) {
            Text(label, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelMedium)
        }
        if (value.isNotEmpty()) {
            Text(value, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Graph(temperature: Int, modifier: Modifier) {
    val samples = remember { mutableStateListOf<Int>() }
    LaunchedEffect(Unit) {
        while (true) {
            HudState.fps.toIntOrNull()?.let {
                if (samples.size == 60) samples.removeAt(0)
                samples.add(it)
            }
            delay(1000)
        }
    }
    val color = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .padding(16.dp)
            .width(240.dp)
            .background(HudBackground, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row {
            Reading(stringResource(R.string.overlay_graph_title), "", Modifier.weight(1f))
            Reading("", HudState.fps)
        }
        Canvas(modifier = Modifier.padding(vertical = 6.dp).size(212.dp, 40.dp)) {
            val top = (samples.maxOrNull() ?: 0).coerceAtLeast(1)
            val path = Path()
            samples.forEachIndexed { index, fps ->
                val x = size.width * index / 59
                val y = size.height * (1f - fps.toFloat() / top)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(width = 2.dp.toPx()))
        }
        Reading(
            stringResource(R.string.overlay_graph_summary, samples.minOrNull() ?: 0, temperature),
            "",
        )
    }
}
