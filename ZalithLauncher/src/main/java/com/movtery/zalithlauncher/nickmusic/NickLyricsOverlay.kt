package com.movtery.zalithlauncher.nickmusic

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import com.movtery.zalithlauncher.setting.GameUiSettings
import kotlinx.coroutines.delay
import kotlin.math.sin
import android.graphics.Color as AndroidColor

enum class LyricStyle(val label: String) { WHITE("White"), RAINBOW("Rainbow"), GRADIENT("Gradient"), NEON("Neon") }

private class Look(
    val size: Float,
    val alpha: Int,
    val style: LyricStyle,
    val wave: Boolean,
    val worm: Boolean,
    val glow: Boolean
)

/** The current song's lyrics: saved ones first, then online when the user allowed it. */
@Composable
fun rememberLyrics(): List<LyricLine> {
    val context = LocalContext.current
    val key = NickPlaying.key
    val revision = NickLyrics.revision
    val online = GameUiSettings.lyricsOnline.state
    var lines by remember(key) { mutableStateOf<List<LyricLine>>(emptyList()) }
    LaunchedEffect(key, revision, online) {
        lines = NickLyrics.load(context, key)
        if (lines.isEmpty() && online) {
            //the length arrives a moment after the song starts
            delay(1500)
            if (NickLrcLib.fetch(context, key, NickPlaying.title, NickPlaying.artist, NickPlaying.duration())) {
                lines = NickLyrics.load(context, key)
            }
        }
    }
    return lines
}

/** The line being sung, shown in the launcher's player. */
@Composable
fun NickLyricLine() {
    val lines = rememberLyrics()
    if (lines.isEmpty()) return
    var text by remember { mutableStateOf("") }
    LaunchedEffect(lines) {
        while (true) {
            text = lines.getOrNull(NickLyrics.indexAt(lines, NickPlaying.position()))?.text.orEmpty()
            delay(250)
        }
    }
    Text(
        text = text.ifEmpty { "\u266a" },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center
    )
}

/**
 * Synced lyrics drawn over the game. It takes no touches, so the controls under it keep
 * working, and it only redraws while a song with lyrics is playing.
 */
@Composable
fun NickLyricsOverlay() {
    if (!GameUiSettings.lyricsOn.state) return
    NickPlaying.Watch()
    if (!NickPlaying.active) return
    val uri = NickPlaying.key
    val lines = rememberLyrics()
    if (lines.isEmpty()) return

    var position by remember { mutableLongStateOf(0L) }
    var clock by remember { mutableLongStateOf(0L) }
    val playing = NickPlaying.isPlaying
    val rain = GameUiSettings.lyricsRain.state
    val particles = GameUiSettings.lyricsParticles.state
    val lightning = GameUiSettings.lyricsLightning.state

    LaunchedEffect(playing, uri) {
        position = NickPlaying.position()
        while (!playing) {
            delay(500)
            position = NickPlaying.position()
        }
        while (playing) {
            withFrameMillis { clock = it }
            position = NickPlaying.position()
            //30 frames a second is smooth for text and leaves the GPU to the game
            delay(24)
        }
    }

    val index = NickLyrics.indexAt(lines, position)
    if (index < 0) return

    val look = Look(
        size = GameUiSettings.lyricsSize.state.toFloat(),
        alpha = GameUiSettings.lyricsOpacity.state * 255 / 100,
        style = LyricStyle.entries.firstOrNull { it.name == GameUiSettings.lyricsStyle.state } ?: LyricStyle.WHITE,
        wave = GameUiSettings.lyricsWave.state,
        worm = GameUiSettings.lyricsWorm.state,
        glow = GameUiSettings.lyricsGlow.state
    )
    val speed = GameUiSettings.lyricsSpeed.state / 100f
    val anchorX = GameUiSettings.lyricsX.state / 100f
    val anchorY = GameUiSettings.lyricsY.state / 100f
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val time = clock / 1000f * speed
        val textSize = look.size * density
        paint.textSize = textSize
        //keeps the text to one side, away from the crosshair
        val width = size.width * 0.34f
        val left = (size.width * anchorX - width / 2).coerceIn(8f, size.width - width - 8f)
        val top = size.height * anchorY

        val entering = ((position - lines[index].timeMs) / 350f).coerceIn(0f, 1f)
        val rise = (1f - entering) * textSize

        var y = top + rise
        if (index > 0) {
            //the last line fades out above the new one
            wrap(lines[index - 1].text, paint, width).forEach {
                drawLine(it, left, y - textSize * 1.4f, paint, look, time, (look.alpha * 0.35f * (1f - entering)).toInt())
            }
        }
        wrap(lines[index].text, paint, width).forEach {
            drawLine(it, left, y, paint, look, time, (look.alpha * (0.3f + 0.7f * entering)).toInt())
            y += textSize * 1.3f
        }
        lines.getOrNull(index + 1)?.let { next ->
            paint.textSize = textSize * 0.75f
            wrap(next.text, paint, width).firstOrNull()?.let {
                drawLine(it, left, y, paint, look, time, look.alpha * 2 / 5)
            }
        }

        if (particles) drawParticles(left, top, width, textSize, time, look.alpha)
        if (rain) drawRain(left, top, width, textSize, time, look.alpha)
        if (lightning) drawLightning(left, top, width, textSize, clock, look.alpha)
    }
}

