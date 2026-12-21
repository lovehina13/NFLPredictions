package com.lovehina13.nflpredictions.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lovehina13.nflpredictions.core.Game
import com.lovehina13.nflpredictions.core.GameStatus
import com.lovehina13.nflpredictions.core.Pct
import com.lovehina13.nflpredictions.core.Side
import com.lovehina13.nflpredictions.core.Snapshot
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class Square { NONE, BLUE, GREEN, RED, GHOST }

private val whenFormat = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.FRENCH)

fun kickoffText(ms: Long): String =
    whenFormat.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())).replaceFirstChar { it.uppercase() }

@Composable
fun GameCard(game: Game, snap: Snapshot?, pick: Side?, editPast: Boolean, onPick: (Side) -> Unit) {
    val final = game.status == GameStatus.FINAL
    val scheduled = game.status == GameStatus.SCHEDULED
    val winner = game.winner
    val canPick = scheduled || (final && editPast)

    fun squareFor(side: Side): Square = when {
        pick != side -> if (final) Square.GHOST else Square.NONE
        !final -> Square.BLUE
        pick == winner -> Square.GREEN
        else -> Square.RED
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(C.Card)
            .border(BorderStroke(1.dp, C.Border), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                kickoffText(game.kickoffMs) + if (game.tv.isNotBlank()) " · ${game.tv}" else "",
                color = C.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val (label, color) = when (game.status) {
                GameStatus.FINAL -> "TERMINÉ" to C.Muted
                GameStatus.SCHEDULED -> "À VENIR" to C.BlueSoft
                GameStatus.LIVE -> "EN COURS" to Color(0xFFFFB04C)
            }
            Text(
                label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .border(1.dp, color, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TeamRow(
                game.away.name, game.away.logo, if (scheduled) null else game.awayScore, !final || winner == Side.AWAY,
                squareFor(Side.AWAY), selected = pick == Side.AWAY && scheduled, enabled = canPick,
            ) { onPick(Side.AWAY) }
            TeamRow(
                game.home.name, game.home.logo, if (scheduled) null else game.homeScore, !final || winner == Side.HOME,
                squareFor(Side.HOME), selected = pick == Side.HOME && scheduled, enabled = canPick,
            ) { onPick(Side.HOME) }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Bar("ESPN", C.Espn, snap?.espn)
            Bar("FPI", C.Fpi, snap?.fpi)
            Bar("IA", C.Ia, snap?.aiPct)
        }

        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.Border))
            Text("RÉSUMÉ IA", color = C.Ia, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            val text = when {
                snap?.ai != null -> snap.ai.summary
                snap?.aiError != null -> "Analyse IA indisponible : ${snap.aiError}"
                final -> "Pas d'analyse IA enregistrée pour ce match."
                else -> "L'analyse IA s'obtient avec « Rafraîchir » pendant la semaine en cours (clé API requise)."
            }
            Text(text, color = C.TextSoft, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun TeamRow(
    name: String, logo: String, score: Int?, isWinner: Boolean, square: Square,
    selected: Boolean, enabled: Boolean, onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) C.BlueRow else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "Pronostic : $name", onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AsyncImage(model = logo, contentDescription = null, modifier = Modifier.size(36.dp))
        Text(
            name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        if (score != null) {
            Text(
                score.toString(), fontSize = 22.sp, fontWeight = FontWeight.Bold,
                color = if (isWinner) Color.White else Color(0xFF7C879A),
                textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 30.dp),
            )
        }
        SquareMark(square)
    }
}

@Composable
private fun SquareMark(kind: Square) {
    val shape = RoundedCornerShape(8.dp)
    val base = Modifier.size(30.dp)
    when (kind) {
        Square.NONE -> Box(base.border(2.dp, Color(0xFF4A566B), shape))
        Square.GHOST -> Box(base.border(2.dp, Color(0xFF3A4458), shape))
        Square.BLUE -> Box(base.clip(shape).background(C.Blue).semantics { contentDescription = "Mon choix" })
        Square.GREEN -> Box(
            base.clip(shape).background(C.Green).semantics { contentDescription = "Bon pronostic" },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Check, null, tint = Color(0xFF06140C), modifier = Modifier.size(18.dp)) }
        Square.RED -> Box(
            base.clip(shape).background(C.Red).semantics { contentDescription = "Pronostic raté" },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Close, null, tint = Color(0xFF1F0608), modifier = Modifier.size(18.dp)) }
    }
}

@Composable
private fun Bar(label: String, color: Color, pct: Pct?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp))
        Row(
            Modifier
                .weight(1f)
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (pct == null) {
                Box(
                    Modifier.weight(1f).height(26.dp).background(color.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) { Text("—", color = C.Muted, fontSize = 12.sp) }
            } else {
                Segment(pct.away, pct.away >= pct.home, color, Alignment.CenterStart, Modifier.weight(pct.away.coerceAtLeast(1).toFloat()))
                Segment(pct.home, pct.home > pct.away, color, Alignment.CenterEnd, Modifier.weight(pct.home.coerceAtLeast(1).toFloat()))
            }
        }
    }
}

@Composable
private fun Segment(value: Int, favorite: Boolean, color: Color, align: Alignment, modifier: Modifier) {
    Box(
        modifier
            .widthIn(min = 40.dp)
            .height(26.dp)
            .background(if (favorite) color else color.copy(alpha = 0.2f))
            .padding(horizontal = 8.dp),
        contentAlignment = align,
    ) {
        Text("$value%", color = if (favorite) C.Dark else C.TextSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
