package com.afn.sound.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afn.sound.download.PlaylistImport

/** Lista de uma playlist importada: o que foi achado no YouTube para cada faixa, para conferir antes de baixar. */
@Composable
fun ImportScreen(ui: Ui) {
    val session = ui.importSession
    if (session == null) {
        LaunchedEffect(Unit) { ui.back() }
        return
    }
    var swapping by remember { mutableStateOf<ImportRow?>(null) }
    val total = session.rows.size
    val searching = session.searched < total
    val picked = session.rows.count { it.selected && it.chosen != null }

    Column(Modifier.fillMaxSize()) {
        TopBar(onBack = { ui.cancelImport() })
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("IMPORTAR PLAYLIST", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Muted, letterSpacing = 1.sp)
            Text(session.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                if (searching) "Procurando no YouTube • ${session.searched} de $total"
                else "$total faixas • toque em uma para trocar o resultado",
                fontSize = 13.sp,
                color = Muted,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            if (searching) {
                LinearProgressIndicator(
                    progress = { session.searched.toFloat() / total },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = Accent,
                    trackColor = Color(0x1FFFFFFF),
                    drawStopIndicator = {},
                )
            }
        }

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 8.dp)) {
            itemsIndexed(session.rows) { _, row ->
                val found = row.chosen
                val results = row.candidates
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !results.isNullOrEmpty()) { swapping = row }
                        .padding(start = 8.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = row.selected && found != null,
                        enabled = found != null,
                        onCheckedChange = { row.selected = it },
                    )
                    Column(Modifier.weight(1f)) {
                        Text(row.wanted.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (row.wanted.artist.isNotBlank()) {
                            Text(row.wanted.artist, fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val off = found != null && PlaylistImport.looksOff(found, row.wanted)
                        Text(
                            when {
                                results == null -> "Procurando…"
                                found == null -> "Não encontrada no YouTube"
                                off -> "Duração diferente (${formatTime(found.durationSec.toLong())}): ${found.title}"
                                else -> "YouTube: ${found.title}"
                            },
                            fontSize = 12.sp,
                            color = if (results != null && (found == null || off)) Accent else Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (row.wanted.durationSec > 0) {
                        Text(formatTime(row.wanted.durationSec.toLong()), fontSize = 12.sp, color = Muted, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }

        Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Button(
                onClick = { ui.confirmImport(session) },
                enabled = picked > 0 && !searching,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(
                    when {
                        searching -> "Procurando…"
                        picked == 1 -> "Baixar 1 música"
                        else -> "Baixar $picked músicas"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    swapping?.let { row ->
        AlertDialog(
            onDismissRequest = { swapping = null },
            title = { Text(row.wanted.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column {
                    row.candidates.orEmpty().forEachIndexed { index, candidate ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                row.choice = index
                                row.selected = true
                                swapping = null
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = row.choice == index, onClick = null, modifier = Modifier.padding(end = 12.dp, top = 10.dp, bottom = 10.dp))
                            Column {
                                Text(candidate.title, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
            },
            confirmButton = { TextButton(onClick = { swapping = null }) { Text("Fechar") } },
        )
    }
}
