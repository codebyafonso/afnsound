package com.afn.sound.ui

import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.afn.sound.App
import com.afn.sound.data.Genres
import com.afn.sound.data.Playlist
import com.afn.sound.data.Track
import com.afn.sound.data.addToPlaylist
import com.afn.sound.download.Candidate
import com.afn.sound.download.Pending
import com.afn.sound.download.PlaylistImport
import com.afn.sound.download.WantedList
import com.afn.sound.download.WantedTrack
import com.afn.sound.player.PlayerHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File

/** Telas que abrem por cima das abas. */
sealed interface Dest {
    data class PlaylistDest(val id: Long) : Dest
    data class ArtistDest(val name: String) : Dest
    data object Liked : Dest
    data object Equalizer : Dest
    data object Import : Dest
    data object Search : Dest
}

/** Faixa cujo menu de opções está aberto; [playlistId] quando ela foi aberta de dentro de uma playlist. */
data class TrackMenu(val track: Track, val playlistId: Long? = null)

/** Uma linha da importação: a faixa pedida e o que a busca achou para ela. */
class ImportRow(val wanted: WantedTrack) {
    /** null enquanto a busca não terminou. */
    var candidates by mutableStateOf<List<Candidate>?>(null)
    var choice by mutableIntStateOf(0)
    var selected by mutableStateOf(true)
    val chosen: Candidate? get() = candidates?.getOrNull(choice)
}

class ImportSession(val name: String, val rows: List<ImportRow>) {
    var searched by mutableIntStateOf(0)
    var job: Job? = null
}

/** Estado de navegação e ações compartilhadas entre as telas. */
class Ui(val app: App, val holder: PlayerHolder) {
    val stack = mutableStateListOf<Dest>()
    var tab by mutableIntStateOf(0)
    var showPlayer by mutableStateOf(false)
    var showQueue by mutableStateOf(false)

    var menu by mutableStateOf<TrackMenu?>(null)
    var pickPlaylistFor by mutableStateOf<Track?>(null)
    var editing by mutableStateOf<Track?>(null)
    /** Diálogo de nova playlist aberto; [newPlaylistTrack] entra nela ao criar. */
    var creatingPlaylist by mutableStateOf(false)
    var newPlaylistTrack by mutableStateOf<Track?>(null)

    var importSession by mutableStateOf<ImportSession?>(null)

    /** Termos das buscas recentes (tela 08 do design). */
    val searchHistory = mutableStateListOf<String>()

    /** Faixa aberta na tela de descobrir parecidas (busca pelo artista e gênero dela). */
    var discoverFor by mutableStateOf<Track?>(null)

    /** Minutos restantes do temporizador de sono; 0 desligado. */
    var sleepMinutes by mutableStateOf(0)
    /** Diálogo do temporizador de sono aberto. */
    var showSleepTimer by mutableStateOf(false)
    private var sleepJob: Job? = null

