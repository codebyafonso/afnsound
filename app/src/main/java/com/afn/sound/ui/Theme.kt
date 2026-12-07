package com.afn.sound.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File

val Bg = Color(0xFF0E0E11)
val Surface1 = Color(0xFF1A1A20)
val Surface2 = Color(0xFF25252D)
val Accent = Color(0xFFFF6B35)
val Muted = Color(0xFFA0A0AB)
val Danger = Color(0xFFE5484D)

@Composable
fun AfnTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Bg,
            secondary = Accent,
            onSecondary = Bg,
            secondaryContainer = Surface2,
            onSecondaryContainer = Color.White,
            background = Bg,
            onBackground = Color.White,
            surface = Surface1,
            onSurface = Color.White,
            surfaceVariant = Surface2,
            onSurfaceVariant = Muted,
            surfaceContainer = Surface1,
            surfaceContainerHigh = Surface2,
            surfaceContainerLow = Surface1,
            outline = Color(0xFF3A3A44),
            error = Danger,
        ),
        content = {
            // Texto e ícones brancos também fora do Scaffold (player em tela cheia).
            CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
        },
    )
}

/** Controle deslizante fino, com bolinha, no lugar do padrão do Material. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AfnSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    color: Color = Accent,
    thumbSize: Dp = 16.dp,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = SliderDefaults.colors(
        thumbColor = color,
        activeTrackColor = color,
        inactiveTrackColor = Color(0x33FFFFFF),
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
        disabledThumbColor = Color(0xFF6A6A74),
        disabledActiveTrackColor = Color(0xFF6A6A74),
        disabledInactiveTrackColor = Color(0x1FFFFFFF),
        disabledActiveTickColor = Color.Transparent,
        disabledInactiveTickColor = Color.Transparent,
    )
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        thumb = {
            Box(Modifier.size(thumbSize).clip(CircleShape).background(if (enabled) color else Color(0xFF6A6A74)))
        },
        track = { state ->
            SliderDefaults.Track(
                sliderState = state,
                modifier = Modifier.height(4.dp),
                enabled = enabled,
                colors = colors,
                drawStopIndicator = null,
                thumbTrackGapSize = 0.dp,
            )
        },
    )
}

/** Slider horizontal do design: trilho 4, bolinha centralizada, zona de risco opcional. */
@Composable
fun AfnLinearSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    riskFrom: Float? = null,
    activeColor: Color = Accent,
    thumbRadiusDp: Float = 9f,
    trackHeightDp: Float = 4f,
    steps: Int = 0,
) {
    var width by remember { mutableStateOf(1f) }
    Box(
        modifier
            .fillMaxWidth()
            .height(24.dp)
            .onSizeChanged { width = it.width.coerceAtLeast(1).toFloat() }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset -> onValueChange(snap(offset.x / width, steps)) },
                    onDragEnd = onValueChangeFinished,
                ) { change, _ ->
                    change.consume()
                    onValueChange(snap(change.position.x / width, steps))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val trackY = size.height / 2f
            val half = trackHeightDp.dp.toPx() / 2f
            val corner = CornerRadius(half)
            drawRoundRect(Color(0x1FFFFFFF), cornerRadius = corner, size = Size(size.width, half * 2), topLeft = Offset(0f, trackY - half))
            if (riskFrom != null) {
                drawRoundRect(
                    Color(0x66E5484D),
                    topLeft = Offset(size.width * riskFrom, trackY - half),
                    size = Size(size.width * (1 - riskFrom), half * 2),
                    cornerRadius = corner,
                )
            }
            val w = size.width * value
            drawRoundRect(activeColor, size = Size(w, half * 2), topLeft = Offset(0f, trackY - half), cornerRadius = corner)
            drawCircle(Color.White, radius = thumbRadiusDp.dp.toPx(), center = Offset(w, trackY))
        }
    }
}

private fun snap(raw: Float, steps: Int): Float =
    if (steps <= 0) raw.coerceIn(0f, 1f) else ((raw * steps).let { kotlin.math.round(it) } / steps).coerceIn(0f, 1f)

/** Capa da faixa; sem imagem, mostra um degradê no lugar. */
@Composable
fun Cover(path: String?, modifier: Modifier = Modifier, corner: Dp = 6.dp) {
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(Color(0xFF0F2027), Color(0xFF2C5364))))
    ) {
        if (path != null) {
            AsyncImage(
                model = File(path),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Chave do design: 44x26 com bolinha de 20. */
@Composable
fun AfnSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val track = if (checked) Accent else Color(0xFF2E2E36)
    val thumb = if (checked) Color.White else Color(0xFF7A7A85)
    Box(
        Modifier
            .size(width = 44.dp, height = 26.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(track)
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .padding(start = if (checked) 21.dp else 3.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumb)
        )
    }
}

/** Chip do design: 32 de altura, raio 18, texto 13. */
@Composable
fun AfnChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Accent else Surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Bg else Color.White,
            maxLines = 1,
        )
    }
}

fun formatTime(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    else "%d:%02d".format(s / 60, s % 60)
}

fun formatSize(bytes: Long): String =
    if (bytes >= 1_000_000_000) "%.1f GB".format(bytes / 1e9) else "%.0f MB".format(bytes / 1e6)
