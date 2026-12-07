package com.afn.sound.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.afn.sound.App
import com.afn.sound.data.Genres
import com.afn.sound.data.PlaylistInfo
import com.afn.sound.data.Prefs
import com.afn.sound.data.Track
import com.afn.sound.download.Candidate
import com.afn.sound.download.PlaylistImport
import com.afn.sound.download.DownloadJob
import com.afn.sound.download.Downloader
import com.afn.sound.download.Pending
import com.afn.sound.download.TopSongs
import com.afn.sound.download.WantedTrack
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadScreen(ui: Ui, sharedUrl: MutableState<String?>, tracks: List<Track>, playlists: List<PlaylistInfo>) {
    val app = ui.app
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val jobs by app.downloads.jobs.collectAsState()
    val ready by app.extractorReady.collectAsState()

    var url by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var updatingExtractor by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Pending?>(null) }
    // Resultados quando o texto digitado não é link: busca do nome da música no YouTube.
    var searchingName by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<Candidate>?>(null) }

    val fetch: () -> Unit = {
        if (url.isNotBlank() && !loading) {
            loading = true
            error = null
            scope.launch {
                try {
                    when {
                        PlaylistImport.isSpotifyLink(url) -> {
                            ui.startImport(PlaylistImport.fromSpotify(url))
                            url = ""
                        }
                        PlaylistImport.isTextList(url) -> {
                            ui.startImport(PlaylistImport.fromText(url))
                            url = ""
                        }
                        url.contains("spotify.com/") -> error("Do Spotify, só links de playlist são aceitos.")
                        // Sem http: é o nome de uma música — busca no YouTube e mostra para escolher.
                        !url.trim().startsWith("http") -> {
                            searchingName = true
                            val found = PlaylistImport.search(WantedTrack(url.trim(), "", 0))
                            if (found.isEmpty()) ui.toast("Nada encontrado para \"${url.trim()}\"")
                            searchResults = found
                            searchingName = false
                        }
                        else -> pending = app.downloads.fetchInfo(url)
                    }
                } catch (e: Exception) {
                    error = Downloader.shortError(e)
                    searchingName = false
                }
                loading = false
            }
        }
    }

    // Link vindo do "Compartilhar" de outro app: preenche o campo e já lê os dados.
    LaunchedEffect(sharedUrl.value, ready) {
        val shared = sharedUrl.value
        if (shared != null && ready == true) {
            url = shared
            sharedUrl.value = null
            fetch()
        } else if (shared != null) {
            url = shared
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenTitle("Baixar")
            Text(
                "Cole um link e o áudio fica salvo no aparelho.",
                fontSize = 13.sp,
                color = Muted,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(18.dp))
            // Campo do design: fundo #1A1A20, borda laranja, raio 12, 52 de altura.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (error != null) Color(0xFF1A1214) else Surface1)
                    .border(1.dp, if (error != null) Danger else Accent, RoundedCornerShape(12.dp))
                    .padding(start = 16.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    BasicTextField(
                        value = url,
                        onValueChange = { url = it; error = null },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = Color.White),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(Accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (url.isEmpty()) {
                        Text("https://…", fontSize = 14.sp, color = Muted)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Surface2)
                        .clickable(enabled = ready == true) {
                            clipboard.getText()?.text?.let {
                                url = it.trim()
                                error = null
                                // Lista de várias linhas não cabe no campo: segue direto para a importação.
                                if (PlaylistImport.isTextList(url) && ready == true) fetch()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("Colar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Accent)
                }
            }
            Spacer(Modifier.height(16.dp))
            // Chips de formato (o "Playlist inteira" do design ainda não existe no app).
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("m4a" to "M4A", "opus" to "Opus", "mp3" to "MP3").forEach { (value, label) ->
                    AfnChip(label, selected = Prefs.format == value) {
                        Prefs.format = value
                        Prefs.save()
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = fetch,
                enabled = ready == true && url.isNotBlank() && !loading,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(52.dp),
            ) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Bg)
                } else {
                    Text(
                        when {
                            ready == null -> "Preparando o extrator…"
                            ready == false -> "Extrator indisponível"
                            PlaylistImport.isSpotifyLink(url) -> "Ler playlist"
                            !url.trim().startsWith("http") -> "Buscar"
                            else -> "Baixar áudio"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
            }
            error?.let { message ->
                Column(
                    Modifier
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x1FE5484D))
                        .border(1.dp, Color(0x66E5484D), RoundedCornerShape(12.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Danger), contentAlignment = Alignment.Center) {
                            Text("!", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Text("Não foi possível baixar", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "O vídeo pode estar indisponível, ou o extrator precisa ser atualizado.",
                        fontSize = 13.sp,
                        color = Muted,
                    )
                    Text(message, fontSize = 11.sp, color = Muted, modifier = Modifier.padding(top = 4.dp))
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = fetch,
                            enabled = ready == true && !loading,
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            modifier = Modifier.height(40.dp),
                        ) {
                            Text("Tentar de novo", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                updatingExtractor = true
                                scope.launch {
                                    withContext(kotlinx.coroutines.Dispatchers.IO) { app.updateExtractor() }
                                    updatingExtractor = false
                                }
                            },
                            enabled = !updatingExtractor,
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            modifier = Modifier.height(40.dp),
                        ) {
                            Text("Atualizar extrator", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            if (jobs.isNotEmpty()) {
                Text("Na fila", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 8.dp))
            }
        }
        items(jobs, key = { it.id }) { job ->
            JobCard(job, onRetry = { app.downloads.retry(job) }, onDismiss = { app.downloads.dismiss(job) })
        }
        if (jobs.isEmpty()) {
            item {
                // Concluídas (design): as últimas faixas baixadas, com o visto laranja.
                Text("Concluídas", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 8.dp))
                tracks.take(3).forEach { track ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Cover(track.coverPath, Modifier.size(48.dp), corner = 6.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(track.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOf(track.artist, formatTime(track.durationSec.toLong()), formatSize(track.sizeBytes))
                                    .filter { it.isNotBlank() }.joinToString(" • "),
                                fontSize = 12.sp,
                                color = Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Icons.Rounded.Check, contentDescription = "Concluído", tint = Accent, modifier = Modifier.size(16.dp))
                    }
                }
            }
            item {
                // Sugestão do usuário: "Top músicas" quando a fila está vazia; toque = busca e baixa.
                TopSongsSection(ui, app)
            }
        }
    }

    pending?.let { current ->
        ConfirmSheet(
            pending = current,
            playlists = playlists,
            onDismiss = { pending = null },
            onConfirm = { edited, remember, playlistId ->
                app.scope.launch {
                    val pos = if (playlistId != null) app.db.tracks().lastPosition(playlistId) + 1 else 0
                    app.downloads.start(edited.copy(playlistId = playlistId, playlistPos = pos), remember)
                }
                pending = null
                url = ""
            },
        )
    }

    // Escolha do resultado quando buscou pelo nome da música.
    searchResults?.let { results ->
        ModalBottomSheet(
            onDismissRequest = { searchResults = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Surface1,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
                Text(
                    "Resultados para \"${url.trim().take(40)}\"",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 12.dp),
                )
                LazyColumn {
                    items(results.size) { index ->
                        val candidate = results[index]
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                pending = Pending(
                                    url = "https://www.youtube.com/watch?v=${candidate.videoId}",
                                    videoId = candidate.videoId,
                                    sourceTitle = candidate.title,
                                    title = candidate.title.substringAfter(" - ", candidate.title),
                                    artist = candidate.channel.removeSuffix(" - Topic"),
                                    genre = Genres.guess(listOf(candidate.title)) ?: "",
                                    durationSec = candidate.durationSec,
                                    thumbnailUrl = "https://i.ytimg.com/vi/${candidate.videoId}/mqdefault.jpg",
                                )
                                searchResults = null
                                url = ""
                            }.padding(horizontal = 20.dp, vertical = 8.dp),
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
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopSongsSection(ui: Ui, app: App) {
    val scope = rememberCoroutineScope()
    val searching = remember { mutableStateMapOf<String, Boolean>() }

    Column {
        Text("Top músicas", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 2.dp))
        Text(
            "Toque para buscar no YouTube e baixar",
            fontSize = 12.sp,
            color = Muted,
            modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
        )
        TopSongs.list.forEachIndexed { index, (artist, title) ->
            val key = "$artist - $title"
            val busy = searching[key] == true
            Row(
                Modifier.fillMaxWidth().clickable(enabled = !busy) {
                    searching[key] = true
                    scope.launch {
                        try {
                            val best = PlaylistImport.search(WantedTrack(title, artist, 0)).firstOrNull()
                            if (best == null) {
                                ui.toast("Nada encontrado para \"$title\"")
                            } else {
                                app.downloads.start(
                                    Pending(
                                        url = "https://www.youtube.com/watch?v=${best.videoId}",
                                        videoId = best.videoId,
                                        sourceTitle = best.title,
                                        title = title,
                                        artist = artist,
                                        genre = Genres.guess(listOf(best.title, artist)) ?: "",
                                        durationSec = best.durationSec,
                                        thumbnailUrl = "https://i.ytimg.com/vi/${best.videoId}/mqdefault.jpg",
                                    ),
                                    rememberGenre = false,
                                )
                                ui.toast("$title na fila de download")
                            }
                        } catch (e: Exception) {
                            ui.toast(Downloader.shortError(e))
                        }
                        searching.remove(key)
                    }
                }.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${index + 1}", fontSize = 13.sp, color = Muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.size(width = 24.dp, height = 20.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artist, fontSize = 12.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (busy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Accent)
                } else {
                    Icon(Icons.Rounded.Download, contentDescription = "Baixar", tint = Accent, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun JobCard(job: DownloadJob, onRetry: () -> Unit, onDismiss: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface1)
            .clickable(enabled = job.failed) { onRetry() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = job.pending.thumbnailUrl,
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)).background(Surface2),
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                job.pending.title.ifBlank { "Link sem título" },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (job.failed) "Falhou • toque para tentar de novo" else job.status,
                fontSize = 12.sp,
                color = if (job.failed) Danger else Muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!job.failed) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { job.progress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = Accent,
                    trackColor = Color(0x1FFFFFFF),
                    drawStopIndicator = {},
                )
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Remover da fila", tint = Muted, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfirmSheet(
    pending: Pending,
    playlists: List<PlaylistInfo>,
    onDismiss: () -> Unit,
    onConfirm: (Pending, Boolean, Long?) -> Unit,
) {
    var title by remember(pending) { mutableStateOf(pending.title) }
    var artist by remember(pending) { mutableStateOf(pending.artist) }
    var genre by remember(pending) { mutableStateOf(pending.genre) }
    var rememberGenre by remember(pending) { mutableStateOf(true) }
    var pickingPlaylist by remember { mutableStateOf(false) }
    var playlistId by remember { mutableStateOf<Long?>(null) }
    val playlistName = playlists.firstOrNull { it.playlist.id == playlistId }?.playlist?.name
    // O gênero sugerido aparece primeiro na lista de opções.
    val options = remember(pending) { (listOf(pending.genre) + Genres.names).filter { it.isNotBlank() }.distinct() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface1,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding()) {
            Text("Confirmar dados", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            Row {
                AsyncImage(
                    model = pending.thumbnailUrl,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.size(96.dp).clip(RoundedCornerShape(8.dp)).background(Surface2),
                )
                Column(Modifier.padding(start = 16.dp)) {
                    Text("DO VÍDEO", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Muted, letterSpacing = 1.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(pending.sourceTitle, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text("${formatTime(pending.durationSec.toLong())} • ${Prefs.format.uppercase()}", fontSize = 12.sp, color = Muted)
                }
            }
            Spacer(Modifier.height(16.dp))
            DesignField("Título", title) { title = it }
            Spacer(Modifier.height(14.dp))
            DesignField("Artista", artist) { artist = it }
            Spacer(Modifier.height(14.dp))
            DesignField("Gênero", genre) { genre = it }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(options) { option ->
                    AfnChip(option, selected = genre.equals(option, ignoreCase = true)) { genre = option }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Adicionar à playlist", fontSize = 12.sp, color = Muted)
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Surface2)
                    .clickable { pickingPlaylist = true }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(playlistName ?: "Nenhuma", fontSize = 14.sp, color = if (playlistName == null) Muted else Color.White)
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Lembrar gênero deste artista", fontSize = 14.sp, modifier = Modifier.weight(1f))
                AfnSwitch(checked = rememberGenre, onCheckedChange = { rememberGenre = it })
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    onConfirm(
                        pending.copy(
                            title = title.trim().ifEmpty { pending.sourceTitle },
                            artist = artist.trim(),
                            genre = genre.trim(),
                        ),
                        rememberGenre,
                        playlistId,
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("Baixar áudio", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)) {
                Text("Cancelar", fontSize = 15.sp, color = Color.White)
            }
        }
    }

    if (pickingPlaylist) {
        ModalBottomSheet(
            onDismissRequest = { pickingPlaylist = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Surface1,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            LazyColumn(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
                item {
                    Text(
                        "Adicionar à playlist",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
                    )
                    CollectionRow("Nenhuma", "Salvar só na biblioteca", onClick = {
                        playlistId = null
                        pickingPlaylist = false
                    }) {
                        Box(Modifier.size(56.dp).clip(RoundedCornerShape(6.dp)).background(Surface2), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White)
                        }
                    }
                }
                items(playlists, key = { it.playlist.id }) { info ->
                    CollectionRow(info.playlist.name, countLabel(info.trackCount), onClick = {
                        playlistId = info.playlist.id
                        pickingPlaylist = false
                    }) {
                        Cover(info.coverPath, Modifier.size(56.dp))
                    }
                }
            }
        }
    }
}

/** Campo do design: rótulo 12 acima, caixa 48 com fundo #25252D e raio 10. */
@Composable
private fun DesignField(label: String, value: String, onChange: (String) -> Unit) {
    Column {
        Text(label, fontSize = 12.sp, color = Muted)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Surface2)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = Color.White),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Accent),
                modifier = Modifier.fillMaxWidth(),
            )
            if (value.isEmpty()) {
                Text("Obrigatório", fontSize = 14.sp, color = Muted)
            }
        }
    }
}

