package com.afn.sound.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afn.sound.data.PlaylistInfo
import com.afn.sound.data.Track
import com.afn.sound.data.deletePlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Barra do topo das telas internas: voltar, e ações à direita. */
@Composable
fun TopBar(onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = Color.White)
        }
        Spacer(Modifier.weight(1f))
        actions()
    }
}

/** "1 h 12 min" ou "24 min". */
fun formatLong(totalSeconds: Long): String {
    val minutes = (totalSeconds + 30) / 60
    return if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min" else "$minutes min"
}

/** Cor médio da capa, para o degradê do topo (como no design 05). */
private fun coverTint(path: String?): Int {
    if (path == null || !File(path).exists()) return 0xFF25252D.toInt()
    return try {
        val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
        val bmp = BitmapFactory.decodeFile(path, opts) ?: return 0xFF25252D.toInt()
        var r = 0L; var g = 0L; var b = 0L; var n = 0L
        for (x in 0 until bmp.width) for (y in 0 until bmp.height) {
            val c = bmp.getPixel(x, y)
            r += android.graphics.Color.red(c); g += android.graphics.Color.green(c); b += android.graphics.Color.blue(c); n++
        }
        bmp.recycle()
        if (n == 0L) return 0xFF25252D.toInt()
        // Escurece para não brigar com o texto, como no design.
        android.graphics.Color.rgb(
            ((r / n) * 0.45f).toInt().coerceIn(10, 120),
            ((g / n) * 0.45f).toInt().coerceIn(10, 120),
            ((b / n) * 0.45f).toInt().coerceIn(10, 120),
        )
    } catch (_: Exception) {
        0xFF25252D.toInt()
    }
}

