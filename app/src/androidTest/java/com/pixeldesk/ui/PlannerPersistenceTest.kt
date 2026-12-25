package com.pixeldesk.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.pixeldesk.planner.DeskTask
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class PlannerPersistenceTest {
    @Test fun editCompleteReloadAndRemove() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val model = PlannerModel(app)
        val day = LocalDate.of(2026, 12, 24)
        val task = DeskTask(UUID.randomUUID().toString(), "Estudar", "QA", day, true)
        try {
            model.save(task)
            val changed = task.copy(title = "Revisar").toggle(day)
            model.save(changed)
            val loaded = PlannerModel(app).tasks.single { it.id == task.id }
            assertEquals(changed, loaded)
            assertFalse(day.plusWeeks(1) in loaded.completed)
        } finally {
            model.save(task, remove = true)
        }
        assertFalse(PlannerModel(app).tasks.any { it.id == task.id })
    }

    @Test fun categoryChangesPreserveTasks() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val model = PlannerModel(app)
        val id = UUID.randomUUID().toString().take(12)
        val task = DeskTask(id, "Tarefa", id, LocalDate.now(), false)
        try {
            assertTrue(model.changeCategory(null, id))
            assertFalse(model.changeCategory(null, id.uppercase()))
            model.save(task)
            assertTrue(model.changeCategory(id, "novo$id"))
            assertEquals("novo$id", PlannerModel(app).tasks.single { it.id == id }.category)
            assertTrue(model.changeCategory("novo$id", ""))
            assertEquals("", PlannerModel(app).tasks.single { it.id == id }.category)
        } finally {
            model.save(task, true)
            model.changeCategory(id, "")
            model.changeCategory("novo$id", "")
        }
    }
}
