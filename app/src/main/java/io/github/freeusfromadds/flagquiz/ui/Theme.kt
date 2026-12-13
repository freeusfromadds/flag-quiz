package io.github.freeusfromadds.flagquiz.ui

import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

val CorrectGreen = Color(0xFF2E7D32)
val WrongRed = Color(0xFFC62828)

@Composable
fun FlagQuizTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colors, content = content)
}

private object FlagCache {
    val cache = LruCache<String, ImageBitmap>(24)
}

/** Shows the bundled flag image for an ISO country [code]. */
@Composable
fun FlagImage(code: String, modifier: Modifier = Modifier, contentDescription: String? = "Flag") {
    val context = LocalContext.current
    val bitmap = remember(code) {
        FlagCache.cache.get(code) ?: context.assets.open("flags/$code.webp").use {
            BitmapFactory.decodeStream(it).asImageBitmap()
        }.also { FlagCache.cache.put(code, it) }
    }
    Image(
        bitmap = bitmap,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(6.dp))
            // Thin outline so white parts of a flag (Japan, Cyprus...) stay visible.
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp)),
    )
}
