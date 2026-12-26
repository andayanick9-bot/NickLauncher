package com.movtery.zalithlauncher.ui.theme.nick

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Decodes a theme picture off the main thread. [sample] shrinks it for thumbnails, and [blur]
 * shrinks it further so that scaling it back up looks soft, which costs nothing per frame.
 */
@Composable
fun rememberThemeImage(resource: Int, sample: Int = 1, blur: Int = 0): ImageBitmap? {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, resource, sample, blur) {
        value = withContext(Dispatchers.Default) {
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inScaled = false
            }
            var bitmap = BitmapFactory.decodeResource(context.resources, resource, options)
            if (blur > 0) {
                val factor = 1f + blur / 4f
                bitmap = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width / factor).toInt().coerceAtLeast(1),
                    (bitmap.height / factor).toInt().coerceAtLeast(1),
                    true
                )
            }
            bitmap.asImageBitmap()
        }
    }
    return image
}

@Composable
fun NickThemeBackground(theme: NickTheme, blur: Int, modifier: Modifier = Modifier) {
    val image = rememberThemeImage(theme.background, blur = blur)
    Crossfade(targetState = image, animationSpec = tween(450), label = "nickBackground") {
        if (it != null) {
            Image(
                modifier = modifier.fillMaxSize(),
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop
            )
        }
    }
}
