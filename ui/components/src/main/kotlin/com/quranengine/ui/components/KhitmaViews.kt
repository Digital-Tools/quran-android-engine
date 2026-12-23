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
import kotlinx.coroutines.delay

// Same look as the khitma on Mizan's Ramadan screen: one solid dark card with
// a gold border, in light and dark mode alike.
private val CardColor = Color(0xFF29231A)
private val Gold = Color(0xFFD4AF37)
private val Muted = Color.White.copy(alpha = 0.72f)
private val DoneGreen = Color(0xFF4CC38A)

/** Centred over the bar's white mark, kept inside the bar's width. */
@Composable
private fun TodayMark(text: String, position: Float) {
    Layout(
        content = {
            Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
 * Gold up to the fraction read, a white mark with "Today" over it where
 * today's reading ends, a notch between khitmas.
 */
@Composable
private fun KhitmaBar(progress: KhitmaProgress, height: Dp) {
    if (progress.todayEnds != null && progress.todayMark.isNotEmpty()) {
        TodayMark(progress.todayMark, progress.todayEnds)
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
            drawRect(Color.White.copy(alpha = 0.14f))
            drawRect(Gold, size = Size(size.width * progress.fraction, size.height))
            for (round in 1 until progress.rounds) {
                val notch = 2.dp.toPx()
                drawRect(
                    CardColor,
                    topLeft = Offset(size.width * round / progress.rounds - notch / 2, 0f),
                    size = Size(notch, size.height),
                )
            }
        }
        progress.todayEnds?.let { end ->
            val mark = 3.dp.toPx()
            drawRoundRect(
                Color.White,
                topLeft = Offset((size.width * end - mark / 2).coerceIn(0f, size.width - mark), 0f),
                size = Size(mark, size.height),
                cornerRadius = CornerRadius(mark / 2),
            )
        }
    }
}

@Composable
private fun TodayLine(progress: KhitmaProgress) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (progress.todayDone) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = DoneGreen,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(progress.today, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun KhitmaSurface(
    radius: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius),
        color = CardColor,
        contentColor = Color.White,
        border = BorderStroke(1.5.dp, Gold),
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

/** The khitma on the reader's home. */
@Composable
fun KhitmaCard(
    progress: KhitmaProgress,
    onContinueReading: (() -> Unit)?,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KhitmaSurface(radius = 20.dp, modifier = modifier) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(progress.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(progress.total, color = Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                progress.percent,
                color = Gold,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
            )
            // Full 48dp touch target, drawn into the card's own padding.
            IconButton(
                onClick = onHide,
                modifier = Modifier.offset(x = 14.dp, y = (-10).dp).size(48.dp),
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = progress.closeLabel,
                    tint = Muted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        KhitmaBar(progress, height = 10.dp)
        Spacer(Modifier.height(10.dp))
        TodayLine(progress)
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
            radius = 16.dp,
            modifier = Modifier
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .clickable(onClick = onDone),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    current.sitting.orEmpty(),
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(current.percent, color = Gold, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(8.dp))
            KhitmaBar(current, height = 8.dp)
            Spacer(Modifier.height(8.dp))
            TodayLine(current)
        }
    }
}
