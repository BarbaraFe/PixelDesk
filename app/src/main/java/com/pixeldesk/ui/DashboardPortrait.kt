package com.pixeldesk.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun PortraitPanel(
    face: @Composable () -> Unit,
    agenda: @Composable () -> Unit,
    tasks: @Composable () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().weight(1.65f), contentAlignment = Alignment.Center) { face() }
        Rule()
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { agenda() }
        Rule()
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { tasks() }
    }
}
