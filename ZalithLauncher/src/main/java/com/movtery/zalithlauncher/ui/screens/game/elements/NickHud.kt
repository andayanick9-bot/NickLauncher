package com.movtery.zalithlauncher.ui.screens.game.elements

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.game.keycodes.mapToKeycode
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.unit.OffsetSettingUnit
import com.movtery.zalithlauncher.ui.components.FloatingBall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lwjgl.glfw.CallbackBridge
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val KEY_T = 84
private const val KEY_ENTER = 257

/** Small widgets drawn by the launcher, so they work on every game version without mods. */
@Composable
fun NickHud() {
    if (GameUiSettings.hudFps.state) FpsWidget()
    if (GameUiSettings.hudCps.state) CpsWidget()
    if (GameUiSettings.hudClock.state) ClockWidget()
    if (GameUiSettings.hudSession.state) SessionWidget()
    if (GameUiSettings.hudMemory.state) MemoryWidget()
    if (GameUiSettings.hudKeys.state) KeysWidget()
    if (GameUiSettings.hudGg.state) GgWidget()
}

@Composable
private fun HudBox(
    position: OffsetSettingUnit,
    onClick: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val current: Offset = position.state
    val scale = GameUiSettings.hudScale.state / 100f
    val shade = GameUiSettings.hudOpacity.state / 100f
    val density = LocalDensity.current
    CompositionLocalProvider(
        //scaling the density resizes the widget together with its touch area
        LocalDensity provides Density(density.density * scale, density.fontScale)
    ) {
        FloatingBall(
            position = current,
            onPositionChanged = { position.updateState(it) },
            onSavePos = { position.save() },
            onClick = onClick,
            color = Color.Black.copy(alpha = shade)
        ) {
            Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun HudText(text: String) {
    Text(text = text, color = Color.White, style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun FpsWidget() {
    val text by produceState("FPS \u2013") {
        while (true) {
            val fps = CallbackBridge.getCurrentFps()
            value = if (fps > 0) "%d FPS \u00b7 %.1f ms".format(fps, 1000f / fps) else "0 FPS"
            delay(1000)
        }
    }
    HudBox(GameUiSettings.hudFpsPos) { HudText(text) }
}

@Composable
private fun CpsWidget() {
    val text by produceState("CPS 0 | 0") {
        CallbackBridge.nickLeftClicks.set(0)
        CallbackBridge.nickRightClicks.set(0)
        //four quarter-second buckets make a one second window
        val left = IntArray(4)
        val right = IntArray(4)
        var slot = 0
        while (true) {
            delay(250)
            left[slot] = CallbackBridge.nickLeftClicks.getAndSet(0)
            right[slot] = CallbackBridge.nickRightClicks.getAndSet(0)
            slot = (slot + 1) % 4
            value = "CPS ${left.sum()} | ${right.sum()}"
        }
    }
    HudBox(GameUiSettings.hudCpsPos) { HudText(text) }
}

@Composable
private fun ClockWidget() {
    val format = remember { DateTimeFormatter.ofPattern("h:mm a") }
    val text by produceState("") {
        while (true) {
            value = LocalTime.now().format(format)
            delay(1000)
        }
    }
    HudBox(GameUiSettings.hudClockPos) { HudText(text) }
}

@Composable
private fun SessionWidget() {
    val start = remember { SystemClock.elapsedRealtime() }
    val text by produceState("0:00") {
        while (true) {
            val seconds = (SystemClock.elapsedRealtime() - start) / 1000
            value = "%d:%02d".format(seconds / 60, seconds % 60)
            delay(1000)
        }
    }
    HudBox(GameUiSettings.hudSessionPos) { HudText(text) }
}

@Composable
private fun MemoryWidget() {
    val context = LocalContext.current
    val text by produceState("RAM \u2013") {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        while (true) {
            value = withContext(Dispatchers.IO) {
                val info = ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
                val used = (info.totalMem - info.availMem) / 1073741824f
                "Game %d MB \u00b7 RAM %.1f/%.1f GB".format(
                    Debug.getPss() / 1024, used, info.totalMem / 1073741824f
                )
            }
            delay(3000)
        }
    }
    HudBox(GameUiSettings.hudMemoryPos) { HudText(text) }
}

@Composable
private fun KeysWidget() {
    //polled a few times a frame at most; unchanged values do not redraw
    val held by produceState(0) {
        while (true) {
            value = CallbackBridge.nickHeld
            delay(32)
        }
    }
    HudBox(GameUiSettings.hudKeysPos) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Key("W", held and 1 != 0)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Key("A", held and 2 != 0)
                Key("S", held and 4 != 0)
                Key("D", held and 8 != 0)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Key("LMB", held and 64 != 0, 40)
                Key("RMB", held and 128 != 0, 40)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Key("Shift", held and 32 != 0, 40)
                Key("Space", held and 16 != 0, 40)
            }
        }
    }
}

@Composable
private fun Key(label: String, down: Boolean, width: Int = 26) {
    Box(
        modifier = Modifier
            .width(width.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (down) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (down) Color.Black else Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

/** Opens chat, types the saved message and presses Enter. */
@Composable
private fun GgWidget() {
    val scope = rememberCoroutineScope()
    HudBox(
        position = GameUiSettings.hudGgPos,
        onClick = {
            scope.launch {
                //only while playing: in a menu these keys would do something else
                if (!CallbackBridge.isGrabbing()) return@launch
                val message = GameUiSettings.hudGgText.getValue()
                CallbackBridge.sendKeyPress(mapToKeycode("key_key.chat", "key.keyboard.t") ?: KEY_T)
                delay(250)
                message.forEach { CallbackBridge.sendChar(it, 0) }
                delay(100)
                CallbackBridge.sendKeyPress(KEY_ENTER)
            }
        }
    ) {
        HudText("GG")
    }
}
