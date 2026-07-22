package com.hermes.orchestrator

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject

class KanbanActivity : AppCompatActivity() {

    private lateinit var todoCol: LinearLayout
    private lateinit var progressCol: LinearLayout
    private lateinit var doneCol: LinearLayout
    private lateinit var todoCount: TextView
    private lateinit var progressCount: TextView
    private lateinit var doneCount: TextView
    private lateinit var addBtn: Button
    private lateinit var prefs: SharedPreferences
    private var projectName = ""
    private var tasks = mutableListOf<JSONObject>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_kanban)

        prefs = getSharedPreferences("hermes", MODE_PRIVATE)
        projectName = intent.getStringExtra("project") ?: "Untitled"

        title = projectName
        supportActionBar?.title = projectName
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        todoCol = findViewById(R.id.todoCol)
        progressCol = findViewById(R.id.progressCol)
        doneCol = findViewById(R.id.doneCol)
        todoCount = findViewById(R.id.todoCount)
        progressCount = findViewById(R.id.progressCount)
        doneCount = findViewById(R.id.doneCount)
        addBtn = findViewById(R.id.addBtn)

        addBtn.setOnClickListener { showAddTaskDialog() }
        loadTasks()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun showAddTaskDialog() {
        val input = EditText(this).apply {
            hint = "Task name"
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(this)
            .setTitle("Add Task")
            .setView(input)
            .setPositiveButton("Add") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    addTask(name, "todo")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addTask(name: String, column: String) {
        val task = JSONObject()
        task.put("name", name)
        task.put("column", column)
        task.put("id", System.currentTimeMillis())
        tasks.add(task)
        saveTasks()
        renderBoard()
    }

    private fun moveTask(taskId: Long, newColumn: String) {
        tasks.find { it.optLong("id") == taskId }?.put("column", newColumn)
        saveTasks()
        renderBoard()
    }

    private fun deleteTask(taskId: Long) {
        tasks.removeAll { it.optLong("id") == taskId }
        saveTasks()
        renderBoard()
    }

    private fun loadTasks() {
        tasks.clear()
        val projectsJson = prefs.getString("projects", "{}") ?: "{}"
        val projects = try { JSONObject(projectsJson) } catch (e: Exception) { JSONObject() }
        val tasksJson = projects.optString(projectName, "[]")
        val arr = try { JSONArray(tasksJson) } catch (e: Exception) { JSONArray() }
        for (i in 0 until arr.length()) {
            tasks.add(arr.optJSONObject(i) ?: continue)
        }
        renderBoard()
    }

    private fun saveTasks() {
        val projectsJson = prefs.getString("projects", "{}") ?: "{}"
        val projects = try { JSONObject(projectsJson) } catch (e: Exception) { JSONObject() }
        val arr = JSONArray()
        tasks.forEach { arr.put(it) }
        projects.put(projectName, arr.toString())
        prefs.edit().putString("projects", projects.toString()).apply()
    }

    private fun renderBoard() {
        todoCol.removeAllViews()
        progressCol.removeAllViews()
        doneCol.removeAllViews()

        val todo = tasks.filter { it.optString("column") == "todo" }
        val progress = tasks.filter { it.optString("column") == "progress" }
        val done = tasks.filter { it.optString("column") == "done" }

        todoCount.text = todo.size.toString()
        progressCount.text = progress.size.toString()
        doneCount.text = done.size.toString()

        todo.forEach { todoCol.addView(createTaskCard(it)) }
        progress.forEach { progressCol.addView(createTaskCard(it)) }
        done.forEach { doneCol.addView(createTaskCard(it)) }
    }

    private fun createTaskCard(task: JSONObject): View {
        val card = layoutInflater.inflate(R.layout.item_kanban_task, null)
        card.findViewById<TextView>(R.id.taskName).text = task.optString("name")

        val moveBtn = card.findViewById<Button>(R.id.moveBtn)
        val deleteBtn = card.findViewById<Button>(R.id.deleteBtn)
        val taskId = task.optLong("id")
        val column = task.optString("column")

        when (column) {
            "todo" -> {
                moveBtn.text = "→"
                moveBtn.setOnClickListener { moveTask(taskId, "progress") }
            }
            "progress" -> {
                moveBtn.text = "✓"
                moveBtn.setOnClickListener { moveTask(taskId, "done") }
            }
            "done" -> {
                moveBtn.text = "↩"
                moveBtn.setOnClickListener { moveTask(taskId, "todo") }
            }
        }

        deleteBtn.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Task")
                .setMessage("Delete '${task.optString("name")}'?")
                .setPositiveButton("Delete") { _, _ -> deleteTask(taskId) }
                .setNegativeButton("Cancel", null)
                .show()
        }

        return card
    }

    @Deprecated("Use OnBackPressedCallback")
    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}
