package com.afn.sound.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.afn.sound.data.Genres
import com.afn.sound.data.PlaylistInfo
import com.afn.sound.data.Track
import com.afn.sound.download.Candidate
import com.afn.sound.download.Pending
import com.afn.sound.download.PlaylistImport
import com.afn.sound.download.WantedTrack
import kotlinx.coroutines.launch

/** Linha do menu: ícone branco (ou da cor passada) + rótulo 15. */
@Composable
private fun SheetAction(icon: ImageVector, label: String, color: Color = Color.White, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Text(label, fontSize = 15.sp, color = color, modifier = Modifier.padding(start = 16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsSheet(ui: Ui, menu: TrackMenu) {
    val track = menu.track
    var confirmDelete by remember { mutableStateOf(false) }
    val close = { ui.menu = null }

    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface1,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Cover(track.coverPath, Modifier.size(48.dp), corner = 6.dp)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(track.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(track.artist, formatTime(track.durationSec.toLong()), formatSize(track.sizeBytes))
                            .filter { it.isNotBlank() }.joinToString(" • "),
                        fontSize = 13.sp,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(Modifier.padding(top = 16.dp, bottom = 4.dp), color = Color(0x0FFFFFFF))

            // Ordem do design: curtir, playlist, fila, a seguir, artista, editar, excluir.
            SheetAction(
                if (track.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (track.liked) "Remover das curtidas" else "Curtir",
            ) { ui.toggleLike(track); close() }
            SheetAction(Icons.AutoMirrored.Rounded.PlaylistAdd, "Adicionar à playlist") {
                close()
                ui.pickPlaylistFor = track
            }
            SheetAction(Icons.AutoMirrored.Rounded.QueueMusic, "Adicionar à fila") {
                ui.holder.addToQueue(track)
                ui.toast("Adicionada à fila")
                close()
            }
            SheetAction(Icons.Rounded.SkipNext, "Tocar a seguir") {
                ui.holder.playNext(track)
                ui.toast("Toca a seguir")
                close()
            }
            if (track.artist.isNotBlank()) {
                SheetAction(Icons.Rounded.Person, "Ver artista") {
                    close()
                    ui.open(Dest.ArtistDest(track.artist))
                }
            }
            SheetAction(Icons.Rounded.Explore, "Descobrir parecidas") {
                close()
                ui.discoverFor = track
            }
            SheetAction(Icons.Rounded.Edit, "Editar informações") {
                close()
                ui.editing = track
            }
            menu.playlistId?.let { playlistId ->
                SheetAction(Icons.Rounded.RemoveCircleOutline, "Remover desta playlist") {
                    ui.removeFromPlaylist(playlistId, track)
                    close()
                }
            }
            SheetAction(Icons.Rounded.DeleteOutline, "Excluir do aparelho", color = Danger) { confirmDelete = true }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir do aparelho?") },
            text = { Text("\"${track.title}\" é apagada do aparelho e sai das playlists. Para ouvir de novo, é preciso baixar outra vez.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    close()
                    ui.deleteTrack(track)
                }) { Text("Excluir", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistPickerSheet(ui: Ui, track: Track, playlists: List<PlaylistInfo>) {
    val close = { ui.pickPlaylistFor = null }
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface1,
    ) {
        LazyColumn(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
            item {
                Text(
                    "Adicionar à playlist",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
                )
                CollectionRow("Nova playlist", "Criar e adicionar esta música", onClick = {
                    close()
                    ui.newPlaylistTrack = track
                    ui.creatingPlaylist = true
                }) {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(6.dp)).background(Surface2), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                    }
                }
            }
            items(playlists, key = { it.playlist.id }) { info ->
                CollectionRow(info.playlist.name, countLabel(info.trackCount), onClick = {
                    ui.addToPlaylist(info.playlist.id, track, info.playlist.name)
                    close()
                }) {
                    Cover(info.coverPath, Modifier.size(56.dp))
                }
            }
        }
    }
}

@Composable
fun NewPlaylistDialog(ui: Ui) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val preselected = ui.newPlaylistTrack
    var selectedIds by remember {
        mutableStateOf(if (preselected != null) setOf(preselected.id) else emptySet())
    }
    val tracks by ui.app.db.tracks().observeAll().collectAsState(initial = emptyList())
    val dismiss = {
        ui.creatingPlaylist = false
        ui.newPlaylistTrack = null
    }
    BackHandler { dismiss() }

    Box(Modifier.fillMaxSize().background(Bg).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            // Barra do topo: Cancelar / título / Salvar.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Cancelar",
                    fontSize = 15.sp,
                    modifier = Modifier.clickable(onClick = dismiss).padding(vertical = 8.dp, horizontal = 4.dp),
                )
                Text("Nova playlist", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Text(
                    "Salvar",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (name.isNotBlank()) Accent else Muted,
                    modifier = Modifier
                        .clickable(enabled = name.isNotBlank()) {
                            ui.createPlaylistWithTracks(name.trim(), description.trim(), selectedIds.toList())
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(160.dp).clip(RoundedCornerShape(8.dp)).background(Surface2),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Muted, modifier = Modifier.size(32.dp))
                }
                Text("Escolher capa", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Accent, modifier = Modifier.padding(top = 12.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text("Nome", fontSize = 12.sp, color = Muted)
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A1A20))
                    .border(1.dp, if (name.isNotEmpty()) Accent else Color(0xFF2A2A33), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 14.sp, color = Color.White),
                    cursorBrush = SolidColor(Accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("Descrição", fontSize = 12.sp, color = Muted)
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A1A20))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                BasicTextField(
                    value = description,
                    onValueChange = { description = it },
                    textStyle = TextStyle(fontSize = 14.sp, color = Color.White),
                    cursorBrush = SolidColor(Accent),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (description.isEmpty()) {
                    Text("Opcional", fontSize = 14.sp, color = Muted)
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Adicionar músicas", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    if (selectedIds.isEmpty()) "Nenhuma" else "${selectedIds.size} selecionadas",
                    fontSize = 13.sp,
                    color = Accent,
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.weight(1f)) {
                items(tracks, key = { it.id }) { track ->
                    val checked = track.id in selectedIds
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            selectedIds = if (checked) selectedIds - track.id else selectedIds + track.id
                        }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Cover(track.coverPath, Modifier.size(40.dp), corner = 4.dp)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(track.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, fontSize = 12.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (checked) {
                            Box(Modifier.size(24.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        } else {
                            Box(Modifier.size(22.dp).clip(CircleShape).border(1.dp, Color(0xFF5A5A66), CircleShape))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditTrackDialog(ui: Ui, track: Track) {
    var title by remember(track) { mutableStateOf(track.title) }
    var artist by remember(track) { mutableStateOf(track.artist) }
    var genre by remember(track) { mutableStateOf(track.genre) }
    AlertDialog(
        onDismissRequest = { ui.editing = null },
        title = { Text("Editar informações") },
        text = {
            Column {
                OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(artist, { artist = it }, label = { Text("Artista") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(genre, { genre = it }, label = { Text("Gênero") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                onClick = { ui.saveEdit(track, title.trim(), artist.trim(), genre.trim()) },
                enabled = title.isNotBlank(),
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = { ui.editing = null }) { Text("Cancelar") } },
    )
}

/** Descobrir parecidas: o YouTube não tem mais a API de "relacionados",
 *  então as indicações vêm da busca: o artista e o gênero da faixa. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverSheet(ui: Ui, track: Track) {
    var loading by remember(track) { mutableStateOf(true) }
    var results by remember(track) { mutableStateOf<List<Candidate>>(emptyList()) }

    LaunchedEffect(track) {
        val mainArtist = track.artist.substringBefore(',').trim()
        val artistKey = Genres.normalize(mainArtist)

        // Filtro de "é música de verdade": fora mixes, compilações e lives longas.
        val blocked = listOf("mix", "compilation", "compilacao", "album", "medley", "set ", "playlist", "top 100", "top 50", "1 hora", "horas de", "hours", "megamix")
        fun isSong(c: Candidate): Boolean {
            val t = Genres.normalize(c.title)
            val ch = Genres.normalize(c.channel)
            if (blocked.any { t.contains(it) || ch.contains(it) }) return false
            if (c.durationSec > 600) return false // mais de 10 min = mix/compilation
            if (c.durationSec in 1..45) return false // teaser/trailer
            return true
        }

        // 1) Do mesmo artista: só o que carrega o nome dele no título ou canal.
        val sameArtist = if (artistKey.isNotBlank()) {
            runCatching { PlaylistImport.search(WantedTrack("", mainArtist, 0), count = 16) }
                .getOrDefault(emptyList())
                .filter { isSong(it) && (Genres.normalize(it.title).contains(artistKey) || Genres.normalize(it.channel).contains(artistKey)) }
                .filter { it.videoId != track.videoId }
                .distinctBy { Genres.normalize(it.title) }
                .take(6)
        } else emptyList()

        // 2) Do gênero da faixa, sem repetir o que já veio.
        val byGenre = if (track.genre.isNotBlank()) {
            runCatching { PlaylistImport.search(WantedTrack("mais tocadas", track.genre, 0), count = 16) }
                .getOrDefault(emptyList())
                .filter { isSong(it) }
                .filter { c -> sameArtist.none { it.videoId == c.videoId } }
                .filter { it.videoId != track.videoId }
                .distinctBy { Genres.normalize(it.title) }
                .take(6)
        } else emptyList()

        results = sameArtist + byGenre
        loading = false
    }

    ModalBottomSheet(
        onDismissRequest = { ui.discoverFor = null },
        // Abre só até a metade; o conteúdo rola se o usuário puxar para cima.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = Surface1,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        val selected = remember(track) { mutableStateListOf<String>() }
        Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Parecidas com ${track.title.take(24)}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (selected.isNotEmpty()) {
                    Text("${selected.size} selecionadas", fontSize = 13.sp, color = Accent)
                }
            }
            Text("Toque para marcar; baixe uma a uma ou todas de uma vez", fontSize = 12.sp, color = Muted, modifier = Modifier.padding(start = 20.dp, bottom = 8.dp))
            if (loading) {
                Row(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = Accent)
                }
            } else if (results.isEmpty()) {
                Text("Nada encontrado agora.", fontSize = 14.sp, color = Muted, modifier = Modifier.padding(20.dp))
            } else {
                if (selected.isNotEmpty()) {
                    Button(
                        onClick = {
                            val picks = results.filter { it.videoId in selected }
                            picks.forEach { candidate ->
                                val artist = candidate.channel.removeSuffix(" - Topic")
                                ui.app.downloads.start(
                                    Pending(
                                        url = "https://www.youtube.com/watch?v=${candidate.videoId}",
                                        videoId = candidate.videoId,
                                        sourceTitle = candidate.title,
                                        title = candidate.title.substringAfter(" - ", candidate.title),
                                        artist = artist,
                                        genre = Genres.guess(listOf(candidate.title, artist)) ?: track.genre,
                                        durationSec = candidate.durationSec,
                                        thumbnailUrl = "https://i.ytimg.com/vi/${candidate.videoId}/mqdefault.jpg",
                                    ),
                                    rememberGenre = false,
                                )
                            }
                            ui.toast("${picks.size} na fila de download")
                            ui.discoverFor = null
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(48.dp),
                    ) {
                        Text("Baixar ${selected.size}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                LazyColumn {
                    items(results.size) { index ->
                        val candidate = results[index]
                        val checked = candidate.videoId in selected
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                if (checked) selected.remove(candidate.videoId) else selected.add(candidate.videoId)
                            }.padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsyncImage(
                                model = "https://i.ytimg.com/vi/${candidate.videoId}/mqdefault.jpg",
                                contentDescription = null,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)).background(Surface2),
                            )
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(candidate.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOf(candidate.channel, formatTime(candidate.durationSec.toLong())).filter { it.isNotBlank() }.joinToString(" • "),
                                    fontSize = 12.sp,
                                    color = Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = {
                                val artist = candidate.channel.removeSuffix(" - Topic")
                                ui.app.downloads.start(
                                    Pending(
                                        url = "https://www.youtube.com/watch?v=${candidate.videoId}",
                                        videoId = candidate.videoId,
                                        sourceTitle = candidate.title,
                                        title = candidate.title.substringAfter(" - ", candidate.title),
                                        artist = artist,
                                        genre = Genres.guess(listOf(candidate.title, artist)) ?: track.genre,
                                        durationSec = candidate.durationSec,
                                        thumbnailUrl = "https://i.ytimg.com/vi/${candidate.videoId}/mqdefault.jpg",
                                    ),
                                    rememberGenre = false,
                                )
                                ui.toast("Na fila de download")
                            }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Download, contentDescription = "Baixar", tint = Accent, modifier = Modifier.size(18.dp))
                            }
                            Box(Modifier.padding(start = 4.dp)) {
                                if (checked) {
                                    Box(Modifier.size(24.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                } else {
                                    Box(Modifier.size(22.dp).clip(CircleShape).border(1.dp, Color(0xFF5A5A66), CircleShape))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Fila como no Spotify: folha pela metade sobre o player, com as próximas faixas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(ui: Ui) {
    val holder = ui.holder
    val upcoming = holder.queue.size - holder.currentIndex - 1
    ModalBottomSheet(
        onDismissRequest = { ui.showQueue = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = Surface1,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Fila", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (upcoming > 0) {
                        Text("$upcoming a seguir", fontSize = 12.sp, color = Muted)
                    }
                }
                if (upcoming > 0) {
                    Text(
                        "Limpar",
                        fontSize = 13.sp,
                        color = Accent,
                        modifier = Modifier.clickable { holder.clearUpcoming() }.padding(8.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Tocando agora", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 20.dp))
            Spacer(Modifier.height(8.dp))
            holder.queue.getOrNull(holder.currentIndex)?.let { current ->
                Row(Modifier.fillMaxWidth().clickable { ui.showQueue = false }.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(current.coverPath, Modifier.size(44.dp), corner = 4.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(current.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(current.artist, fontSize = 12.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.Pause, contentDescription = "Tocando", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            if (upcoming > 0) {
                Spacer(Modifier.height(12.dp))
                Text("A seguir", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 20.dp))
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    itemsIndexed(holder.queue.drop(holder.currentIndex + 1)) { _, item ->
                        val index = holder.queue.indexOf(item)
                        Row(
                            Modifier.fillMaxWidth().clickable { holder.playAt(index) }.padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Cover(item.coverPath, Modifier.size(44.dp), corner = 4.dp)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.artist, fontSize = 12.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { holder.removeAt(index) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Tirar da fila", tint = Muted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            // Controles ficam no rodapé da folha: o player fica por baixo, mas controlável aqui.
            val fraction = if (holder.durationMs > 0) holder.positionMs.toFloat() / holder.durationMs else 0f
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(Color(0x1FFFFFFF))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(3.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(Accent)
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { holder.previous() }) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", tint = Color.White)
                }
                Spacer(Modifier.width(28.dp))
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Accent)
                        .clickable { holder.togglePlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (holder.isPlaying) "Pausar" else "Tocar",
                        tint = Bg,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(28.dp))
                IconButton(onClick = { holder.next() }) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Próxima", tint = Color.White)
                }
            }
        }
    }
}
