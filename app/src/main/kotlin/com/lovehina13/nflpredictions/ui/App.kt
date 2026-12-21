package com.lovehina13.nflpredictions.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

@Composable
fun App(vm: MainViewModel = viewModel()) {
    val data by vm.data.collectAsState()
    val ui by vm.ui.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    // Actif uniquement quand l'application est au premier plan.
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                vm.updateScores()
                delay(5 * 60 * 1000L)
            }
        }
    }

    if (ui.showSettings) {
        SettingsScreen(onBack = { vm.openSettings(false) })
        return
    }

    Scaffold(
        containerColor = C.Bg,
        bottomBar = {
            NavigationBar(containerColor = C.TabBar) {
                val colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = C.BlueSoft, selectedTextColor = C.BlueSoft,
                    unselectedIconColor = C.Muted, unselectedTextColor = C.Muted,
                    indicatorColor = Color(0xFF1B2740),
                )
                NavigationBarItem(
                    selected = tab == 0, onClick = { tab = 0 }, colors = colors,
                    icon = { Icon(Icons.Filled.DateRange, null) }, label = { Text("Semaine") },
                )
                NavigationBarItem(
                    selected = tab == 1, onClick = { tab = 1 }, colors = colors,
                    icon = { Icon(Icons.AutoMirrored.Filled.List, null) }, label = { Text("Bilan") },
                )
            }
        },
    ) { inner ->
        androidx.compose.foundation.layout.Box(Modifier.padding(inner)) {
            if (tab == 0) WeekScreen(vm, data, ui) else BilanScreen(data)
        }
    }
}
