package com.quranengine.ui.quran

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ColorFilter
import com.quranengine.ui.theme.QuranTheme

enum class QuranImageRenderMode {
    TINTED,

    /** Coloured ink without paper: light and dark swap in dark themes, the hue stays. */
    INVERT_IN_DARK_MODE,

    /** A solid page with its own colours; [printedPage] darkens it in dark themes. */
    PRINTED,
}

@Composable
fun QuranThemedImage(
    bitmap: Bitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    renderMode: QuranImageRenderMode = QuranImageRenderMode.TINTED,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val colorFilter = when (renderMode) {
        QuranImageRenderMode.TINTED -> ColorFilter.tint(QuranTheme.colors.arabicText)
        QuranImageRenderMode.INVERT_IN_DARK_MODE -> if (QuranTheme.isDark) darkPageColorFilter else null
        QuranImageRenderMode.PRINTED -> null
    }

    Image(
        painter = BitmapPainter(bitmap.asImageBitmap()),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        colorFilter = colorFilter,
    )
}