/** Linha de faixa da playlist (05): capa 44, título, artista, duração e opções. */
@Composable
private fun PlaylistTrackRow(track: Track, playing: Boolean, onClick: () -> Unit, onMore: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(track.coverPath, Modifier.size(44.dp), corner = 6.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                track.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (playing) Accent else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (track.artist.isNotBlank()) {
                Text(track.artist, fontSize = 12.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(formatTime(track.durationSec.toLong()), fontSize = 13.sp, color = Muted, modifier = Modifier.padding(end = 4.dp))
        IconButton(onClick = onMore) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Opções", tint = Muted)
        }
    }
}

/** Tela de playlist (05 do design). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(ui: Ui, playlistId: Long, playlists: List<PlaylistInfo>) {
    val info = playlists.firstOrNull { it.playlist.id == playlistId }
    val tracks by remember(playlistId) { ui.app.db.tracks().observePlaylistTracks(playlistId) }
        .collectAsState(initial = emptyList())
    var confirmDelete by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val downloading by ui.app.downloads.jobs.collectAsState()
    val arriving = downloading.count { it.pending.playlistId == playlistId && !it.failed }
    val holder = ui.holder

    if (info == null) {
        LaunchedEffect(playlists) { if (playlists.none { it.playlist.id == playlistId } && playlists.isNotEmpty()) ui.back() }
        return
    }

    val tint = remember(info.playlist.id, info.coverPath) { coverTint(info.coverPath) }
    val isPlaying = holder.currentId != null && tracks.any { it.id.toString() == holder.currentId }

    LazyColumn(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(tint), Bg), endY = 700f)),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            TopBar(onBack = { ui.back() })
            Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                Cover(info.coverPath, Modifier.size(200.dp), corner = 12.dp)
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(info.playlist.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val description = if (arriving > 0) "Baixando mais $arriving…" else info.playlist.description
                if (!description.isNullOrBlank()) {
                    Text(description, fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
                val total = tracks.sumOf { it.durationSec.toLong() }
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(20.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                        Text("A", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Bg)
                    }
                    Text(
                        "Afn • ${countLabel(tracks.size)} • ${formatLong(total)} • ${formatSize(tracks.sumOf { it.sizeBytes })}",
                        fontSize = 12.sp,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            if (tracks.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Ações do design: baixar (pendente), adicionar (pendente) e mais.
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "Mais", tint = Color.White)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { holder.play(tracks.shuffled(), 0) }) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Aleatório", tint = Color.White)
                    }
                    Box(
                        Modifier
                            .padding(start = 8.dp)
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Accent)
                            .clickable {
                                if (isPlaying) holder.togglePlay() else holder.play(tracks, 0)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Tocar",
                            tint = Bg,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            } else {
                Text(
                    if (arriving > 0) "As músicas aparecem aqui conforme os downloads terminam."
                    else "Esta playlist está vazia. Toque nos três pontos de uma música e escolha \"Adicionar à playlist\".",
                    fontSize = 14.sp,
                    color = Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 32.dp),
                )
            }
        }
        itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
            PlaylistTrackRow(
                track,
                playing = holder.currentId == track.id.toString(),
                onClick = { holder.play(tracks, index) },
                onMore = { ui.menu = TrackMenu(track, playlistId) },
            )
        }
    }

    if (showMenu) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            containerColor = Surface1,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable {
                        showMenu = false
                        confirmDelete = true
                    }.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Danger)
                    Text("Excluir playlist", fontSize = 15.sp, color = Danger, modifier = Modifier.padding(start = 16.dp))
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir playlist?") },
            text = { Text("\"${info.playlist.name}\" some da biblioteca. As músicas continuam no aparelho.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    ui.back()
                    ui.app.scope.launch { ui.app.db.tracks().deletePlaylist(playlistId) }
                }) { Text("Excluir", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

/** Tela de artista (10 do design): foto circular centralizada, chip de gênero e músicas numeradas. */
@Composable
fun ArtistScreen(ui: Ui, name: String, tracks: List<Track>) {
    val holder = ui.holder
    val own = tracks.filter { it.artist == name }
    val genre = own.map { it.genre }.filter { it.isNotBlank() }.groupBy { it }.maxByOrNull { it.value.size }?.key
    val total = own.sumOf { it.durationSec.toLong() }
    val tint = remember(name, own.firstOrNull()?.coverPath) { coverTint(own.firstOrNull()?.coverPath) }
    val isPlaying = holder.currentId != null && own.any { it.id.toString() == holder.currentId }

    LazyColumn(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(tint), Bg), endY = 700f)),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            TopBar(onBack = { ui.back() })
            Box(Modifier.fillMaxWidth().padding(top = 16.dp), contentAlignment = Alignment.Center) {
                Cover(own.firstOrNull()?.coverPath, Modifier.size(140.dp), corner = 70.dp)
            }
            Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(name, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 20.dp))
                Text(
                    if (own.isEmpty()) "Nenhuma música" else "${countLabel(own.size)} • ${formatLong(total)}",
                    fontSize = 13.sp,
                    color = Muted,
                    modifier = Modifier.padding(top = 6.dp),
                )
                if (!genre.isNullOrBlank()) {
                    Box(
                        Modifier
                            .padding(top = 14.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Surface2)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(genre, fontSize = 12.sp, color = Muted)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Músicas", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (own.isNotEmpty()) {
                    IconButton(onClick = { holder.play(own.shuffled(), 0) }) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Aleatório", tint = Color.White)
                    }
                    Box(
                        Modifier
                            .padding(start = 8.dp)
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Accent)
                            .clickable {
                                if (isPlaying) holder.togglePlay() else holder.play(own, 0)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Tocar",
                            tint = Bg,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
        itemsIndexed(own, key = { _, t -> t.id }) { index, track ->
            // Linhas numeradas, sem capa, como no design.
            Row(
                Modifier.fillMaxWidth().clickable { holder.play(own, index) }.padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${index + 1}", fontSize = 13.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.size(width = 24.dp, height = 20.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        track.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (holder.currentId == track.id.toString()) Accent else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(formatTime(track.durationSec.toLong()), fontSize = 13.sp, color = Muted, maxLines = 1)
                }
                IconButton(onClick = { ui.menu = TrackMenu(track) }) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "Opções", tint = Muted)
                }
            }
        }
    }
}

@Composable
fun LikedScreen(ui: Ui, tracks: List<Track>) {
    val holder = ui.holder
    val liked = tracks.filter { it.liked }
    val isPlaying = holder.currentId != null && liked.any { it.id.toString() == holder.currentId }

    LazyColumn(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF8E2D1B), Bg), endY = 700f)),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            TopBar(onBack = { ui.back() })
            Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                LikedCover(Modifier.size(200.dp), corner = 12.dp)
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text("Músicas curtidas", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                val total = liked.sumOf { it.durationSec.toLong() }
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(20.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                        Text("A", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Bg)
                    }
                    Text(
                        "Afn • ${countLabel(liked.size)} • ${formatLong(total)}",
                        fontSize = 12.sp,
                        color = Muted,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            if (liked.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { holder.play(liked.shuffled(), 0) }) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Aleatório", tint = Color.White)
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .padding(start = 8.dp)
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Accent)
                            .clickable {
                                if (isPlaying) holder.togglePlay() else holder.play(liked, 0)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Tocar",
                            tint = Bg,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            } else {
                Text(
                    "Toque no coração de uma música e ela aparece aqui.",
                    fontSize = 14.sp,
                    color = Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 32.dp),
                )
            }
        }
        itemsIndexed(liked, key = { _, t -> t.id }) { index, track ->
            PlaylistTrackRow(
                track,
                playing = holder.currentId == track.id.toString(),
                onClick = { holder.play(liked, index) },
                onMore = { ui.menu = TrackMenu(track) },
            )
        }
    }
}
