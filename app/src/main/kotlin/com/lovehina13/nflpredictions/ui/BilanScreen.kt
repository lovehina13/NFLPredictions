package com.lovehina13.nflpredictions.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovehina13.nflpredictions.core.AppData
import com.lovehina13.nflpredictions.core.Score
import com.lovehina13.nflpredictions.core.Scoring

@Composable
fun BilanScreen(data: AppData) {
    val byWeek = Scoring.byWeek(data)
    val total = Scoring.season(data)
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)) {
            Text("Bilan", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Saison ${data.seasonYear} · bons pronostics sur les matchs terminés", color = C.Muted, fontSize = 12.sp)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card {
                Text("CUMUL SAISON", color = C.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                TotalRow("Moi", C.Blue, total.me)
                TotalRow("ESPN", C.Espn, total.espn)
                TotalRow("FPI", C.Fpi, total.fpi)
                TotalRow("IA", C.Ia, total.ai)
            }
            Card {
                Text("PAR SEMAINE", color = C.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth()) {
                    Cell("Semaine", C.Muted, TextAlign.Start, 1.2f)
                    Cell("Moi", C.Blue, TextAlign.Center, 1f, bold = true)
                    Cell("ESPN", C.Espn, TextAlign.Center, 1f, bold = true)
                    Cell("FPI", C.Fpi, TextAlign.Center, 1f, bold = true)
                    Cell("IA", C.Ia, TextAlign.Center, 1f, bold = true)
                }
                if (byWeek.isEmpty()) {
                    Text("Aucun match terminé pour le moment.", color = C.Muted, fontSize = 13.sp)
                }
                for ((week, t) in byWeek) {
                    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cell("S$week", C.Text, TextAlign.Start, 1.2f, bold = true)
                        Cell(fmt(t.me), C.Text, TextAlign.Center, 1f, bold = true)
                        Cell(fmt(t.espn), C.Text, TextAlign.Center, 1f, bold = true)
                        Cell(fmt(t.fpi), C.Text, TextAlign.Center, 1f, bold = true)
                        Cell(fmt(t.ai), C.Text, TextAlign.Center, 1f, bold = true)
                    }
                }
            }
            Text(
                "Un favori ESPN, FPI ou IA = l'équipe au pourcentage le plus élevé. L'IA n'est comptée que sur les matchs qu'elle a analysés avant le coup d'envoi.",
                color = C.Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

private fun fmt(s: Score) = if (s.total == 0) "–" else "${s.good}/${s.total}"

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card)
            .border(1.dp, C.Border, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Cell(
    text: String, color: Color, align: TextAlign, weight: Float, bold: Boolean = false,
) {
    Text(
        text, color = color, fontSize = if (bold) 15.sp else 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = align, modifier = Modifier.weight(weight),
    )
}

@Composable
private fun TotalRow(label: String, color: Color, s: Score) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(label, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (s.total == 0) "–" else "${s.good} / ${s.total} · ${s.percent}%",
                color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            )
        }
        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF252D3C))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(s.percent / 100f).background(color))
        }
    }
}
