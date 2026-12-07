package com.afn.sound.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afn.sound.data.Prefs
import com.afn.sound.data.Track
import com.afn.sound.player.PlayerHolder

@Composable
fun MiniPlayer(
    holder: PlayerHolder,
    track: Track?,
    onToggleLike: (Track) -> Unit,
    onOpen: () -> Unit,
) {
    Column(
        Modifier
            .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF2A2A33))
            .clickable(onClick = onOpen)
    ) {
        Row(
            Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Cover(holder.coverPath, Modifier.size(44.dp), corner = 6.dp)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(holder.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(holder.artist, fontSize = 12.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (track != null) {
                Spacer(Modifier.width(10.dp))
                IconButton(onClick = { onToggleLike(track) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (track.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (track.liked) "Remover das curtidas" else "Curtir",
                        tint = if (track.liked) Accent else Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(onClick = { holder.togglePlay() }, modifier = Modifier.size(32.dp)) {
                Icon(
                    if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (holder.isPlaying) "Pausar" else "Tocar",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        val fraction = if (holder.durationMs > 0) holder.positionMs.toFloat() / holder.durationMs else 0f
        // Barra de progresso tocável: toque/arraste busca a posição.
        MiniProgress(holder, fraction)
    }
}

/** Linha fina do mini player, com toque e arraste para buscar a posição. */
@Composable
private fun MiniProgress(holder: PlayerHolder, fraction: Float) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: fraction.coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(10.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    holder.seekTo(((offset.x / size.width).coerceIn(0f, 1f) * holder.durationMs).toLong())
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        dragging?.let { holder.seekTo((it * holder.durationMs).toLong()) }
                        dragging = null
                    },
                    onDragCancel = { dragging = null },
                ) { change, _ ->
                    change.consume()
                    dragging = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(Color(0x33FFFFFF))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(shown)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(Accent)
            )
        }
    }
}

/** Diálogo do temporizador de sono (recurso dos players líderes da pesquisa). */@Composable
fun SleepTimerDialog(ui: Ui) {
    val dismiss = { ui.showSleepTimer = false }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Temporizador de sono") },
        text = {
            Column {
                Text(
                    if (ui.sleepMinutes > 0) "A música pausa em ${ui.sleepMinutes} minutos."
                    else "Escolha em quanto tempo a música pausa:",
                    fontSize = 14.sp,
                    color = Muted,
                )
                listOf(15, 30, 45, 60).forEach { minutes ->
                    TextButton(onClick = { ui.setSleepTimer(minutes); dismiss() }) {
                        Text("Em $minutes minutos", color = Color.White)
                    }
                }
                if (ui.sleepMinutes > 0) {
                    TextButton(onClick = { ui.setSleepTimer(0); dismiss() }) {
                        Text("Desligar", color = Danger)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = dismiss) { Text("Fechar") }
        },
    )
}

@Composable
fun FullPlayer(ui: Ui, tracks: List<Track>) {
    val holder = ui.holder
    val onClose = { ui.showPlayer = false }
    val track = tracks.firstOrNull { it.id.toString() == holder.currentId }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val duration = holder.durationMs.coerceAtLeast(1L).toFloat()
    val shown = dragging ?: holder.positionMs.toFloat().coerceIn(0f, duration)

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2C5364), Bg, Bg)))
            // Consome os toques para não acionar a tela que está atrás.
            .clickable(enabled = false) {}
            .systemBarsPadding()
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Fechar", tint = Color.White)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TOCANDO AGORA", fontSize = 11.sp, color = Muted, letterSpacing = 1.sp)
                }
                IconButton(onClick = { track?.let { ui.menu = TrackMenu(it) } }, enabled = track != null) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Opções", tint = Color.White)
                }
            }

            Spacer(Modifier.height(26.dp))
            Cover(holder.coverPath, Modifier.fillMaxWidth().aspectRatio(1f), corner = 12.dp)
            Spacer(Modifier.height(28.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(holder.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        holder.artist,
                        fontSize = 15.sp,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(enabled = holder.artist.isNotBlank()) { ui.open(Dest.ArtistDest(holder.artist)) },
                    )
                }
                if (track != null) {
                    IconButton(onClick = { ui.toggleLike(track) }) {
                        Icon(
                            if (track.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (track.liked) "Remover das curtidas" else "Curtir",
                            tint = if (track.liked) Accent else Color.White,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            AfnLinearSlider(
                value = shown / duration,
                onValueChange = { dragging = (it * duration) },
                onValueChangeFinished = {
                    dragging?.let { holder.seekTo(it.toLong()) }
                    dragging = null
                },
                activeColor = Color.White,
                thumbRadiusDp = 6f,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime((shown / 1000).toLong()), fontSize = 12.sp, color = Muted)
                Text(formatTime(holder.durationMs / 1000), fontSize = 12.sp, color = Muted)
            }

            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { holder.toggleShuffle() }) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Aleatório", tint = if (holder.shuffle) Accent else Muted)
                }
                IconButton(onClick = { holder.previous() }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", tint = Color.White, modifier = Modifier.size(32.dp))
                }
                Box(
                    Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { holder.togglePlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (holder.isPlaying) "Pausar" else "Tocar",
                        tint = Bg,
                        modifier = Modifier.size(28.dp),
                    )
                }
                IconButton(onClick = { holder.next() }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Próxima", tint = Color.White, modifier = Modifier.size(32.dp))
                }
                IconButton(onClick = { holder.toggleRepeat() }) {
                    Icon(Icons.Rounded.Repeat, contentDescription = "Repetir", tint = if (holder.repeat) Accent else Muted)
                }
            }

            // Selo de faixa salva no aparelho + atalho da fila.
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1A1A20))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
                    Text("Salva no aparelho", fontSize = 12.sp, color = Color.White, modifier = Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { ui.showSleepTimer = true }) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = "Temporizador de sono",
                        tint = if (ui.sleepMinutes > 0) Accent else Muted,
                    )
                }
                IconButton(onClick = { ui.open(Dest.Equalizer) }) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Equalizador", tint = if (Prefs.eqEnabled || Prefs.boostEnabled) Accent else Muted)
                }
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = { ui.showQueue = true }) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Fila", tint = Color.White)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
