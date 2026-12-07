package com.afn.sound.download

import android.os.Environment
import android.util.Log
import com.afn.sound.App
import com.afn.sound.data.ArtistGenre
import com.afn.sound.data.Genres
import com.afn.sound.data.PlaylistTrack
import com.afn.sound.data.Prefs
import com.afn.sound.data.Track
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File

/** Dados lidos do link, que o usuário confirma ou edita antes de baixar. */
data class Pending(
    val url: String,
    val videoId: String,
    val sourceTitle: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationSec: Int,
    val thumbnailUrl: String?,
    /** Playlist que recebe a faixa ao fim do download, e a posição dela na ordem. */
    val playlistId: Long? = null,
    val playlistPos: Int = 0,
)

data class DownloadJob(
    val id: String,
    val pending: Pending,
    val progress: Float = 0f,
    val status: String = "Na fila",
    val failed: Boolean = false,
)

class Downloader(private val app: App) {
    val jobs = MutableStateFlow<List<DownloadJob>>(emptyList())

    /** Dois downloads por vez; o resto espera na fila. */
    private val slots = Semaphore(2)

    private val musicDir: File
        get() = (app.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: File(app.filesDir, "music"))
            .apply { mkdirs() }

    /** Lê título, canal, duração e tags do link, sem baixar o áudio. */
    suspend fun fetchInfo(rawUrl: String): Pending = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        val request = YoutubeDLRequest(url).apply { addOption("--no-playlist") }
        val info = YoutubeDL.getInstance().getInfo(request)

        val sourceTitle = info.title ?: "Sem título"
        val tags: List<String> = info.tags ?: emptyList()
        val (artist, title) = splitTitle(sourceTitle, info.uploader, tags)
        val remembered = app.db.tracks().genreFor(Genres.normalize(artist))
        val guessed = Genres.guess(tags + sourceTitle)

