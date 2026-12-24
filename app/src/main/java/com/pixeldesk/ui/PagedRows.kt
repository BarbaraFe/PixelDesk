package com.pixeldesk.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pixeldesk.ui.theme.PixelTextSecondary

/** Keep a fixed number of complete rows above the previous / next controls. */
@Composable
internal fun <T> PagedRows(items: List<T>, rowHeight: Int = 50, row: @Composable (T) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val count = ((maxHeight.value - 44) / rowHeight).toInt().coerceAtLeast(1)
        val last = (items.size - 1).coerceAtLeast(0) / count
        var requested by remember(count) { mutableIntStateOf(0) }
        val page = requested.coerceIn(0, last)
        Column {
            items.drop(page * count).take(count).forEach {
                Box(Modifier.fillMaxWidth().height(rowHeight.dp), contentAlignment = Alignment.CenterStart) { row(it) }
            }
            if (last > 0) {
                Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically) {
                    Action("‹", "Página anterior") { requested = if (page == 0) last else page - 1 }
                    DeskText("${page + 1} / ${last + 1}", points = 12, color = PixelTextSecondary)
                    Action("›", "Próxima página") { requested = (page + 1) % (last + 1) }
                }
            }
        }
    }
}
