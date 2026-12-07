package com.afn.sound.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.afn.sound.App
import com.afn.sound.BuildConfig
import com.afn.sound.R
import com.afn.sound.download.PlaylistImport
import com.afn.sound.player.PlayerHolder
import com.afn.sound.update.Updater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var holder: PlayerHolder
    private val sharedUrl = mutableStateOf<String?>(null)
    private val updateOffer = mutableStateOf(false)

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        holder = PlayerHolder(this)
        readSharedLink(intent)
        updateOffer.value = intent?.getBooleanExtra(Updater.EXTRA_UPDATE, false) == true

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            AfnTheme {
                AppRoot(application as App, holder, sharedUrl, updateOffer)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readSharedLink(intent)
        if (intent.getBooleanExtra(Updater.EXTRA_UPDATE, false)) updateOffer.value = true
    }

    override fun onDestroy() {
        holder.release()
        super.onDestroy()
    }

    /** Link compartilhado de outro app: o texto pode trazer o título junto, então pega só o endereço. */
    private fun readSharedLink(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        // Sem endereço no texto, uma lista "artista - música" de várias linhas também vale.
        val link = Regex("https?://\\S+").find(text)?.value ?: text.takeIf { PlaylistImport.isTextList(it) }
        link?.let { sharedUrl.value = it }
    }
}

private data class Tab(val label: String)

/** Oferta de atualização: baixa o APK da release e abre o instalador do Android. */
@Composable
fun UpdateDialog(app: App, updateOffer: MutableState<Boolean>) {
    var downloading by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!downloading) updateOffer.value = false },
        title = { Text("Atualização disponível") },
        text = { Text("Existe uma versão nova do AfnSound no GitHub. Baixar e instalar?") },
        confirmButton = {
            TextButton(
                enabled = !downloading,
                onClick = {
                    downloading = true
                    app.scope.launch {
                        runCatching {
                            val update = Updater.check(BuildConfig.VERSION_CODE) ?: throw IllegalStateException("Sem atualização")
                            val apk = Updater.download(app, update.apkUrl)
                            app.startActivity(Updater.installIntent(app, apk))
                        }.onFailure { android.widget.Toast.makeText(app, "Falha ao baixar: ${it.message}", android.widget.Toast.LENGTH_LONG).show() }
                        downloading = false
                        updateOffer.value = false
                    }
                },
            ) { Text(if (downloading) "Baixando…" else "Baixar e instalar") }
        },
        dismissButton = {
            TextButton(enabled = !downloading, onClick = { updateOffer.value = false }) { Text("Depois") }
        },
    )
}

/** Navegação do design: 72 de altura, ícone 18 no topo, rótulo 11; ativo branco, inativo cinza. */
@Composable
fun AfnNavBar(
    labels: List<String>,
    iconsActive: List<Int>,
    iconsInactive: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Row(Modifier.height(72.dp).background(Bg)) {
        labels.forEachIndexed { index, label ->
            Column(
                Modifier.weight(1f).fillMaxHeight().clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onSelect(index) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(11.dp))
                Icon(
                    painterResource(if (selected == index) iconsActive[index] else iconsInactive[index]),
                    contentDescription = label,
                    tint = Color.Unspecified,
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    label,
                    fontSize = 11.sp,
                    fontWeight = if (selected == index) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected == index) Color.White else Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(60.dp),
                )
            }
        }
    }
}

@Composable
fun AppRoot(app: App, holder: PlayerHolder, sharedUrl: MutableState<String?>, updateOffer: MutableState<Boolean> = mutableStateOf(false)) {
    val tabs = remember {
        listOf(
            Tab("Início"),
            Tab("Baixar"),
            Tab("Biblioteca"),
            Tab("Ajustes"),
        )
    }
    val ui = remember { Ui(app, holder) }
    val tracks by app.db.tracks().observeAll().collectAsState(initial = emptyList())
    val playlists by app.db.tracks().observePlaylists().collectAsState(initial = emptyList())

    LaunchedEffect(sharedUrl.value) {
        if (sharedUrl.value != null) {
            ui.showPlayer = false
            ui.goTab(1)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            holder.tick()
            delay(500)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                Column {
                    if (holder.currentId != null) {
                        val playingTrack = tracks.firstOrNull { it.id.toString() == holder.currentId }
                        MiniPlayer(
                            holder = holder,
                            track = playingTrack,
                            onToggleLike = { ui.toggleLike(it) },
                            onOpen = { ui.showPlayer = true },
                        )
                    }
                    AfnNavBar(
                        labels = tabs.map { it.label },
                        iconsActive = listOf(
                            R.drawable.ic_nav_inicio,
                            R.drawable.ic_nav_baixar_ativo,
                            R.drawable.ic_nav_biblioteca_ativo,
                            R.drawable.ic_nav_ajustes_ativo,
                        ),
                        iconsInactive = listOf(
                            R.drawable.ic_nav_inicio_inativo,
                            R.drawable.ic_nav_baixar,
                            R.drawable.ic_nav_biblioteca,
                            R.drawable.ic_nav_ajustes,
                        ),
                        selected = ui.tab,
                        onSelect = { ui.goTab(it) },
                    )
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (val dest = ui.stack.lastOrNull()) {
                    null -> when (ui.tab) {
                        0 -> HomeScreen(ui, tracks, playlists)
                        1 -> DownloadScreen(ui, sharedUrl, tracks, playlists)
                        2 -> LibraryScreen(ui, tracks, playlists)
                        else -> SettingsScreen(ui, tracks)
                    }
                    is Dest.PlaylistDest -> PlaylistScreen(ui, dest.id, playlists)
                    is Dest.ArtistDest -> ArtistScreen(ui, dest.name, tracks)
                    Dest.Liked -> LikedScreen(ui, tracks)
                    Dest.Equalizer -> EqualizerScreen(ui)
                    Dest.Import -> ImportScreen(ui)
                    Dest.Search -> SearchScreen(ui, tracks, playlists)
                }
            }
        }

        if (ui.stack.isNotEmpty() && !ui.showPlayer) {
            BackHandler { ui.back() }
        }
        if (ui.showPlayer && holder.currentId != null) {
            BackHandler { ui.showPlayer = false }
            FullPlayer(ui, tracks)
        }
    }

    ui.menu?.let { TrackOptionsSheet(ui, it) }
    ui.pickPlaylistFor?.let { PlaylistPickerSheet(ui, it, playlists) }
    ui.editing?.let { EditTrackDialog(ui, it) }
    if (ui.creatingPlaylist) NewPlaylistDialog(ui)
    if (ui.showQueue) QueueSheet(ui)
    if (ui.showSleepTimer) SleepTimerDialog(ui)
    ui.discoverFor?.let { DiscoverSheet(ui, it) }
    if (updateOffer.value) UpdateDialog(app, updateOffer)
}
