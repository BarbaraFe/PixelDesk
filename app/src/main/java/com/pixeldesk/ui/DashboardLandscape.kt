package com.pixeldesk.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun LandscapePanel(
    face: @Composable () -> Unit,
    agenda: @Composable () -> Unit,
    tasks: @Composable () -> Unit
) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        Box(Modifier.weight(1.1f).fillMaxHeight(), contentAlignment = Alignment.Center) { face() }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { agenda() }
            Rule()
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { tasks() }
        }
    }
}
