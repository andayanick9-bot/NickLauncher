package com.movtery.zalithlauncher.ui.screens.game.elements

import android.os.SystemClock
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.unit.OffsetSettingUnit
import com.movtery.zalithlauncher.ui.components.FloatingBall
import kotlinx.coroutines.delay
import org.lwjgl.glfw.CallbackBridge
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Small widgets drawn by the launcher, so they work on every game version without mods. */
@Composable
fun NickHud() {
    if (GameUiSettings.hudCps.state) CpsWidget()
    if (GameUiSettings.hudClock.state) ClockWidget()
    if (GameUiSettings.hudSession.state) SessionWidget()
}

@Composable
private fun HudBox(position: OffsetSettingUnit, text: String) {
    val current: Offset = position.state
    FloatingBall(
        position = current,
        onPositionChanged = { position.updateState(it) },
        onSavePos = { position.save() }
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            text = text,
            style = MaterialTheme.typography.labelMedium
        )
    }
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
    HudBox(GameUiSettings.hudCpsPos, text)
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
    HudBox(GameUiSettings.hudClockPos, text)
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
    HudBox(GameUiSettings.hudSessionPos, text)
}
