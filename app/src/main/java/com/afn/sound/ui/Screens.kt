package com.afn.sound.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afn.sound.data.Genres
import com.afn.sound.data.PlaylistInfo
import com.afn.sound.data.Track
import java.util.Calendar

@Composable
fun ScreenTitle(text: String) {
    Text(text, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp))
}

@Composable
fun SectionTitle(text: String, top: Dp = 28.dp) {
    Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = top, bottom = 12.dp))
}

fun countLabel(count: Int): String = if (count == 1) "1 música" else "$count músicas"

@Composable
fun EmptyLibrary(onGoDownload: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(96.dp).clip(CircleShape).background(Surface1), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = Accent, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text("Sua biblioteca está vazia", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Cole um link na aba Baixar e a música aparece aqui, pronta para ouvir sem internet.",
            fontSize = 14.sp,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onGoDownload) {
            Text("Baixar primeira música", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TrackRow(track: Track, playing: Boolean, onClick: () -> Unit, onMore: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(track.coverPath, Modifier.size(48.dp), corner = 4.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                track.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (playing) Accent else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val details = listOf(track.artist, track.genre, formatTime(track.durationSec.toLong())).filter { it.isNotBlank() }
            Text(details.joinToString(" • "), fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (track.liked) {
            Icon(Icons.Rounded.Favorite, contentDescription = "Curtida", tint = Accent, modifier = Modifier.size(16.dp))
        }
        if (onMore != null) {
            IconButton(onClick = onMore) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Opções", tint = Muted)
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
    }
}

/** Quadrado laranja com degradê e coração, a "capa" das músicas curtidas. */
@Composable
fun LikedCover(modifier: Modifier, corner: Dp = 6.dp) {
    Box(
        modifier.clip(RoundedCornerShape(corner)).background(Brush.linearGradient(listOf(Accent, Color(0xFFB23A12)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White)
    }
}

/** Linha de coleção: capa, nome e uma linha de detalhe. */
@Composable
fun CollectionRow(title: String, detail: String, onClick: () -> Unit, cover: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cover()
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Artistas da biblioteca, do que tem mais faixas para o que tem menos. */
fun artistsOf(tracks: List<Track>): List<Pair<String, List<Track>>> =
    tracks.filter { it.artist.isNotBlank() }.groupBy { it.artist }.toList().sortedByDescending { it.second.size }

@Composable
fun HomeScreen(ui: Ui, tracks: List<Track>, playlists: List<PlaylistInfo>) {
    if (tracks.isEmpty()) {
        EmptyLibrary(onGoDownload = { ui.goTab(1) })
        return
    }
    val holder = ui.holder
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Bom dia"
            in 12..17 -> "Boa tarde"
            else -> "Boa noite"
        }
    }
    // Filtro do topo: Tudo, Músicas, Playlists e Artistas (chips do design).
    var chip by rememberSaveable { mutableIntStateOf(0) }
    val artists = artistsOf(tracks)

    Box(Modifier.fillMaxSize()) {
        // Brilho laranja do topo (0,0 → 412x260), atrás do conteúdo.
        Box(
            Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(Brush.verticalGradient(listOf(Color(0x40FF6B35), Color(0x000E0E11))))
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(greeting, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    // Avatar circular laranja com a inicial (36 no design).
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                        Text("A", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Bg)
                    }
                }
            }
            item {
                // Chips rolam na horizontal em telas mais estreitas que o design.
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 9.dp, bottom = 24.dp),
                ) {
                    items(listOf("Tudo", "Músicas", "Playlists", "Artistas")) { label ->
                        val index = listOf("Tudo", "Músicas", "Playlists", "Artistas").indexOf(label)
                        AfnChip(label, selected = chip == index) { chip = index }
                    }
                }
            }
            if (chip == 0 || chip == 1) {
                if (chip == 0) item {
                    // Atalhos: curtidas e as playlists mais recentes, em duas colunas.
                    val shortcuts: List<Triple<String, String?, () -> Unit>> =
                        listOf(Triple("Curtidas", null) { ui.open(Dest.Liked) }) +
                            playlists.take(5).map { info ->
                                Triple(info.playlist.name, info.coverPath) { ui.open(Dest.PlaylistDest(info.playlist.id)) }
                            }
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shortcuts.chunked(2).forEachIndexed { rowIndex, pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEachIndexed { column, (name, cover, action) ->
                                    Row(
                                        Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(8.dp)).background(Surface2).clickable(onClick = action),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (rowIndex == 0 && column == 0) LikedCover(Modifier.size(56.dp), corner = 0.dp)
                                        else Cover(cover, Modifier.size(56.dp), corner = 0.dp)
                                        Text(
                                            name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                item {
                    SectionTitle("Baixadas recentemente")
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(tracks.take(10), key = { _, t -> t.id }) { index, track ->
                            Column(Modifier.width(140.dp).clickable { holder.play(tracks, index) }) {
                                Cover(track.coverPath, Modifier.size(140.dp), corner = 8.dp)
                                Spacer(Modifier.height(8.dp))
                                Text(track.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, fontSize = 12.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            if ((chip == 0 || chip == 2) && playlists.isNotEmpty()) {
                item {
                    SectionTitle("Suas playlists")
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(playlists, key = { it.playlist.id }) { info ->
                            Column(Modifier.width(140.dp).clickable { ui.open(Dest.PlaylistDest(info.playlist.id)) }) {
                                Cover(info.coverPath, Modifier.size(140.dp), corner = 8.dp)
                                Spacer(Modifier.height(8.dp))
                                Text(info.playlist.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Playlist • ${countLabel(info.trackCount)}", fontSize = 12.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            if (chip == 3) {
                if (artists.isEmpty()) {
                    item {
                        Text(
                            "Os artistas aparecem aqui depois do primeiro download.",
                            fontSize = 14.sp,
                            color = Muted,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                } else {
                    itemsIndexed(artists, key = { _, it -> it.first }) { _, (name, list) ->
                        CollectionRow(name, "Artista • ${countLabel(list.size)}", onClick = { ui.open(Dest.ArtistDest(name)) }) {
                            Cover(list.first().coverPath, Modifier.size(56.dp), corner = 28.dp)
                        }
                    }
                }
            }
            if (chip == 0 || chip == 1) {
                item { SectionTitle("Todas as músicas") }
                itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    TrackRow(
                        track,
                        playing = holder.currentId == track.id.toString(),
                        onClick = { holder.play(tracks, index) },
                        onMore = { ui.menu = TrackMenu(track) },
                    )
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(ui: Ui, tracks: List<Track>, playlists: List<PlaylistInfo>) {
    val holder = ui.holder
    // Chips do design: Playlists, Artistas, Álbuns e Baixadas; Playlists é o padrão.
    var section by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val needle = Genres.normalize(query.trim())
    val shown = if (needle.isEmpty()) tracks else tracks.filter {
        Genres.normalize("${it.title} ${it.artist} ${it.genre}").contains(needle)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                Text("A", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Bg)
            }
            Text("Sua biblioteca", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 12.dp))
            IconButton(onClick = { ui.open(Dest.Search) }) {
                Icon(Icons.Rounded.Search, contentDescription = "Buscar", tint = Color.White)
            }
            IconButton(onClick = { ui.creatingPlaylist = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "Nova playlist", tint = Color.White)
            }
        }
        // Chips rolam na horizontal em telas mais estreitas que o design.
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 16.dp),
        ) {
            items(listOf("Playlists", "Artistas", "Álbuns", "Baixadas")) { label ->
                val index = listOf("Playlists", "Artistas", "Álbuns", "Baixadas").indexOf(label)
                AfnChip(label, selected = section == index) { section = index }
            }
        }
        when (section) {
            0 -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    CollectionRow("Curtidas", "Playlist • ${countLabel(tracks.count { it.liked })}", onClick = { ui.open(Dest.Liked) }) {
                        LikedCover(Modifier.size(56.dp))
                    }
                }
                items(playlists, key = { it.playlist.id }) { info ->
                    CollectionRow(
                        info.playlist.name,
                        "Playlist • ${countLabel(info.trackCount)}",
                        onClick = { ui.open(Dest.PlaylistDest(info.playlist.id)) },
                    ) {
                        Cover(info.coverPath, Modifier.size(56.dp))
                    }
                }
            }
            1 -> {
                val artists = artistsOf(tracks)
                if (artists.isEmpty()) {
                    Text(
                        "Os artistas aparecem aqui depois do primeiro download.",
                        fontSize = 14.sp,
                        color = Muted,
                        modifier = Modifier.padding(20.dp),
                    )
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(artists, key = { it.first }) { (name, list) ->
                            CollectionRow(name, "Artista • ${countLabel(list.size)}", onClick = { ui.open(Dest.ArtistDest(name)) }) {
                                Cover(list.first().coverPath, Modifier.size(56.dp), corner = 28.dp)
                            }
                        }
                    }
                }
            }
            2 -> Column(Modifier.fillMaxSize()) {
                // O app baixa faixas avulsas; sem álbuns por enquanto.
                Text(
                    "Sem álbuns por enquanto.",
                    fontSize = 14.sp,
                    color = Muted,
                    modifier = Modifier.padding(20.dp),
                )
            }
            else -> Column(Modifier.fillMaxSize()) {
                if (tracks.isEmpty()) {
                    EmptyLibrary(onGoDownload = { ui.goTab(1) })
                } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar música, artista ou gênero") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp),
                )
                Text(
                    if (needle.isNotEmpty() && shown.isEmpty()) "Nada encontrado para \"${query.trim()}\"" else countLabel(shown.size),
                    fontSize = 13.sp,
                    color = Muted,
                    modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
                )
                LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(shown, key = { _, t -> t.id }) { index, track ->
                        TrackRow(
                            track,
                            playing = holder.currentId == track.id.toString(),
                            onClick = { holder.play(shown, index) },
                            onMore = { ui.menu = TrackMenu(track) },
                        )
                    }
                }
                }
            }
        }
    }
}
