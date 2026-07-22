package com.hermes.orchestrator

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL

class ProjectsActivity : AppCompatActivity() {

    private lateinit var projectList: LinearLayout
    private lateinit var addBtn: Button
    private lateinit var nameInput: EditText
    private lateinit var statusText: TextView
    private val mainHandler = Handler(Looper.getMainLooper())
    private val baseUrl = "http://2.25.189.57:8000"
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_projects)

        prefs = getSharedPreferences("hermes", MODE_PRIVATE)
        projectList = findViewById(R.id.projectList)
        addBtn = findViewById(R.id.addBtn)
        nameInput = findViewById(R.id.nameInput)
        statusText = findViewById(R.id.statusText)

        addBtn.setOnClickListener { addProject() }
        loadProjects()
    }

    private fun loadProjects() {
        projectList.removeAllViews()
        val projects = getSavedProjects()
        if (projects.isEmpty()) {
            val tv = TextView(this).apply {
                text = "No projects yet. Create one above."
                setTextColor(0xFF808080.toInt())
                setPadding(16, 32, 16, 16)
            }
            projectList.addView(tv)
            return
        }
        projects.forEach { (name, _) ->
            val card = layoutInflater.inflate(R.layout.item_project, projectList, false)
            card.findViewById<TextView>(R.id.projectName).text = name
            card.findViewById<TextView>(R.id.projectDesc).text = "Tap to open kanban board"
            card.setOnClickListener {
                val intent = Intent(this, KanbanActivity::class.java)
                intent.putExtra("project", name)
                startActivity(intent)
            }
            card.setOnLongClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Delete Project")
                    .setMessage("Delete '$name'?")
                    .setPositiveButton("Delete") { _, _ -> deleteProject(name) }
                    .setNegativeButton("Cancel", null)
                    .show()
                true
            }
            projectList.addView(card)
        }
    }

    private fun addProject() {
        val name = nameInput.text.toString().trim()
        if (name.isEmpty()) {
            statusText.text = "Enter a project name"
            return
        }
        val projects = getSavedProjects().toMutableMap()
        if (projects.containsKey(name)) {
            statusText.text = "Project already exists"
            return
        }
        projects[name] = JSONArray().toString()
        saveProjects(projects)
        nameInput.text.clear()
        statusText.text = "✓ Project '$name' created"
        loadProjects()

        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(nameInput.windowToken, 0)
    }

    private fun deleteProject(name: String) {
        val projects = getSavedProjects().toMutableMap()
        projects.remove(name)
        saveProjects(projects)
        statusText.text = "✓ Deleted '$name'"
        loadProjects()
    }

    private fun getSavedProjects(): MutableMap<String, String> {
        val json = prefs.getString("projects", "{}") ?: "{}"
        val obj = try { JSONObject(json) } catch (e: Exception) { JSONObject() }
        val result = mutableMapOf<String, String>()
        for (k in obj.keys()) result[k] = obj.optString(k, "[]")
        return result
    }

    private fun saveProjects(projects: Map<String, String>) {
        val obj = JSONObject()
        projects.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("projects", obj.toString()).apply()
    }
}
