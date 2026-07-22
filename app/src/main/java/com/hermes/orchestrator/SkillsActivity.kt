package com.hermes.orchestrator

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.net.URL
import java.net.URLEncoder

class SkillsActivity : AppCompatActivity() {

    private lateinit var skillsList: TextView
    private lateinit var searchInput: EditText
    private lateinit var searchBtn: Button
    private lateinit var loadBtn: Button
    private val mainHandler = Handler(Looper.getMainLooper())
    private val baseUrl = "http://2.25.189.57:8000"

    private val builtinSkills = listOf(
        "hermes-agent" to "Configure, extend, or contribute to Hermes Agent",
        "hermes-swarm" to "Create coordinated multi-agent swarms",
        "claude-code" to "Claude Code integration",
        "codex" to "OpenAI Codex integration",
        "opencode" to "OpenCode integration",
        "github" to "GitHub integration tools",
        "google-workspace" to "Google Workspace integration",
        "notion" to "Notion integration",
        "obsidian" to "Obsidian note-taking",
        "arxiv" to "Academic paper research",
        "youtube-content" to "YouTube content tools",
        "himalaya" to "Email client integration",
        "xurl" to "Social media integration",
        "godmode" to "God mode prompt engineering",
        "self-improvement-loop" to "Agent self-improvement",
        "plan" to "Project planning tools",
        "systematic-debugging" to "Systematic debugging approach",
        "test-driven-development" to "TDD methodology",
        "research-paper-writing" to "Research paper writing tools"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_skills)

        skillsList = findViewById(R.id.skillsList)
        searchInput = findViewById(R.id.searchInput)
        searchBtn = findViewById(R.id.searchBtn)
        loadBtn = findViewById(R.id.loadBtn)

        searchBtn.setOnClickListener { searchSkills() }
        loadBtn.setOnClickListener { loadSkill() }

        displayBuiltinSkills()
    }

    private fun displayBuiltinSkills() {
        val sb = StringBuilder()
        sb.appendLine("=== Builtin Skills ===")
        sb.appendLine()
        builtinSkills.forEach { (name, desc) ->
            sb.appendLine("  • $name")
            sb.appendLine("    $desc")
            sb.appendLine()
        }
        sb.appendLine("=== Search Hub ===")
        sb.appendLine("Use search to find more skills from Hermes Hub")
        skillsList.text = sb.toString()
    }

    private fun searchSkills() {
        val query = searchInput.text.toString().trim()
        if (query.isEmpty()) return

        searchBtn.isEnabled = false
        skillsList.text = "Searching..."

        Thread {
            try {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val url = URL("$baseUrl/hermes/skills search $encoded")
                val conn = url.openConnection()
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                val response = conn.inputStream.bufferedReader().readText().trim()

                val parsed = try {
                    org.json.JSONObject(response).optString("result", response)
                } catch (e: Exception) {
                    response
                }

                mainHandler.post {
                    skillsList.text = parsed
                    searchBtn.isEnabled = true
                }
            } catch (e: Exception) {
                mainHandler.post {
                    skillsList.text = "Search error: ${e.message}"
                    searchBtn.isEnabled = true
                }
            }
        }.start()
    }

    private fun loadSkill() {
        val skillName = searchInput.text.toString().trim()
        if (skillName.isEmpty()) return

        loadBtn.isEnabled = false
        skillsList.text = "Loading skill: $skillName..."

        Thread {
            try {
                val encoded = URLEncoder.encode("load $skillName", "UTF-8")
                val url = URL("$baseUrl/hermes/$encoded")
                val conn = url.openConnection()
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                val response = conn.inputStream.bufferedReader().readText().trim()

                val parsed = try {
                    org.json.JSONObject(response).optString("result", response)
                } catch (e: Exception) {
                    response
                }

                mainHandler.post {
                    skillsList.text = parsed
                    loadBtn.isEnabled = true
                }
            } catch (e: Exception) {
                mainHandler.post {
                    skillsList.text = "Load error: ${e.message}"
                    loadBtn.isEnabled = true
                }
            }
        }.start()
    }
}
