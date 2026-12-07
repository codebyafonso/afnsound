package com.afn.sound.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.afn.sound.data.Track
import java.io.File

data class QueueItem(val id: String, val title: String, val artist: String, val coverPath: String?)

/** Liga a interface ao serviço de reprodução e expõe o estado para as telas. */
class PlayerHolder(context: Context) {
    private val appContext = context.applicationContext
    private var controller: MediaController? = null
    private var connecting = false

    /** Ações esperando o controlador conectar (por exemplo, tocar assim que o app abre). */
    private val pendingActions = mutableListOf<(MediaController) -> Unit>()

    var currentId by mutableStateOf<String?>(null)
        private set
    var title by mutableStateOf("")
        private set
    var artist by mutableStateOf("")
        private set
    var coverPath by mutableStateOf<String?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var repeat by mutableStateOf(false)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var queue by mutableStateOf<List<QueueItem>>(emptyList())
        private set
    var currentIndex by mutableIntStateOf(-1)
        private set

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync()
    }

    private var currentFuture: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null

    private fun buildFuture() = MediaController.Builder(
        appContext,
        SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java)),
    ).buildAsync()

    init {
        connect()
    }

    /** Conecta ao serviço; pode ser chamado de novo se a tentativa anterior falhar. */
    private fun connect() {
        if (connecting || controller != null) return
        connecting = true
        val f = buildFuture()
        currentFuture = f
        f.addListener({
            runCatching {
                controller = f.get().also { it.addListener(listener) }
                sync()
                // Solta as ações que chegaram antes da conexão fechar.
                val queued: List<(MediaController) -> Unit>
                synchronized(pendingActions) {
                    queued = pendingActions.toList()
                    pendingActions.clear()
                }
                queued.forEach { it(controller!!) }
            }
            connecting = false
        }, ContextCompat.getMainExecutor(appContext))
    }

    /** Roda [action] no controlador; se ainda não conectou, enfileira e reconecta. */
    private fun withController(action: (MediaController) -> Unit) {
        controller?.let { action(it); return }
        synchronized(pendingActions) { pendingActions.add(action) }
        connect()
    }

    private fun sync() {
        val c = controller ?: return
        val item = c.currentMediaItem
        currentId = item?.mediaId
        title = item?.mediaMetadata?.title?.toString().orEmpty()
        artist = item?.mediaMetadata?.artist?.toString().orEmpty()
        coverPath = item?.mediaMetadata?.artworkUri?.path
        isPlaying = c.isPlaying
        shuffle = c.shuffleModeEnabled
        repeat = c.repeatMode != Player.REPEAT_MODE_OFF
        durationMs = c.duration.coerceAtLeast(0L)
        positionMs = c.currentPosition.coerceAtLeast(0L)
        currentIndex = c.currentMediaItemIndex
        queue = (0 until c.mediaItemCount).map { index ->
            val entry = c.getMediaItemAt(index)
            QueueItem(
                id = entry.mediaId,
                title = entry.mediaMetadata.title?.toString().orEmpty(),
                artist = entry.mediaMetadata.artist?.toString().orEmpty(),
                coverPath = entry.mediaMetadata.artworkUri?.path,
            )
        }
    }

    /** Atualiza a posição; chamado em intervalos enquanto a interface está visível. */
    fun tick() {
        val c = controller ?: return
        positionMs = c.currentPosition.coerceAtLeast(0L)
        durationMs = c.duration.coerceAtLeast(0L)
    }

    fun play(tracks: List<Track>, index: Int) {
        if (tracks.isEmpty()) return
        withController { c ->
            c.setMediaItems(tracks.map { it.toMediaItem() }, index.coerceIn(0, tracks.lastIndex), 0L)
            c.prepare()
            c.play()
        }
    }

    fun togglePlay() {
        withController { c -> if (c.isPlaying) c.pause() else c.play() }
    }

    /** Para o som sem mexer na fila (usado pelo temporizador de sono). */
    fun pause() {
        withController { c -> c.playWhenReady = false }
    }

    fun next() = withController { c -> c.seekToNextMediaItem() }
    fun previous() = withController { c -> c.seekToPrevious() }
    fun seekTo(ms: Long) = withController { c -> c.seekTo(ms) }

    fun toggleShuffle() {
        withController { c -> c.shuffleModeEnabled = !c.shuffleModeEnabled }
    }

    fun toggleRepeat() {
        withController { c ->
            c.repeatMode = if (c.repeatMode == Player.REPEAT_MODE_OFF) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
        }
    }

    // Fila

    fun playAt(index: Int) {
        withController { c ->
            if (index in 0 until c.mediaItemCount) {
                c.seekToDefaultPosition(index)
                c.play()
            }
        }
    }

    fun addToQueue(track: Track) {
        withController { c ->
            val wasEmpty = c.mediaItemCount == 0
            c.addMediaItem(track.toMediaItem())
            if (wasEmpty) c.prepare()
        }
    }

    fun playNext(track: Track) {
        withController { c ->
            val wasEmpty = c.mediaItemCount == 0
            c.addMediaItem(if (wasEmpty) 0 else c.currentMediaItemIndex + 1, track.toMediaItem())
            if (wasEmpty) c.prepare()
        }
    }

    fun removeAt(index: Int) {
        withController { c ->
            if (index in 0 until c.mediaItemCount) c.removeMediaItem(index)
        }
    }

    fun removeById(id: String) {
        withController { c ->
            for (i in c.mediaItemCount - 1 downTo 0) {
                if (c.getMediaItemAt(i).mediaId == id) c.removeMediaItem(i)
            }
        }
    }

    /** Tira da fila tudo o que vem depois da faixa atual. */
    fun clearUpcoming() {
        withController { c ->
            val from = c.currentMediaItemIndex + 1
            if (from < c.mediaItemCount) c.removeMediaItems(from, c.mediaItemCount)
        }
    }

    fun release() {
        controller?.removeListener(listener)
        currentFuture?.let { MediaController.releaseFuture(it) }
        controller = null
    }
}

private fun Track.toMediaItem(): MediaItem {
    val uri = Uri.fromFile(File(filePath))
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setGenre(genre)
                .setArtworkUri(coverPath?.let { Uri.fromFile(File(it)) })
                .build()
        )
        .build()
}
