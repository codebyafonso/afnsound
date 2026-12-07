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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afn.sound.data.Genres
import com.afn.sound.data.PlaylistInfo
import com.afn.sound.data.Track

/**
 * Tela de busca (08 Busca): campo com lupa e limpar, chips de filtro,
 * resultados mistos e buscas recentes.
 */
@Composable
fun SearchScreen(ui: Ui, tracks: List<Track>, playlists: List<PlaylistInfo>) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) }
    val history = ui.searchHistory
    val needle = Genres.normalize(query.trim())

    // Guarda a busca na lista de recentes (até 8 termos).
    LaunchedEffect(needle) {
        if (needle.isNotEmpty() && history.firstOrNull() != query.trim()) {
            history.add(0, query.trim())
            while (history.size > 8) history.removeAt(history.lastIndex)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .padding(start = 20.dp, end = 20.dp, top = 20.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Surface1),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                Box(Modifier.weight(1f).padding(start = 10.dp)) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 14.sp, color = Color.White),
                        cursorBrush = SolidColor(Accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (query.isEmpty()) {
                        Text("Buscar", fontSize = 14.sp, color = Muted)
                    }
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Limpar", tint = Muted, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        Row(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Tudo", "Músicas", "Artistas", "Playlists").forEachIndexed { index, label ->
                AfnChip(label, selected = filter == index) { filter = index }
            }
        }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 28.dp, bottom = 16.dp)) {
            if (needle.isEmpty()) {
                if (history.isNotEmpty()) {
                    item {
                        Text("Buscas recentes", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, bottom = 12.dp))
                    }
                    items(history, key = { it }) { term ->
                        Row(
                            Modifier.fillMaxWidth().clickable { query = term }.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(term, fontSize = 14.sp, color = Muted, modifier = Modifier.weight(1f))
                            IconButton(onClick = { history.remove(term) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remover", tint = Muted, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                return@LazyColumn
            }

            val artistMatches = if (filter == 0 || filter == 2) artistsOf(tracks).filter { Genres.normalize(it.first).contains(needle) } else emptyList()
            val playlistMatches = if (filter == 0 || filter == 3) playlists.filter {
                Genres.normalize(it.playlist.name).contains(needle)
            } else emptyList()
            val trackMatches = if (filter == 0 || filter == 1) tracks.filter {
                Genres.normalize("${it.title} ${it.artist} ${it.genre}").contains(needle)
            } else emptyList()

            if (trackMatches.isEmpty() && artistMatches.isEmpty() && playlistMatches.isEmpty()) {
                item {
                    Text(
                        "Nada encontrado para \"${query.trim()}\"",
                        fontSize = 14.sp,
                        color = Muted,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }

            items(trackMatches, key = { "t${it.id}" }) { track ->
                val index = trackMatches.indexOf(track)
                Row(
                    Modifier.fillMaxWidth().clickable { ui.holder.play(trackMatches, index) }.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Cover(track.coverPath, Modifier.size(48.dp), corner = 4.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(track.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Música • ${track.artist}", fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            items(artistMatches, key = { "a${it.first}" }) { (name, list) ->
                Row(
                    Modifier.fillMaxWidth().clickable { ui.open(Dest.ArtistDest(name)) }.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Cover(list.first().coverPath, Modifier.size(48.dp), corner = 24.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Artista • ${countLabel(list.size)}", fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            items(playlistMatches, key = { "p${it.playlist.id}" }) { info ->
                Row(
                    Modifier.fillMaxWidth().clickable { ui.open(Dest.PlaylistDest(info.playlist.id)) }.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Cover(info.coverPath, Modifier.size(48.dp), corner = 4.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(info.playlist.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Playlist • ${countLabel(info.trackCount)}", fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
