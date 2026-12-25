package com.pixeldesk.ui

import android.app.Application
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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

    var categories by mutableStateOf(
        (prefs.getStringSet("categories", null)?.toList() ?: tasks.map { it.category })
            .filter { it.isNotBlank() }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
    )
        private set

    fun changeCategory(old: String?, value: String): Boolean {
        val name = value.trim()
        if (name.isEmpty() && old == null || name.length > 32 ||
            categories.any { it != old && it.equals(name, ignoreCase = true) } || loadFailed) return false
        val updated = if (old == null) tasks else tasks.map {
            if (it.category.equals(old, ignoreCase = true)) it.copy(category = name) else it
        }
        val names = (categories.filterNot { it == old } + listOfNotNull(name.takeIf { it.isNotEmpty() }))
            .sortedBy { it.lowercase() }
        prefs.edit().putStringSet("categories", names.toSet()).putString("tasks", encode(updated)).apply()
        categories = names
        tasks = updated
        return true
    }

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
internal fun PlannerSection(nowMillis: Long, active: Boolean, model: PlannerModel = viewModel()) {
    val day = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    val tasks = model.tasks.filter { it.occursOn(day) }
    val pending = tasks.filterNot { day in it.completed }
    Column(Modifier.fillMaxSize().clickable(enabled = active && !model.loadFailed) { model.selected = day },
        verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DeskText("02  /  TAREFAS   ${tasks.size - pending.size}/${tasks.size}", Modifier.weight(1f), 11, PixelAmber)
            Segments(if (tasks.isEmpty()) 0f else 1f - pending.size.toFloat() / tasks.size,
                Modifier.width(56.dp).height(8.dp), 12)
            if (active) DeskText("+", Modifier.padding(start = 10.dp), 17, PixelAmber)
        }
        if (pending.isEmpty()) DeskText(when {
            model.loadFailed -> "Erro ao ler tarefas"
            tasks.isEmpty() -> "Dia livre"
            else -> "Tudo feito!"
        }, points = 15)
        else pending.take(2).forEach {
            DeskText("□  " + it.title, points = 13)
        }
    }
}

@Composable
private fun TaskRow(task: DeskTask, date: LocalDate, model: PlannerModel) {
    val done = date in task.completed
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = done, onCheckedChange = { model.save(task.toggle(date)) })
        Column(Modifier.weight(1f).clickable { model.draft = task }) {
            Text(task.title, color = if (done) PixelTextSecondary else PixelTextPrimary,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None)
            val detail = listOfNotNull(task.category.takeIf { it.isNotBlank() },
                if (task.weekly) "Semanal" else null).joinToString(" · ")
            if (detail.isNotEmpty()) DeskText(detail, points = 11, color = PixelTextSecondary)
        }
        Action("›", "Editar tarefa") { model.draft = task }
    }
}

