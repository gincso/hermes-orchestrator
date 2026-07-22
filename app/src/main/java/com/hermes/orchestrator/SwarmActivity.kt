package com.hermes.orchestrator

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class SwarmActivity : AppCompatActivity() {

    private lateinit var boardSpinner: Spinner
    private lateinit var goalInput: EditText
    private lateinit var taskTitleInput: EditText
    private lateinit var taskBodyInput: EditText
    private lateinit var selectWorkersBtn: Button
    private lateinit var selectedWorkersView: TextView
    private lateinit var createSwarmBtn: Button
    private lateinit var createTaskBtn: Button
    private lateinit var listTasksBtn: Button
    private lateinit var decomposeBtn: Button
    private lateinit var orchStatusBtn: Button
    private lateinit var outputView: TextView
    private lateinit var boardNameInput: EditText
    private lateinit var createBoardBtn: Button
    private lateinit var verifierSpinner: Spinner
    private lateinit var synthSpinner: Spinner
    private val mainHandler = Handler(Looper.getMainLooper())
    private val baseUrl = "http://2.25.189.57:8000"
    private var boards = listOf("default")
    private var allProfiles = listOf("default")
    private var selectedWorkers = mutableListOf<String>()
    private var selectedWorkerNames = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_swarm)

        title = "Swarm & Orchestrator"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        boardSpinner = findViewById(R.id.boardSpinner)
        goalInput = findViewById(R.id.goalInput)
        taskTitleInput = findViewById(R.id.taskTitleInput)
        taskBodyInput = findViewById(R.id.taskBodyInput)
        selectWorkersBtn = findViewById(R.id.selectWorkersBtn)
        selectedWorkersView = findViewById(R.id.selectedWorkersView)
        createSwarmBtn = findViewById(R.id.createSwarmBtn)
        createTaskBtn = findViewById(R.id.createTaskBtn)
        listTasksBtn = findViewById(R.id.listTasksBtn)
        decomposeBtn = findViewById(R.id.decomposeBtn)
        orchStatusBtn = findViewById(R.id.orchStatusBtn)
        outputView = findViewById(R.id.outputView)
        boardNameInput = findViewById(R.id.boardNameInput)
        createBoardBtn = findViewById(R.id.createBoardBtn)
        verifierSpinner = findViewById(R.id.verifierSpinner)
        synthSpinner = findViewById(R.id.synthSpinner)

        selectWorkersBtn.setOnClickListener { showWorkerPicker() }
        createSwarmBtn.setOnClickListener { createSwarm() }
        createTaskBtn.setOnClickListener { createTask() }
        listTasksBtn.setOnClickListener { listTasks() }
        decomposeBtn.setOnClickListener { decomposeTasks() }
        orchStatusBtn.setOnClickListener { orchestratorStatus() }
        createBoardBtn.setOnClickListener { createBoard() }

        refreshBoards()
        fetchProfiles()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun fetchProfiles() {
        Thread {
            try {
                val conn = URL("$baseUrl/profiles").openConnection()
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                val resp = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(resp)
                val arr = json.optJSONArray("profiles") ?: JSONArray()
                val profiles = mutableListOf("default")
                for (i in 0 until arr.length()) {
                    val p = arr.optString(i, "")
                    if (p.isNotEmpty()) profiles.add(p)
                }
                allProfiles = profiles.distinct()
                mainHandler.post {
                    verifierSpinner.adapter = ArrayAdapter(this@SwarmActivity, android.R.layout.simple_spinner_item, allProfiles).apply {
                        setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    }
                    synthSpinner.adapter = ArrayAdapter(this@SwarmActivity, android.R.layout.simple_spinner_item, allProfiles).apply {
                        setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    }
                }
            } catch (e: Exception) {
                mainHandler.post { outputView.text = "Profile error: ${e.message}" }
            }
        }.start()
    }

    private fun showWorkerPicker() {
        val profiles = allProfiles.toTypedArray()
        val checked = BooleanArray(profiles.size) { i ->
            selectedWorkerNames.contains(profiles[i])
        }

        AlertDialog.Builder(this)
            .setTitle("Select Workers")
            .setMultiChoiceItems(profiles, checked) { _, which, isChecked ->
                if (isChecked) {
                    if (!selectedWorkerNames.contains(profiles[which])) {
                        selectedWorkerNames.add(profiles[which])
                        selectedWorkers.add("${profiles[which]}:Worker:general")
                    }
                } else {
                    val idx = selectedWorkerNames.indexOf(profiles[which])
                    if (idx >= 0) {
                        selectedWorkerNames.removeAt(idx)
                        selectedWorkers.removeAt(idx)
                    }
                }
            }
            .setPositiveButton("OK") { _, _ ->
                updateWorkersDisplay()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateWorkersDisplay() {
        if (selectedWorkerNames.isEmpty()) {
            selectedWorkersView.text = "No workers selected (will use default)"
            selectWorkersBtn.text = "Tap to select workers"
        } else {
            selectedWorkersView.text = selectedWorkerNames.joinToString(", ")
            selectWorkersBtn.text = "${selectedWorkerNames.size} worker(s) selected"
        }
    }

    private fun refreshBoards() {
        Thread {
            try {
                val conn = URL("$baseUrl/swarms").openConnection()
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                val resp = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(resp)
                val arr = json.optJSONArray("boards") ?: JSONArray()
                boards = mutableListOf("default")
                for (i in 0 until arr.length()) {
                    val b = arr.optJSONObject(i)
                    if (b != null) boards = boards + b.optString("slug", "")
                }
                mainHandler.post {
                    boardSpinner.adapter = ArrayAdapter(this@SwarmActivity, android.R.layout.simple_spinner_item, boards.distinct()).apply {
                        setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    }
                }
            } catch (e: Exception) {
                mainHandler.post { outputView.text = "Board error: ${e.message}" }
            }
        }.start()
    }

    private fun getSelectedBoard(): String {
        return if (boardSpinner.selectedItemPosition >= 0 && boardSpinner.selectedItemPosition < boards.size)
            boards[boardSpinner.selectedItemPosition] else "default"
    }

    private fun createSwarm() {
        val goal = goalInput.text.toString().trim()
        if (goal.isEmpty()) { outputView.text = "Enter a swarm goal"; return }

        outputView.text = "Creating swarm..."
        createSwarmBtn.isEnabled = false

        Thread {
            try {
                val workers = if (selectedWorkers.isEmpty())
                    listOf("default:Worker:general") else selectedWorkers.toList()

                val verifier = if (verifierSpinner.selectedItemPosition >= 0)
                    allProfiles[verifierSpinner.selectedItemPosition] else "default"
                val synthesizer = if (synthSpinner.selectedItemPosition >= 0)
                    allProfiles[synthSpinner.selectedItemPosition] else "default"

                val body = JSONObject().apply {
                    put("goal", goal)
                    put("workers", JSONArray(workers))
                    put("verifier", verifier)
                    put("synthesizer", synthesizer)
                    put("board", getSelectedBoard())
                }

                val conn = URL("$baseUrl/swarms").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 25000
                conn.readTimeout = 25000
                conn.outputStream.write(body.toString().toByteArray())
                val resp = conn.inputStream.bufferedReader().readText()
                val parsed = try { JSONObject(resp).toString(2) } catch (e: Exception) { resp }
                mainHandler.post { outputView.text = parsed; createSwarmBtn.isEnabled = true }
                refreshBoards()
            } catch (e: Exception) {
                mainHandler.post { outputView.text = "Swarm error: ${e.message}"; createSwarmBtn.isEnabled = true }
            }
        }.start()
    }

    private fun createTask() {
        val title = taskTitleInput.text.toString().trim()
        if (title.isEmpty()) { outputView.text = "Enter a task title"; return }

        outputView.text = "Creating task..."
        createTaskBtn.isEnabled = false

        Thread {
            try {
                val body = JSONObject().apply {
                    put("title", title)
                    put("body", taskBodyInput.text.toString().trim())
                    put("board", getSelectedBoard())
                    put("triage", false)
                }

                val conn = URL("$baseUrl/swarm/task").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                conn.outputStream.write(body.toString().toByteArray())
                val resp = conn.inputStream.bufferedReader().readText()
                val parsed = try { JSONObject(resp).toString(2) } catch (e: Exception) { resp }
                mainHandler.post { outputView.text = parsed; createTaskBtn.isEnabled = true }
            } catch (e: Exception) {
                mainHandler.post { outputView.text = "Task error: ${e.message}"; createTaskBtn.isEnabled = true }
            }
        }.start()
    }

    private fun listTasks() {
        outputView.text = "Loading tasks..."
        listTasksBtn.isEnabled = false

        Thread {
            try {
                val body = JSONObject().apply {
                    put("board", getSelectedBoard())
                    put("status", "")
                }

                val conn = URL("$baseUrl/swarm/tasks").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.outputStream.write(body.toString().toByteArray())
                val resp = conn.inputStream.bufferedReader().readText()
                val parsed = try { JSONObject(resp).toString(2) } catch (e: Exception) { resp }
                mainHandler.post { outputView.text = parsed; listTasksBtn.isEnabled = true }
            } catch (e: Exception) {
                mainHandler.post { outputView.text = "List error: ${e.message}"; listTasksBtn.isEnabled = true }
            }
        }.start()
    }

    private fun decomposeTasks() {
        val title = taskTitleInput.text.toString().trim()
        if (title.isEmpty()) { outputView.text = "Enter a task title first"; return }

        outputView.text = "Decomposing task..."
        decomposeBtn.isEnabled = false

        Thread {
            try {
                val body = JSONObject().apply {
                    put("title", title)
                    put("body", taskBodyInput.text.toString().trim())
                    put("board", getSelectedBoard())
                    put("decompose", true)
                }

                val conn = URL("$baseUrl/swarm/task").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 60000
                conn.readTimeout = 60000
                conn.outputStream.write(body.toString().toByteArray())
                val resp = conn.inputStream.bufferedReader().readText()
                val parsed = try { JSONObject(resp).toString(2) } catch (e: Exception) { resp }
                mainHandler.post { outputView.text = parsed; decomposeBtn.isEnabled = true }
            } catch (e: Exception) {
                mainHandler.post { outputView.text = "Decompose error: ${e.message}"; decomposeBtn.isEnabled = true }
            }
        }.start()
    }

    private fun orchestratorStatus() {
        outputView.text = "Getting orchestrator status..."
        orchStatusBtn.isEnabled = false

        Thread {
            try {
                val conn = URL("$baseUrl/orchestrator").openConnection()
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                val resp = conn.inputStream.bufferedReader().readText()
                val parsed = try { JSONObject(resp).toString(2) } catch (e: Exception) { resp }
                mainHandler.post { outputView.text = parsed; orchStatusBtn.isEnabled = true }
            } catch (e: Exception) {
                mainHandler.post { outputView.text = "Orchestrator error: ${e.message}"; orchStatusBtn.isEnabled = true }
            }
        }.start()
    }

    private fun createBoard() {
        val name = boardNameInput.text.toString().trim()
        if (name.isEmpty()) { outputView.text = "Enter a board name"; return }

        outputView.text = "Creating board..."
        createBoardBtn.isEnabled = false

        Thread {
            try {
                val body = JSONObject().apply {
                    put("action", "create")
                    put("name", name)
                }

                val conn = URL("$baseUrl/swarm/boards").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.outputStream.write(body.toString().toByteArray())
                val resp = conn.inputStream.bufferedReader().readText()
                val parsed = try { JSONObject(resp).toString(2) } catch (e: Exception) { resp }
                mainHandler.post {
                    outputView.text = "Board created: $name"
                    createBoardBtn.isEnabled = true
                }
                refreshBoards()
            } catch (e: Exception) {
                mainHandler.post { outputView.text = "Board error: ${e.message}"; createBoardBtn.isEnabled = true }
            }
        }.start()
    }

    @Deprecated("Use OnBackPressedCallback")
    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}
