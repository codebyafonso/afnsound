package com.afn.sound.download

import com.afn.sound.data.Genres
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

/** Uma faixa da lista de origem: o que procurar no YouTube. */
data class WantedTrack(val title: String, val artist: String, val durationSec: Int)

data class WantedList(val name: String, val tracks: List<WantedTrack>)

/** Um resultado da busca no YouTube. */
data class Candidate(val videoId: String, val title: String, val channel: String, val durationSec: Int)

object PlaylistImport {
    private val spotifyPlaylist = Regex("(?:open\\.spotify\\.com/(?:intl-[a-z-]+/)?(?:embed/)?playlist/|spotify:playlist:)([A-Za-z0-9]+)")
    private const val AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"

    fun isSpotifyLink(text: String): Boolean {
        val t = text.trim()
        return spotifyPlaylist.containsMatchIn(t) || t.startsWith("https://spotify.link/") || t.startsWith("https://spotify.app.link/")
    }

    /** Texto com várias linhas "artista - música" também vira uma lista para importar. */
    fun isTextList(text: String): Boolean =
        text.lines().count { it.isNotBlank() } >= 2 && !text.trim().startsWith("http")

    fun fromText(text: String): WantedList = WantedList(
        name = "Lista importada",
        tracks = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
            val parts = line.split(" - ", limit = 2)
            if (parts.size == 2) WantedTrack(parts[1].trim(), parts[0].trim(), 0) else WantedTrack(line, "", 0)
        },
    )

    /**
     * Lê nome e faixas de uma playlist pública do Spotify pela página de incorporação,
     * que não pede chave. Só os dados da lista; o áudio vem do YouTube.
     */
    suspend fun fromSpotify(link: String): WantedList = withContext(Dispatchers.IO) {
        var id = spotifyPlaylist.find(link)?.groupValues?.get(1)
        if (id == null) {
            // Link curto: segue o redirecionamento até o endereço da playlist.
            val (finalUrl, body) = get(link.trim())
            id = spotifyPlaylist.find(finalUrl)?.groupValues?.get(1) ?: spotifyPlaylist.find(body)?.groupValues?.get(1)
        }
        if (id == null) error("Este link não é de uma playlist do Spotify.")

        val (_, html) = get("https://open.spotify.com/embed/playlist/$id")
        val json = Regex("<script id=\"__NEXT_DATA__\" type=\"application/json\">(.*?)</script>", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.groupValues?.get(1)
            ?: error("O Spotify não entregou a lista. A playlist pode ser privada.")
        val entity = JSONObject(json).optJSONObject("props")?.optJSONObject("pageProps")
            ?.optJSONObject("state")?.optJSONObject("data")?.optJSONObject("entity")
            ?: error("O Spotify não entregou a lista. A playlist pode ser privada.")
        val list = entity.optJSONArray("trackList") ?: error("A playlist veio sem faixas.")

        val tracks = (0 until list.length()).mapNotNull { index ->
            val item = list.optJSONObject(index) ?: return@mapNotNull null
            val title = item.optString("title").trim()
            if (title.isEmpty()) return@mapNotNull null
            WantedTrack(
                title = title,
                artist = item.optString("subtitle").replace(' ', ' ').replace(Regex("\\s*,\\s*"), ", ").trim(),
                durationSec = (item.optLong("duration") / 1000).toInt(),
            )
        }
        if (tracks.isEmpty()) error("A playlist veio sem faixas.")
        WantedList(entity.optString("name").ifBlank { "Playlist do Spotify" }, tracks)
    }

    /** Procura a faixa no YouTube e devolve os resultados, o mais provável primeiro. */
    suspend fun search(wanted: WantedTrack, count: Int = 6): List<Candidate> = withContext(Dispatchers.IO) {
        // Só o primeiro artista na busca: listas longas de participações atrapalham.
        val mainArtist = wanted.artist.substringBefore(',').trim()
        val query = "$mainArtist ${wanted.title}".trim()
        val request = YoutubeDLRequest("ytsearch$count:$query").apply {
            addOption("--flat-playlist")
            addOption("--no-warnings")
            addOption("--print", "%(id)s\t%(duration)s\t%(channel)s\t%(title)s")
        }
        val out = YoutubeDL.getInstance().execute(request).out
        out.lines().mapNotNull { line ->
            val parts = line.split('\t', limit = 4)
            if (parts.size < 4 || parts[0].length != 11) return@mapNotNull null
            Candidate(
                videoId = parts[0],
                title = parts[3].trim(),
                channel = parts[2].takeUnless { it == "NA" }.orEmpty(),
                durationSec = parts[1].toDoubleOrNull()?.toInt() ?: 0,
            )
        }.sortedBy { score(it, wanted) }
    }

    private val variants = listOf("ao vivo", "live", "cover", "remix", "karaoke", "speed", "sped up", "slowed", "acustico", "8d", "reaction", "react")

    /** Quanto menor, mais parecido com a faixa pedida. */
    private fun score(candidate: Candidate, wanted: WantedTrack): Int {
        val title = Genres.normalize(candidate.title)
        val wantedTitle = Genres.normalize(wanted.title)
        var points = 0
        // Duração: cada segundo de diferença pesa; sem duração conhecida de um dos lados, não conta.
        if (wanted.durationSec > 0 && candidate.durationSec > 0) {
            val diff = abs(candidate.durationSec - wanted.durationSec)
            points += if (diff <= 3) 0 else diff * 2
        } else if (candidate.durationSec > 900) {
            points += 200
        }
        // Versão diferente da pedida (ao vivo, cover, remix…).
        for (variant in variants) {
            if (title.contains(variant) && !wantedTitle.contains(variant)) points += 60
        }
        val words = wantedTitle.split(' ').filter { it.length > 2 }
        if (words.isNotEmpty() && words.none { title.contains(it) }) points += 80
        if (candidate.channel.endsWith(" - Topic")) points -= 15
        return points
    }

    /** Diferença de duração grande o bastante para avisar que pode ser outra versão. */
    fun looksOff(candidate: Candidate, wanted: WantedTrack): Boolean =
        wanted.durationSec > 0 && candidate.durationSec > 0 && abs(candidate.durationSec - wanted.durationSec) > 12

    private fun get(address: String): Pair<String, String> {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.setRequestProperty("User-Agent", AGENT)
        connection.connectTimeout = 15000
        connection.readTimeout = 20000
        connection.instanceFollowRedirects = true
        try {
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return connection.url.toString() to body
        } finally {
            connection.disconnect()
        }
    }
}
