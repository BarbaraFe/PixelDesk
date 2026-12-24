package com.pixeldesk.ui

import android.app.Application
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldesk.planner.DeskTask
import com.pixeldesk.ui.theme.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

private fun encode(tasks: List<DeskTask>): String = JSONArray().apply {
    tasks.forEach { task ->
        put(JSONObject().put("id", task.id).put("title", task.title)
            .put("category", task.category).put("start", task.start.toString())
            .put("weekly", task.weekly).put("done", JSONArray(task.completed.map { it.toString() })))
    }
}.toString()

private fun decode(raw: String): List<DeskTask> {
    val data = JSONArray(raw)
    return List(data.length()) { index ->
        val obj = data.getJSONObject(index)
        val done = obj.getJSONArray("done")
        DeskTask(obj.getString("id"), obj.getString("title"), obj.getString("category"),
            LocalDate.parse(obj.getString("start")), obj.getBoolean("weekly"),
            List(done.length()) { LocalDate.parse(done.getString(it)) }.toSet())
    }
}

class PlannerModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("planner", Context.MODE_PRIVATE)
    private val initial = runCatching { decode(prefs.getString("tasks", "[]") ?: "[]") }
    var tasks by mutableStateOf(initial.getOrDefault(emptyList()))
        private set
    val loadFailed = initial.isFailure
    var selected by mutableStateOf<LocalDate?>(null)
    var draft by mutableStateOf<DeskTask?>(null)
    var deleting by mutableStateOf(false)

    fun save(item: DeskTask, remove: Boolean = false) {
        if (loadFailed) return
        val updated = when {
            remove -> tasks.filterNot { it.id == item.id }
            tasks.any { it.id == item.id } -> tasks.map { if (it.id == item.id) item else it }
            else -> tasks + item
        }
        prefs.edit().putString("tasks", encode(updated)).apply()
        tasks = updated
    }
}

@Composable
internal fun PlannerSection(nowMillis: Long, model: PlannerModel = viewModel()) {
    val today = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    val items = model.tasks.filter { it.occursOn(today) }
    if (model.loadFailed) {
        Text("Não foi possível ler as tarefas salvas", color = PixelRed)
        return
    }
    TextButton(onClick = { model.selected = today }) {
        Text("TAREFAS   ${items.count { today in it.completed }}/${items.size}   +", color = PixelAmber)
    }
    items.take(3).forEach { TaskRow(it, today, model) { model.selected = today } }
}

@Composable
private fun TaskRow(task: DeskTask, date: LocalDate, model: PlannerModel, open: () -> Unit) {
    val done = date in task.completed
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = done, onCheckedChange = { model.save(task.toggle(date)) })
        Column(Modifier.weight(1f).clickable(onClick = open).padding(vertical = 8.dp)) {
            Text(task.title, color = if (done) PixelTextSecondary else PixelTextPrimary,
                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None)
            val detail = listOfNotNull(task.category.takeIf { it.isNotBlank() },
                if (task.weekly) "Semanal" else null).joinToString(" · ")
            if (detail.isNotEmpty()) Text(detail, color = PixelTextSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun PlannerDialog(model: PlannerModel = viewModel()) {
    val date = model.selected ?: return
    val draft = model.draft
    val existing = draft != null && model.tasks.any { it.id == draft.id }
    fun back() {
        when {
            model.deleting -> model.deleting = false
            draft != null -> model.draft = null
            else -> model.selected = null
        }
    }
    AlertDialog(
        onDismissRequest = { back() },
        containerColor = PixelBackground,
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    model.deleting && draft != null ->
                        Text(if (draft.weekly) "Excluir a série inteira e seu histórico?" else "Excluir esta tarefa?")
                    draft != null -> {
                        Text(if (existing) "Editar tarefa" else "Nova tarefa", color = PixelAmber)
                        OutlinedTextField(draft.title, { model.draft = draft.copy(title = it.take(100)) },
                            singleLine = true, label = { Text("Tarefa") })
                        OutlinedTextField(draft.category, { model.draft = draft.copy(category = it.take(32)) },
                            singleLine = true, label = { Text("Categoria") })
                        if (!existing) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(draft.weekly, { model.draft = draft.copy(weekly = it) })
                                Text("Repetir toda semana")
                            }
                        } else {
                            if (draft.weekly) Text("A edição vale para toda a série.")
                            TextButton(onClick = { model.deleting = true }) { Text("Excluir", color = PixelRed) }
                        }
                    }
                    else -> {
                        val monday = date.minusDays(date.dayOfWeek.value - 1L)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton({ model.selected = date.minusWeeks(1) }) { Text("‹") }
                            Text(date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), color = PixelAmber)
                            TextButton({ model.selected = date.plusWeeks(1) }) { Text("›") }
                        }
                        Row(Modifier.fillMaxWidth()) {
                            "STQQSSD".forEachIndexed { i, label ->
                                val day = monday.plusDays(i.toLong())
                                Text("$label\n${day.dayOfMonth}", Modifier.weight(1f)
                                    .clickable { model.selected = day }.padding(vertical = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    color = if (day == date) PixelAmber else PixelTextSecondary)
                            }
                        }
                        val items = model.tasks.filter { it.occursOn(date) }
                        if (items.isEmpty()) Text("Nenhuma tarefa para este dia.")
                        items.forEach { task -> TaskRow(task, date, model) { model.draft = task } }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = draft == null || draft.title.isNotBlank() || model.deleting,
                onClick = {
                    if (draft == null) model.draft = DeskTask(UUID.randomUUID().toString(), "", "", date, false)
                    else {
                        model.save(draft.copy(title = draft.title.trim(), category = draft.category.trim()), model.deleting)
                        model.deleting = false
                        model.draft = null
                    }
                }) {
                Text(when { model.deleting -> "Excluir"; draft == null -> "+ Tarefa"; else -> "Salvar" })
            }
        },
        dismissButton = { TextButton({ back() }) { Text(if (draft == null) "Fechar" else "Cancelar") } }
    )
}
