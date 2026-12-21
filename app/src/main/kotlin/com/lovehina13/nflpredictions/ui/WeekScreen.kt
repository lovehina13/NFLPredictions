package com.lovehina13.nflpredictions.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovehina13.nflpredictions.core.AppData
import com.lovehina13.nflpredictions.core.GameStatus
import com.lovehina13.nflpredictions.core.Reminders
import com.lovehina13.nflpredictions.core.Weeks

@Composable
fun WeekScreen(vm: MainViewModel, data: AppData, ui: UiState) {
    val week = ui.week
    val games = data.games[week].orEmpty()
    val isCurrent = week == ui.currentWeek
    val ref = if (week in Weeks.first..Weeks.last) Weeks.byNumber(week) else null
    val label = ref?.label ?: "Semaine"
    val title = label.substringBefore(" · ")
    val sub = when {
        week == ui.currentWeek -> "Semaine en cours"
        week < ui.currentWeek -> "Semaine passée"
        else -> "Semaine à venir"
    } + if (label.contains(" · ")) " · " + label.substringAfter(" · ") else ""
    val lastSnap = games.mapNotNull { data.snapshots[it.id]?.takenAtMs }.maxOrNull()
    val nextReminder = Reminders.slots(games, System.currentTimeMillis()).firstOrNull()

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.goTo(week - 1) }, enabled = week > Weeks.first, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Semaine précédente", tint = C.Text)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(title, color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(sub, color = C.Muted, fontSize = 12.sp)
                }
                IconButton(onClick = { vm.goTo(week + 1) }, enabled = week < Weeks.last, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, "Semaine suivante", tint = C.Text)
                }
                if (games.any { it.status == GameStatus.FINAL }) {
                    IconButton(onClick = { vm.toggleEditPast() }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Filled.Edit,
                            if (ui.editPast) "Terminer la saisie rétroactive" else "Modifier mes pronostics passés",
                            tint = if (ui.editPast) C.Blue else C.Muted,
                        )
                    }
                }
                IconButton(onClick = { vm.openSettings(true) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Settings, "Paramètres", tint = C.Muted)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isCurrent) {
                    Button(
                        onClick = { vm.refresh() }, enabled = !ui.refreshing,
                        colors = ButtonDefaults.buttonColors(containerColor = C.Blue, contentColor = Color(0xFF06101F)),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (ui.refreshing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF06101F))
                        else Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                        Text(if (ui.refreshing) "  Mise à jour…" else "  Rafraîchir", fontWeight = FontWeight.SemiBold)
                    }
                    val note = buildString {
                        if (ui.refreshing) append("Relevé ESPN, FPI et calcul IA en cours")
                        else {
                            if (lastSnap != null) append("Dernier relevé : ${kickoffText(lastSnap)}. ")
                            if (nextReminder != null) append("Prochain rappel : ${kickoffText(nextReminder.triggerMs)} (${nextReminder.gameIds.size} match${if (nextReminder.gameIds.size > 1) "s" else ""})")
                        }
                    }
                    Text(note, color = C.Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
                } else {
                    Text(
                        when {
                            week < ui.currentWeek -> "Cotes figées au dernier relevé avant le coup d'envoi."
                            week == ui.currentWeek + 1 -> "Cotes ESPN et FPI actualisées à l'ouverture. L'analyse IA se fera pendant la semaine."
                            else -> "Cotes disponibles à partir de la semaine précédente."
                        },
                        color = C.Muted, fontSize = 12.sp, lineHeight = 17.sp,
                    )
                }
            }
        }

        if (ui.editPast) {
            Text(
                "Saisie rétroactive : touche l'équipe que tu avais choisie sur un match terminé (touche-la encore pour l'effacer). Termine avec le crayon.",
                color = C.BlueSoft, fontSize = 13.sp, lineHeight = 18.sp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                    .background(C.BlueRow, RoundedCornerShape(10.dp)).padding(12.dp),
            )
        }

        ui.message?.let { msg ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                    .background(C.BlueRow, RoundedCornerShape(10.dp)).padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(msg, color = C.Text, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                IconButton(onClick = { vm.dismissMessage() }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Close, "Fermer", tint = C.Muted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (games.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    if (ui.loading) CircularProgressIndicator(color = C.Blue)
                    else Text("Aucun match pour cette semaine.", color = C.Muted, textAlign = TextAlign.Center)
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(games, key = { it.id }) { g ->
                        GameCard(g, data.snapshots[g.id], data.picks[g.id], ui.editPast) { side -> vm.pick(g, side) }
                    }
                    val bye = data.bye[week].orEmpty()
                    if (bye.isNotEmpty()) {
                        item {
                            Text(
                                "Au repos : " + bye.joinToString(", "), color = C.Muted, fontSize = 12.sp,
                                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