    /** Pausa a música daqui a [minutes] minutos. */
    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        sleepMinutes = minutes
        if (minutes > 0) {
            sleepJob = app.scope.launch {
                delay(minutes * 60_000L)
                holder.pause()
                sleepMinutes = 0
            }
            toast("Pausa a música em $minutes min")
        } else {
            toast("Temporizador desligado")
        }
    }

    private val dao get() = app.db.tracks()

    fun open(dest: Dest) {
        showPlayer = false
        stack.add(dest)
    }

    fun back() {
        if (stack.lastOrNull() == Dest.Import && importSession != null) cancelImport()
        else if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }

    fun goTab(index: Int) {
        stack.clear()
        tab = index
    }

    fun toast(text: String) = Toast.makeText(app, text, Toast.LENGTH_SHORT).show()

    fun toggleLike(track: Track) {
        app.scope.launch { dao.setLiked(track.id, !track.liked) }
    }

    fun deleteTrack(track: Track) {
        holder.removeById(track.id.toString())
        app.scope.launch(Dispatchers.IO) {
            File(track.filePath).delete()
            track.coverPath?.let { File(it).delete() }
            dao.unlinkEverywhere(track.id)
            dao.delete(track)
        }
    }

    fun addToPlaylist(playlistId: Long, track: Track, playlistName: String) {
        app.scope.launch { dao.addToPlaylist(playlistId, track.id) }
        toast("Adicionada a $playlistName")
    }

    fun removeFromPlaylist(playlistId: Long, track: Track) {
        app.scope.launch { dao.unlink(playlistId, track.id) }
    }

    fun createPlaylist(name: String, description: String) {
        val track = newPlaylistTrack
        creatingPlaylist = false
        newPlaylistTrack = null
        app.scope.launch {
            val id = dao.insertPlaylist(Playlist(name = name, description = description, createdAt = System.currentTimeMillis()))
            if (track != null) dao.addToPlaylist(id, track.id)
        }
        toast(if (track != null) "Adicionada a $name" else "Playlist criada")
    }

    /** Cria a playlist da tela 12 e adiciona as faixas marcadas. */
    fun createPlaylistWithTracks(name: String, description: String, trackIds: List<Long>) {
        creatingPlaylist = false
        newPlaylistTrack = null
        app.scope.launch {
            val id = dao.insertPlaylist(Playlist(name = name, description = description, createdAt = System.currentTimeMillis()))
            trackIds.forEach { dao.addToPlaylist(id, it) }
            toast("$name criada com ${trackIds.size} ${if (trackIds.size == 1) "música" else "músicas"}")
        }
    }

    fun saveEdit(track: Track, title: String, artist: String, genre: String) {
        editing = null
        app.scope.launch { dao.update(track.copy(title = title, artist = artist, genre = genre)) }
    }

    // Importação de playlist

    fun startImport(list: WantedList) {
        importSession?.job?.cancel()
        val session = ImportSession(list.name, list.tracks.map { ImportRow(it) })
        importSession = session
        open(Dest.Import)
        val slots = Semaphore(2)
        session.job = app.scope.launch {
            session.rows.forEach { row ->
                launch {
                    slots.withPermit {
                        row.candidates = try {
                            PlaylistImport.search(row.wanted)
                        } catch (e: Exception) {
                            emptyList()
                        }
                        if (row.candidates.isNullOrEmpty()) row.selected = false
                        session.searched++
                    }
                }
            }
        }
    }

    fun cancelImport() {
        importSession?.job?.cancel()
        importSession = null
        stack.remove(Dest.Import)
    }

    /** Cria a playlist e põe na fila de download as faixas marcadas, na ordem da lista. */
    fun confirmImport(session: ImportSession) {
        val picked = session.rows.withIndex().filter { it.value.selected && it.value.chosen != null }
        session.job?.cancel()
        importSession = null
        stack.remove(Dest.Import)
        tab = 1
        app.scope.launch {
            val playlistId = dao.insertPlaylist(
                Playlist(name = session.name, description = "Importada", createdAt = System.currentTimeMillis())
            )
            picked.forEach { (index, row) ->
                val found = row.chosen ?: return@forEach
                val mainArtist = row.wanted.artist.substringBefore(',').trim()
                app.downloads.start(
                    Pending(
                        url = "https://www.youtube.com/watch?v=${found.videoId}",
                        videoId = found.videoId,
                        sourceTitle = found.title,
                        title = row.wanted.title,
                        artist = row.wanted.artist.ifBlank { found.channel.removeSuffix(" - Topic") },
                        genre = dao.genreFor(Genres.normalize(mainArtist)) ?: Genres.guess(listOf(found.title)) ?: "",
                        durationSec = found.durationSec.takeIf { it > 0 } ?: row.wanted.durationSec,
                        thumbnailUrl = "https://i.ytimg.com/vi/${found.videoId}/mqdefault.jpg",
                        playlistId = playlistId,
                        playlistPos = index,
                    ),
                    rememberGenre = false,
                )
            }
        }
        toast("${picked.size} músicas na fila de download")
    }
}
