package com.lovehina13.nflpredictions.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.lovehina13.nflpredictions.NflApp
import com.lovehina13.nflpredictions.system.Notifications

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as NflApp
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    BackHandler(onBack = onBack)

    var keyInput by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf(app.keys.hint()) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val notifOk = tick >= 0 && Notifications.canPost(context)
    val exactOk = tick >= 0 && app.scheduler.canScheduleExact()

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = C.Text)
            }
            Text("Paramètres", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Section("Clé API Anthropic") {
                Text(
                    if (hint != null) "Clé enregistrée (chiffrée sur ce téléphone) : $hint" else "Aucune clé enregistrée : l'analyse IA est désactivée.",
                    color = C.Muted, fontSize = 13.sp, lineHeight = 18.sp,
                )
                OutlinedTextField(
                    value = keyInput, onValueChange = { keyInput = it }, singleLine = true,
                    label = { Text("sk-ant-…") }, visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { app.keys.save(keyInput); keyInput = ""; hint = app.keys.hint() }, enabled = keyInput.isNotBlank()) { Text("Enregistrer") }
                    OutlinedButton(onClick = { app.keys.save(null); hint = null }, enabled = hint != null) { Text("Supprimer") }
                }
            }
            Section("Rappels avant les matchs") {
                Status("Notifications", notifOk)
                if (!notifOk) {
                    Button(onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Autoriser les notifications") }
                }
                Status("Alarmes exactes (heure précise du rappel)", exactOk)
                if (!exactOk) {
                    Button(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }) { Text("Autoriser les alarmes") }
                }
                Text(
                    "Sur Samsung, mets aussi l'application en « Non restreinte » : Paramètres, Applications, NFL Predictions, Batterie. Sinon le relevé de cotes 4 h avant peut ne pas se déclencher.",
                    color = C.Muted, fontSize = 12.sp, lineHeight = 17.sp,
                )
                OutlinedButton(onClick = {
                    Notifications.post(
                        context, 1, "Rappel de test",
                        listOf("SF @ LAC : ESPN 84-16 · FPI 86-14 · IA 80-20", "KC @ CIN : ESPN 57-43 · FPI 57-43 · IA 55-45"),
                    )
                }, enabled = notifOk) { Text("Envoyer une notification de test") }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card)
            .border(1.dp, C.Border, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title.uppercase(), color = C.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun Status(label: String, ok: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(if (ok) "Activé" else "À autoriser", color = if (ok) C.Green else C.Red, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