@Composable
internal fun PlannerDialog(model: PlannerModel = viewModel()) {
    val date = model.selected ?: return
    val draft = model.draft
    val existing = draft != null && model.tasks.any { it.id == draft.id }
    var picking by remember { mutableStateOf(false) }
    fun back() {
        when {
            picking -> picking = false
            model.deleting -> model.deleting = false
            draft != null -> model.draft = null
            else -> model.selected = null
        }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = { back() },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = PixelBackground) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Action("←", "Voltar") { back() }
                    DeskText(when {
                        picking -> "Categoria"
                        draft != null -> if (existing) "Editar tarefa" else "Nova tarefa"
                        else -> date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    }, Modifier.weight(1f), 14)
                    if (draft == null) {
                        Action("‹", "Semana anterior") { model.selected = date.minusWeeks(1) }
                        Action("›", "Próxima semana") { model.selected = date.plusWeeks(1) }
                        TextButton({ model.draft = DeskTask(UUID.randomUUID().toString(), "", "", date, false) }) { Text("+ Tarefa") }
                    } else if (!picking && !model.deleting) {
                        TextButton(onClick = { model.save(draft.copy(title = draft.title.trim())); model.draft = null },
                            enabled = draft.title.isNotBlank()) { Text("Salvar") }
                    }
                }
                when {
                    draft == null -> {
                        val monday = date.minusDays(date.dayOfWeek.value - 1L)
                        Row(Modifier.fillMaxWidth()) {
                            "STQQSSD".forEachIndexed { i, label ->
                                val day = monday.plusDays(i.toLong())
                                Text("$label\n${day.dayOfMonth}", Modifier.weight(1f)
                                    .clickable { model.selected = day }.padding(vertical = 5.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    color = if (day == date) PixelAmber else PixelTextSecondary)
                            }
                        }
                        Rule()
                        val items = model.tasks.filter { it.occursOn(date) }
                        if (items.isEmpty()) Text("Nenhuma tarefa para este dia.", Modifier.padding(12.dp))
                        else key(date) { PagedRows(items, 56) { TaskRow(it, date, model) } }
                    }
                    model.deleting -> {
                        Text(if (draft.weekly) "Excluir a série inteira e seu histórico?" else "Excluir esta tarefa?")
                        TextButton({ model.save(draft, true); model.draft = null; model.deleting = false }) {
                            Text("Excluir", color = PixelRed)
                        }
                    }
                    picking -> {
                        if (model.categories.isEmpty()) Text("Cadastre categorias em Configurações → Categorias.")
                        PagedRows(listOf("") + model.categories) { name ->
                            TextButton({ model.draft = draft.copy(category = name); picking = false },
                                modifier = Modifier.fillMaxWidth()) { DeskText(name.ifBlank { "Sem categoria" }) }
                        }
                    }
                    else -> {
                        OutlinedTextField(draft.title, { model.draft = draft.copy(title = it.take(100)) },
                            Modifier.fillMaxWidth(), singleLine = true, label = { Text("Tarefa") })
                        TextButton({ picking = true }) { DeskText("Categoria · " + draft.category.ifBlank { "Escolher" }, color = PixelAmber) }
                        if (!existing) Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(draft.weekly, { model.draft = draft.copy(weekly = it) })
                            Text("Repetir toda semana")
                        } else Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton({ model.deleting = true }) { Text("Excluir", color = PixelRed) }
                            if (draft.weekly) Text("A edição vale para toda a série.")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CategorySettings(model: PlannerModel = viewModel()) {
    var editing by remember { mutableStateOf<String?>(null) }
    var value by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    fun reset() {
        editing = null
        value = ""
        error = false
        deleting = false
    }
    if (deleting) {
        Text("Remover a categoria “$editing”? As tarefas serão mantidas sem categoria.", color = PixelTextPrimary)
        Row {
            TextButton({ deleting = false }) { Text("Cancelar") }
            TextButton({ model.changeCategory(editing, ""); reset() }) { Text("Remover", color = PixelRed) }
        }
        return
    }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(value, { value = it.take(32); error = false }, Modifier.weight(1f),
            singleLine = true, isError = error, label = { Text(if (editing == null) "Nova categoria" else "Editar") })
        TextButton({
            if (model.changeCategory(editing, value)) { reset(); focus.clearFocus() } else error = true
        }, enabled = value.isNotBlank()) { Text("Salvar") }
        if (editing != null) Action("×", "Cancelar edição") { reset() }
    }
    if (error) Text("Verifique o nome. Categorias repetidas não são permitidas.", color = PixelRed)
    if (model.categories.isEmpty()) DeskText("Nenhuma categoria cadastrada", Modifier.padding(vertical = 14.dp), 12, PixelTextSecondary)
    else PagedRows(model.categories) { name ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            DeskText(name, Modifier.weight(1f))
            TextButton({ editing = name; value = name; error = false }) { Text("Editar") }
            Action("×", "Remover $name") { editing = name; value = name; deleting = true }
        }
    }
}
