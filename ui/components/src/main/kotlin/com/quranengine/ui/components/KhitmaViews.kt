package com.quranengine.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quranengine.ui.theme.QuranTheme
import kotlinx.coroutines.delay

private val Gold = Color(0xFFD4AF37)

private class KhitmaStyle(
    val card: Color,
    val text: Color,
    val muted: Color,
    val track: Color,
    val goldText: Color,
    val goldBar: Color,
    val done: Color,
)

/** The bar over the mushaf stays dark in light and dark mode alike. */
private val ToastStyle = KhitmaStyle(
    card = Color(0xFF29231A),
    text = Color.White,
    muted = Color.White.copy(alpha = 0.72f),
    track = Color.White.copy(alpha = 0.14f),
    goldText = Gold,
    goldBar = Gold,
    done = Color(0xFF4CC38A),
)

/** The home card sits among the surah rows and takes their background. */
@Composable
private fun homeStyle(): KhitmaStyle {
    val colors = QuranTheme.colors
    val dark = QuranTheme.isDark
    return KhitmaStyle(
        card = colors.secondaryBackground,
        text = colors.text,
        muted = colors.secondaryText,
        track = colors.text.copy(alpha = 0.14f),
        // Gold is too pale to read on a light background.
        goldText = if (dark) Gold else Color(0xFF7A5C00),
        goldBar = if (dark) Gold else Color(0xFFB48A14),
        done = if (dark) Color(0xFF4CC38A) else Color(0xFF1B7A4B),
    )
}

/** Centred over the bar's mark, kept inside the bar's width. */
@Composable
private fun TodayMark(text: String, position: Float, color: Color) {
    Layout(
        content = {
            Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        },
        // The line under the bar says it already.
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
    ) { measurables, constraints ->
        val label = measurables.single().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = constraints.maxWidth
        layout(width, label.height) {
            val left = (width * position - label.width / 2f).toInt()
            label.place(left.coerceIn(0, (width - label.width).coerceAtLeast(0)), 0)
        }
    }
}

/**
 * Gold up to the fraction read, a mark with "Today" over it where
 * today's reading ends, a notch between khitmas.
 */
@Composable
private fun KhitmaBar(progress: KhitmaProgress, style: KhitmaStyle, height: Dp, showsToday: Boolean = true) {
    if (showsToday && progress.todayEnds != null && progress.todayMark.isNotEmpty()) {
        TodayMark(progress.todayMark, progress.todayEnds, style.text)
    }
    Canvas(Modifier.fillMaxWidth().height(height + 6.dp)) {
        val top = 3.dp.toPx()
        val barHeight = height.toPx()
        val track = Path().apply {
            addRoundRect(
                RoundRect(0f, top, size.width, top + barHeight, CornerRadius(barHeight / 2)),
            )
        }
        clipPath(track) {
            drawRect(style.track)
            drawRect(style.goldBar, size = Size(size.width * progress.fraction, size.height))
            for (round in 1 until progress.rounds) {
                val notch = 2.dp.toPx()
                drawRect(
                    style.card,
                    topLeft = Offset(size.width * round / progress.rounds - notch / 2, 0f),
                    size = Size(notch, size.height),
                )
            }
        }
        progress.todayEnds?.takeIf { showsToday }?.let { end ->
            val mark = 3.dp.toPx()
            drawRoundRect(
                style.text,
                topLeft = Offset((size.width * end - mark / 2).coerceIn(0f, size.width - mark), 0f),
                size = Size(mark, size.height),
                cornerRadius = CornerRadius(mark / 2),
            )
        }
    }
}

@Composable
private fun TodayLine(progress: KhitmaProgress, style: KhitmaStyle) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (progress.todayDone) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = style.done,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(progress.today, color = style.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun KhitmaSurface(
    style: KhitmaStyle,
    radius: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius),
        color = style.card,
        contentColor = style.text,
        border = BorderStroke(1.5.dp, Gold),
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

/** The khitma on the reader's home: the full card, or one slim line after its X. */
@Composable
fun KhitmaCard(
    progress: KhitmaProgress,
    isSmall: Boolean,
    onContinueReading: (() -> Unit)?,
    onSmallChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = homeStyle()
    if (isSmall) {
        KhitmaLine(progress, style, onClick = { onSmallChange(false) }, modifier = modifier)
        return
    }
    KhitmaSurface(style, radius = 20.dp, modifier = modifier) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(progress.title, color = style.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(progress.total, color = style.muted, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                progress.percent,
                color = style.goldText,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
            )
            // Full 48dp touch target, drawn into the card's own padding.
            IconButton(
                onClick = { onSmallChange(true) },
                modifier = Modifier.offset(x = 14.dp, y = (-10).dp).size(48.dp),
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = progress.closeLabel,
                    tint = style.muted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        KhitmaBar(progress, style, height = 10.dp)
        Spacer(Modifier.height(10.dp))
        TodayLine(progress, style)
        if (!progress.done && onContinueReading != null) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onContinueReading,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black),
            ) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(progress.continueLabel, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun KhitmaLine(progress: KhitmaProgress, style: KhitmaStyle, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(20.dp),
        color = style.card,
        contentColor = style.text,
        border = BorderStroke(1.5.dp, Gold),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    progress.title,
                    color = style.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    progress.percent,
                    color = style.goldText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = style.muted,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            KhitmaBar(progress, style, height = 5.dp, showsToday = false)
        }
    }
}

/**
 * Slides up for a few seconds when the reader leaves the mushaf; a tap puts
 * it away.
 */
@Composable
fun KhitmaToast(progress: KhitmaProgress?, onDone: () -> Unit, modifier: Modifier = Modifier) {
    // Keeps the last text on screen while it slides away.
    var shown by remember { mutableStateOf(progress) }
    LaunchedEffect(progress) {
        if (progress != null) {
            shown = progress
            delay(5_000)
            onDone()
        }
    }
    AnimatedVisibility(
        visible = progress != null,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier.widthIn(max = 480.dp),
    ) {
        val current = shown ?: return@AnimatedVisibility
        KhitmaSurface(
            ToastStyle,
            radius = 16.dp,
            modifier = Modifier
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .clickable(onClick = onDone),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    current.sitting.orEmpty(),
                    color = ToastStyle.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(current.percent, color = ToastStyle.goldText, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(8.dp))
            KhitmaBar(current, ToastStyle, height = 8.dp)
            Spacer(Modifier.height(8.dp))
            TodayLine(current, ToastStyle)
        }
    }
}
