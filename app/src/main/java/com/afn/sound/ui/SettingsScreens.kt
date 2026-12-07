package com.afn.sound.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.MutableState
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afn.sound.BuildConfig
import com.afn.sound.data.Prefs
import com.afn.sound.data.Track
import com.afn.sound.player.AudioFx
import com.afn.sound.update.Updater
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Muted, letterSpacing = 1.sp, modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp))
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Surface1)) { content() }
}

@Composable
private fun Line() = HorizontalDivider(color = Color(0x0FFFFFFF))

/** Linha de ajuste do design: rótulo à esquerda, valor à direita e seta. */
@Composable
private fun ValueRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 16.dp, end = 12.dp, top = 15.dp, bottom = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 12.dp))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Muted)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 15.sp, modifier = Modifier.weight(1f))
        AfnSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = Surface2,
    selectedContainerColor = Accent,
    selectedLabelColor = Bg,
)

@Composable
fun SettingsScreen(ui: Ui, tracks: List<Track>) {
    val app = ui.app
    val scope = rememberCoroutineScope()
    var version by remember { mutableStateOf(YoutubeDL.getInstance().versionName(app) ?: "embutida") }
    var updating by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    val appUpdateOffer = remember { mutableStateOf(false) }

    var formatDialog by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenTitle("Ajustes") }

        item {
            SectionLabel("ÁUDIO")
            Card {
                ValueRow(
                    "Equalizador",
                    if (Prefs.eqEnabled) Prefs.eqPreset else "Desligado",
                ) { ui.open(Dest.Equalizer) }
                Line()
                ValueRow(
                    "Reforço de volume",
                    if (Prefs.boostEnabled) "+${Prefs.boostPct}%" else "Desligado",
                ) { ui.open(Dest.Equalizer) }
                Line()
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Transição entre faixas", fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(if (Prefs.fadeSec == 0) "Desligada" else "${Prefs.fadeSec} s", fontSize = 13.sp, color = Muted)
                    }
                    AfnLinearSlider(
                        value = Prefs.fadeSec / 8f,
                        onValueChange = { Prefs.fadeSec = (it * 8).roundToInt() },
                        onValueChangeFinished = { Prefs.save() },
                        steps = 8,
                        thumbRadiusDp = 6f,
                    )
                }
            }
        }

        item {
            SectionLabel("DOWNLOADS")
            Card {
                ValueRow(
                    "Formato padrão",
                    when (Prefs.format) {
                        "mp3" -> "MP3"
                        "opus" -> "Opus"
                        else -> "M4A"
                    },
                ) { formatDialog = true }
                Line()
                ValueRow(
                    "Qualidade",
                    if (Prefs.economy) "Econômica" else "Alta",
                ) {
                    Prefs.economy = !Prefs.economy
                    Prefs.save()
                }
                Line()
                SwitchRow("Baixar só no Wi-Fi", Prefs.wifiOnly) {
                    Prefs.wifiOnly = it; Prefs.save()
                }
            }
        }

        item {
            SectionLabel("ARMAZENAMENTO")
            Card {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Espaço usado", fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text("${formatSize(tracks.sumOf { it.sizeBytes })} • ${countLabel(tracks.size)}", fontSize = 13.sp, color = Muted)
                }
                Line()
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !updating) {
                        updating = true
                        message = null
                        scope.launch {
                            val changed = withContext(Dispatchers.IO) { app.updateExtractor() }
                            val now = YoutubeDL.getInstance().versionName(app) ?: version
                            message = when {
                                changed == null -> "não foi possível atualizar"
                                changed -> "atualizado para $now"
                                else -> "já está na versão mais recente"
                            }
                            version = now
                            updating = false
                        }
                    }.padding(start = 16.dp, end = 12.dp, top = 15.dp, bottom = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Atualizar extrator", fontSize = 15.sp)
                        Text(message ?: "versão $version", fontSize = 13.sp, color = Muted)
                    }
                    if (updating) {
                        CircularProgressIndicator(Modifier.padding(start = 12.dp).size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Muted)
                    }
                }
                Line()
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !checkingUpdate) {
                        checkingUpdate = true
                        scope.launch {
                            val update = Updater.check(BuildConfig.VERSION_CODE)
                            checkingUpdate = false
                            if (update != null) {
                                appUpdateOffer.value = true
                            } else {
                                ui.toast("Já está na versão mais recente")
                            }
                        }
                    }.padding(start = 16.dp, end = 12.dp, top = 15.dp, bottom = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Atualizar o app", fontSize = 15.sp)
                        Text(if (checkingUpdate) "verificando…" else "versão ${BuildConfig.VERSION_NAME}", fontSize = 13.sp, color = Muted)
                    }
                    if (checkingUpdate) {
                        CircularProgressIndicator(Modifier.padding(start = 12.dp).size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Muted)
                    }
                }
            }
        }
    }

    if (appUpdateOffer.value) UpdateDialog(app, appUpdateOffer)

    if (formatDialog) {        AlertDialog(
            onDismissRequest = { formatDialog = false },
            title = { Text("Formato padrão") },
            text = {
                Column {
                    listOf(
                        "m4a" to "M4A",
                        "opus" to "Opus",
                        "mp3" to "MP3",
                    ).forEach { (value, label) ->
                        TextButton(onClick = {
                            Prefs.format = value
                            Prefs.save()
                            formatDialog = false
                        }) { Text(label) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { formatDialog = false }) { Text("Cancelar") }
            },
        )
    }
}

/**
 * Bandas do equalizador como no design (07): trilhos verticais de 4, bolinha branca 18,
 * segmento laranja entre a bolinha e a linha do zero e curva ligando as bolinhas.
 */
@Composable
private fun EqualizerBands(enabled: Boolean, onChange: () -> Unit, onDone: () -> Unit) {
    val bands = AudioFx.bands
    if (bands.isEmpty() || Prefs.eqLevels.size != bands.size) return
    val maxLevel = AudioFx.maxLevel.toFloat().coerceAtLeast(1f)
    var bandWidth by remember { mutableStateOf(1f) }
    var heightPx by remember { mutableStateOf(1f) }

    Column {
        // Rótulos superiores com o valor de cada banda.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            bands.forEachIndexed { index, _ ->
                Text(
                    "%+d".format((Prefs.eqLevels[index] / 100f).roundToInt()),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) Color.White else Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(56.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .onSizeChanged { bandWidth = it.width.coerceAtLeast(1).toFloat(); heightPx = it.height.coerceAtLeast(1).toFloat() }
                .pointerInput(enabled, bands.size) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { _ -> },
                    ) { change, _ ->
                        change.consume()
                        val band = ((change.position.x / bandWidth) * bands.size).toInt().coerceIn(0, bands.lastIndex)
                        // Eixo do canvas: topo = máximo, base = mínimo.
                        val fraction = 1f - (change.position.y / heightPx).coerceIn(0f, 1f)
                        val level = ((fraction - 0.5f) * 2f * maxLevel).roundToInt()
                        if (level != Prefs.eqLevels[band]) {
                            Prefs.eqLevels = Prefs.eqLevels.toMutableList().also { it[band] = level }
                            Prefs.eqPreset = "Personalizado"
                            AudioFx.apply()
                            onChange()
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val zeroY = h / 2f
            val step = w / bands.size
            val centers = List(bands.size) { i -> step * i + step / 2f }
            // Linha do zero.
            drawLine(Color(0x14FFFFFF), Offset(0f, zeroY), Offset(w, zeroY), strokeWidth = 1.dp.toPx())
            val fractions = List(bands.size) { i -> (Prefs.eqLevels[i] / maxLevel).coerceIn(-1f, 1f) }
            val thumbYs = List(bands.size) { i -> zeroY - fractions[i] * (zeroY - 9.dp.toPx()) }
            // Curva entre as bolinhas.
            if (bands.size > 1) {
                val path = Path()
                path.moveTo(centers[0], thumbYs[0])
                for (i in 1 until bands.size) path.lineTo(centers[i], thumbYs[i])
                drawPath(path, Color(0x88FF6B35), style = Stroke(width = 2.dp.toPx()))
            }
            centers.forEachIndexed { i, cx ->
                // Trilho.
                drawRoundRect(
                    Color(0x1FFFFFFF),
                    topLeft = Offset(cx - 2.dp.toPx(), 0f),
                    size = Size(4.dp.toPx(), h),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
                // Segmento laranja até a linha do zero.
                val segTop = minOf(thumbYs[i], zeroY)
                val segBottom = maxOf(thumbYs[i], zeroY)
                drawRoundRect(
                    Accent,
                    topLeft = Offset(cx - 2.dp.toPx(), segTop),
                    size = Size(4.dp.toPx(), (segBottom - segTop).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
                // Bolinha.
                drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(cx, thumbYs[i]))
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            bands.forEachIndexed { _, label ->
                Text(label, fontSize = 11.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.width(56.dp))
            }
        }
    }
}

@Composable
fun EqualizerScreen(ui: Ui) {
    val commit = {
        AudioFx.apply()
        Prefs.save()
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TopBar(onBack = { ui.back() }) {
                AfnSwitch(checked = Prefs.eqEnabled, onCheckedChange = { Prefs.eqEnabled = it; commit() })
            }
            Text(
                "Equalizador",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
            )
            if (!AudioFx.available) {
                Text(
                    "Os controles passam a agir quando uma música começar a tocar.",
                    fontSize = 13.sp,
                    color = Muted,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }

        item {
            // Predefinições: Personalizado primeiro (design) e Paredão+ logo depois,
            // que é o preset completo para caixa/paredão.
            val names = listOf("Personalizado", "Paredão+") + AudioFx.presets.filter { it != "Paredão+" }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(names) { name ->
                    AfnChip(name, selected = Prefs.eqPreset == name) {
                        Prefs.eqPreset = name
                        Prefs.eqLevels = AudioFx.presetLevels(name, Prefs.eqLevels.size.coerceAtLeast(AudioFx.bands.size))
                        // Paredão+ sobe graves, liga reforço de volume e expansão de uma vez.
                        AudioFx.applyPresetExtras(name)
                        commit()
                    }
                }
            }
        }

        item {
            Box(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Surface1)
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 18.dp)
            ) {
                EqualizerBands(enabled = Prefs.eqEnabled, onChange = { Prefs.save() }, onDone = { Prefs.save() })
            }
        }

        item {
            Box(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Surface1)
                    .padding(16.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Reforço de graves", fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text("${Prefs.bass / 10}%", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Accent)
                    }
                    AfnLinearSlider(
                        value = Prefs.bass / 1000f,
                        onValueChange = { Prefs.bass = (it * 1000).roundToInt(); AudioFx.apply() },
                        onValueChangeFinished = { Prefs.save() },
                        enabled = Prefs.eqEnabled,
                    )
                }
            }
        }

        item {
            Box(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Surface1)
                    .padding(16.dp)
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Reforço de volume", fontSize = 15.sp, modifier = Modifier.weight(1f))
                        AfnSwitch(checked = Prefs.boostEnabled, onCheckedChange = {
                            Prefs.boostEnabled = it
                            if (it && Prefs.boostPct == 0) Prefs.boostPct = 30
                            commit()
                        })
                    }
                    Text("Aumenta o som além do máximo do aparelho.", fontSize = 12.sp, color = Muted, modifier = Modifier.padding(top = 2.dp))
                    if (Prefs.boostEnabled) {
                        Text("+${Prefs.boostPct}%", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Accent, modifier = Modifier.padding(top = 8.dp))
                    }
                    AfnLinearSlider(
                        value = Prefs.boostPct / 100f,
                        onValueChange = { Prefs.boostPct = (it * 100).roundToInt(); AudioFx.apply() },
                        onValueChangeFinished = { Prefs.save() },
                        enabled = Prefs.boostEnabled,
                        riskFrom = 0.6f,
                    )
                    Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                        Text("0%", fontSize = 11.sp, color = Muted)
                        Spacer(Modifier.weight(1f))
                        Text("+100%", fontSize = 11.sp, color = Muted)
                    }
                    Text("Acima de +60% o som pode distorcer.", fontSize = 11.sp, color = Danger, modifier = Modifier.padding(top = 4.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Proteger contra distorção", fontSize = 12.sp, color = Muted, modifier = Modifier.weight(1f))
                        AfnSwitch(checked = Prefs.limiterEnabled, onCheckedChange = {
                            Prefs.limiterEnabled = it
                            commit()
                        })
                    }
                }
            }
        }

        item {
            // Expansão estéreo (pedido do usuário para paredão; fora do FigCraft).
            Box(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Surface1)
                    .padding(16.dp)
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Expansão estéreo", fontSize = 15.sp, modifier = Modifier.weight(1f))
                        AfnSwitch(checked = Prefs.wideEnabled, onCheckedChange = {
                            Prefs.wideEnabled = it
                            commit()
                        })
                    }
                    Text("Abre o som dos dois lados, para caixas duplas ou fone.", fontSize = 12.sp, color = Muted, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }

        item {
            Text(
                "Restaurar padrão",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Accent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        Prefs.eqLevels = List(AudioFx.bands.size.coerceAtLeast(5)) { 0 }
                        Prefs.eqPreset = AudioFx.presets.firstOrNull() ?: "Plano"
                        Prefs.bass = 0
                        Prefs.boostPct = 0
                        Prefs.boostEnabled = false
                        commit()
                    }
                    .padding(top = 20.dp),
            )
        }
    }
}