        Pending(
            url = url,
            videoId = info.id ?: url.hashCode().toUInt().toString(16),
            sourceTitle = sourceTitle,
            title = title,
            artist = artist,
            genre = remembered ?: guessed ?: "",
            durationSec = info.duration,
            thumbnailUrl = info.thumbnail,
        )
    }

    fun start(pending: Pending, rememberGenre: Boolean) {
        val job = DownloadJob(id = "${pending.videoId}-${System.nanoTime()}", pending = pending)
        jobs.update { it + job }

        app.scope.launch(Dispatchers.IO) {
            try {
                val dao = app.db.tracks()

                // Faixa que já está no aparelho só entra na playlist, sem baixar de novo.
                val existing = dao.findByVideoId(pending.videoId)?.takeIf { File(it.filePath).exists() }
                if (existing != null) {
                    linkToPlaylist(existing.id, pending)
                    jobs.update { list -> list.filterNot { it.id == job.id } }
                    return@launch
                }
                if (Prefs.wifiOnly && !Prefs.isOnWifi(app)) {
                    error("Sem Wi-Fi. Conecte ao Wi-Fi e toque em Tentar, ou desligue \"Só por Wi-Fi\" em Ajustes.")
                }

                val format = Prefs.format
                val base = File(musicDir, pending.videoId)
                slots.withPermit {
                    val request = YoutubeDLRequest(pending.url).apply {
                        addOption("--no-playlist")
                        addOption("--no-mtime")
                        addOption("-f", formatSelector(format, Prefs.economy))
                        addOption("-x")
                        addOption("--audio-format", format)
                        addOption("--write-thumbnail")
                        addOption("--convert-thumbnails", "jpg")
                        addOption("-o", "${base.absolutePath}.%(ext)s")
                    }
                    YoutubeDL.getInstance().execute(request, job.id) { progress, _, line ->
                        val converting = line.contains("[ExtractAudio]") || line.contains("[ThumbnailsConvertor]")
                        val percent = progress.coerceIn(0f, 100f)
                        update(job.id) {
                            it.copy(
                                progress = if (converting) 1f else percent / 100f,
                                status = if (converting) "Convertendo…" else "Baixando • ${percent.toInt()}%",
                            )
                        }
                    }
                }

                val audio = File("${base.absolutePath}.$format")
                if (!audio.exists()) error("O arquivo de áudio não foi gerado.")
                val cover = File("${base.absolutePath}.jpg").takeIf { it.exists() }

                val trackId = dao.insert(
                    Track(
                        videoId = pending.videoId,
                        title = pending.title,
                        artist = pending.artist,
                        genre = pending.genre,
                        durationSec = pending.durationSec,
                        filePath = audio.absolutePath,
                        coverPath = cover?.absolutePath,
                        sizeBytes = audio.length(),
                        addedAt = System.currentTimeMillis(),
                    )
                )
                linkToPlaylist(trackId, pending)
                if (rememberGenre && pending.genre.isNotBlank() && pending.artist.isNotBlank()) {
                    dao.rememberGenre(ArtistGenre(Genres.normalize(pending.artist), pending.genre))
                }
                jobs.update { list -> list.filterNot { it.id == job.id } }
            } catch (e: Exception) {
                Log.e("AfnSound", "Download falhou", e)
                update(job.id) { it.copy(failed = true, status = shortError(e)) }
            }
        }
    }

    private suspend fun linkToPlaylist(trackId: Long, pending: Pending) {
        val playlistId = pending.playlistId ?: return
        app.db.tracks().link(PlaylistTrack(playlistId, trackId, pending.playlistPos))
    }

    fun retry(job: DownloadJob) {
        dismiss(job)
        start(job.pending, rememberGenre = false)
    }

    fun dismiss(job: DownloadJob) {
        jobs.update { list -> list.filterNot { it.id == job.id } }
    }

    private fun update(id: String, change: (DownloadJob) -> DownloadJob) {
        jobs.update { list -> list.map { if (it.id == id) change(it) else it } }
    }

    companion object {
        private val noise = Regex(
            "\\s*[(\\[][^)\\]]*(oficial|official|audio|áudio|video|vídeo|lyric|clipe|visualizer)[^)\\]]*[)\\]]",
            RegexOption.IGNORE_CASE,
        )

        /** Qual faixa de áudio pedir: a melhor, ou uma leve no modo economia. */
        fun formatSelector(format: String, economy: Boolean): String {
            val preferred = if (format == "m4a") "[ext=m4a]" else ""
            return if (economy) {
                "bestaudio$preferred[abr<=70]/bestaudio[abr<=70]/worstaudio/worst"
            } else {
                "bestaudio$preferred/bestaudio/best"
            }
        }

        /**
         * Artista segundo as tags: o termo que mais abre as tags e também aparece no
         * título ou no canal. "rey vaqueiro", "rey vaqueiro 2026", "rey vaqueiro ao vivo"
         * apontam para "Rey Vaqueiro". Devolve null se nenhum termo se repetir o bastante.
         */
        fun artistFromTags(tags: List<String>, title: String, uploader: String?): String? {
            val haystack = Genres.normalize("$title ${uploader.orEmpty()}")
            val entries = tags.map { it.trim() }.filter { it.isNotEmpty() }.map { Genres.normalize(it) to it }
            val normalized = entries.map { it.first }
            val best = normalized.distinct()
                .filter { it.length >= 3 && it.none(Char::isDigit) && haystack.contains(it) && Genres.guess(listOf(it)) == null }
                .map { candidate -> candidate to normalized.count { it == candidate || it.startsWith("$candidate ") } }
                .filter { it.second >= 3 }
                .maxWithOrNull(compareBy({ it.second }, { it.first.length }))
                ?: return null
            val original = entries.first { it.first == best.first }.second
            return original.lowercase().split(' ').filter { it.isNotEmpty() }
                .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
        }

        /**
         * Separa artista e título. Com tags suficientes, o artista vem delas; senão,
         * "Artista - Música (Áudio Oficial)" vira ("Artista", "Música"); sem hífen, usa o canal.
         */
        fun splitTitle(sourceTitle: String, uploader: String?, tags: List<String> = emptyList()): Pair<String, String> {
            val clean = sourceTitle.replace(noise, "").trim()
            val parts = clean.split(" - ", limit = 2)
            val tagArtist = artistFromTags(tags, clean, uploader)
            if (tagArtist != null) {
                val firstPartIsArtist = parts.size == 2 &&
                    Genres.normalize(parts[0]).trim() == Genres.normalize(tagArtist)
                return tagArtist to (if (firstPartIsArtist) parts[1].trim() else clean)
            }
            return if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                parts[0].trim() to parts[1].trim()
            } else {
                (uploader ?: "").removeSuffix(" - Topic").trim() to clean
            }
        }

        fun shortError(e: Throwable): String {
            val message = e.message?.lineSequence()?.lastOrNull { it.isNotBlank() }?.trim()
            return (message ?: "Erro desconhecido").removePrefix("ERROR: ").take(160)
        }
    }
}