private fun wrap(text: String, paint: Paint, width: Float): List<String> {
    if (text.isEmpty()) return listOf("\u266a")
    val rows = mutableListOf<String>()
    var row = ""
    text.split(' ').forEach { word ->
        val longer = if (row.isEmpty()) word else "$row $word"
        if (row.isNotEmpty() && paint.measureText(longer) > width) {
            rows.add(row)
            row = word
        } else row = longer
    }
    rows.add(row)
    return rows.take(3)
}

private fun DrawScope.drawLine(
    text: String,
    x: Float,
    y: Float,
    paint: Paint,
    look: Look,
    time: Float,
    alpha: Int
) {
    if (alpha <= 0) return
    drawIntoCanvas { canvas ->
        var cursor = x
        var i = 0
        while (i < text.length) {
            //keeps emoji and other paired characters together
            val count = Character.charCount(text.codePointAt(i))
            val glyph = text.substring(i, i + count)
            val color = when (look.style) {
                LyricStyle.WHITE -> AndroidColor.WHITE
                LyricStyle.RAINBOW -> AndroidColor.HSVToColor(floatArrayOf((time * 90 + i * 14) % 360, 0.75f, 1f))
                LyricStyle.GRADIENT -> AndroidColor.HSVToColor(
                    floatArrayOf(190f + 100f * (0.5f + 0.5f * sin(time * 2 + i * 0.25f)), 0.6f, 1f)
                )
                LyricStyle.NEON -> AndroidColor.WHITE
            }
            paint.color = color
            paint.alpha = alpha
            val shadow = when {
                look.style == LyricStyle.NEON -> AndroidColor.HSVToColor(floatArrayOf((time * 30) % 360, 1f, 1f))
                look.glow -> color
                else -> AndroidColor.BLACK
            }
            val radius = if (look.style == LyricStyle.NEON || look.glow) paint.textSize * 0.45f
            else paint.textSize * 0.12f
            paint.setShadowLayer(radius, 0f, 0f, shadow)

            val waveY = if (look.wave) sin(time * 4 + i * 0.45f) * paint.textSize * 0.14f else 0f
            //the worm crawls: each letter squeezes toward its neighbour in turn
            val wormX = if (look.worm) sin(time * 5 - i * 0.6f) * paint.textSize * 0.08f else 0f
            val wormY = if (look.worm) sin(time * 5 - i * 0.6f + 1.6f) * paint.textSize * 0.10f else 0f
            canvas.nativeCanvas.drawText(glyph, cursor + wormX, y + waveY + wormY, paint)
            cursor += paint.measureText(glyph)
            i += count
        }
    }
}

private fun DrawScope.drawParticles(left: Float, top: Float, width: Float, text: Float, time: Float, alpha: Int) {
    repeat(16) { i ->
        val life = (time * 0.35f + i * 0.0625f) % 1f
        val x = left + width * ((i * 0.618f) % 1f) + sin(time + i) * text * 0.4f
        val y = top + text * 2f - life * text * 4f
        drawCircle(
            color = Color.White.copy(alpha = (1f - life) * alpha / 255f),
            radius = 1.5f * density + (i % 3),
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawRain(left: Float, top: Float, width: Float, text: Float, time: Float, alpha: Int) {
    repeat(24) { i ->
        val fall = (time * 1.3f + i * 0.137f) % 1f
        val x = left + width * ((i * 0.381f) % 1f)
        val y = top - text * 2.5f + fall * text * 5f
        drawLine(
            color = Color(0xFF9ECFFF).copy(alpha = 0.6f * alpha / 255f),
            start = Offset(x, y),
            end = Offset(x - 2f * density, y + 8f * density),
            strokeWidth = density
        )
    }
}

/** A short, small bolt every few seconds. It stays beside the text and never flashes the screen. */
private fun DrawScope.drawLightning(left: Float, top: Float, width: Float, text: Float, clock: Long, alpha: Int) {
    if (clock % 4000 > 160) return
    val seed = (clock / 4000).toInt()
    var x = left + width * ((seed * 0.618f) % 1f)
    var y = top - text * 2.5f
    repeat(5) { step ->
        val nextX = x + (if ((seed + step) % 2 == 0) 9f else -7f) * density
        val nextY = y + text * 0.6f
        drawLine(
            color = Color(0xFFFFF3A0).copy(alpha = alpha / 255f),
            start = Offset(x, y),
            end = Offset(nextX, nextY),
            strokeWidth = 2f * density
        )
        x = nextX
        y = nextY
    }
}
