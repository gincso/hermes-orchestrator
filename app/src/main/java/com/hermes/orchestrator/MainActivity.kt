package com.hermes.orchestrator

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.URL

class MainActivity : AppCompatActivity() {

    private lateinit var statusView: TextView
    private lateinit var agentView: TextView
    private lateinit var modelView: TextView
    private lateinit var swarmView: TextView
    private lateinit var providerSpinner: Spinner
    private lateinit var modelSpinner: Spinner
    private lateinit var healthBtn: Button
    private lateinit var swarmBtn: Button
    private lateinit var chatBtn: Button
    private lateinit var skillsBtn: Button
    private lateinit var projectsBtn: Button
    private lateinit var settingsBtn: Button
    private val mainHandler = Handler(Looper.getMainLooper())
    private val baseUrl = "http://2.25.189.57:8000"

    private val providers = listOf("openrouter", "google", "deepseek", "anthropic", "openai", "nous", "opencode")
    private val providerNames = listOf("OpenRouter (Free)", "Google Gemini", "DeepSeek", "Anthropic", "OpenAI", "Nous Portal", "OpenCode Go")

    private val providerModels = mapOf(
        "openrouter" to listOf(
            "nousresearch/hermes-3-llama-3.1-405b:free" to "Hermes 3 405B - Best reasoning",
            "google/gemma-4-31b-it:free" to "Gemma 4 31B - Google latest",
            "google/gemma-4-26b-a4b-it:free" to "Gemma 4 26B - Fast Google",
            "meta-llama/llama-3.3-70b-instruct:free" to "Llama 3.3 70B - Meta",
            "qwen/qwen3-coder:free" to "Qwen3 Coder - Coding",
            "nvidia/nemotron-3-super-120b-a12b:free" to "Nemotron Super 120B",
            "nvidia/nemotron-3-ultra-550b-a55b:free" to "Nemotron Ultra 550B",
            "openai/gpt-oss-20b:free" to "GPT OSS 20B - OpenAI",
            "tencent/hy3:free" to "Tencent HY3",
            "cognitivecomputations/dolphin-mistral-24b-venice-edition:free" to "Dolphin Mistral - Uncensored",
            "cohere/north-mini-code:free" to "Cohere North - Code"
        ),
        "google" to listOf(
            "gemini-2.5-flash" to "Gemini 2.5 Flash - Latest",
            "gemini-2.0-flash" to "Gemini 2.0 Flash",
            "gemini-1.5-flash" to "Gemini 1.5 Flash"
        ),
        "deepseek" to listOf(
            "deepseek-chat" to "DeepSeek Chat - General",
            "deepseek-coder" to "DeepSeek Coder - Code",
            "deepseek-reasoner" to "DeepSeek Reasoner - Math/Logic"
        ),
        "anthropic" to listOf(
            "claude-sonnet-4-20250514" to "Claude Sonnet 4 - Latest",
            "claude-3-haiku-20240307" to "Claude 3 Haiku - Fast"
        ),
        "openai" to listOf(
            "gpt-4o-mini" to "GPT-4o Mini - Fast",
            "gpt-4o" to "GPT-4o - Best",
            "o3-mini" to "O3 Mini - Reasoning"
        ),
        "nous" to listOf(
            "hermes-3-llama-3.1-405b" to "Hermes 3 405B - Local",
            "hermes-3-llama-3.1-70b" to "Hermes 3 70B - Local"
        ),
        "opencode" to listOf(
            "glm-5-p2" to "GLM-5 - ZhipuAI latest",
            "kimi-k2.5" to "Kimi K2.5 - Moonshot",
            "minimax-m2.5" to "MiniMax M2.5"
        )
    )

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences("hermes", MODE_PRIVATE)

        statusView = findViewById(R.id.statusView)
        agentView = findViewById(R.id.agentView)
        modelView = findViewById(R.id.modelView)
        swarmView = findViewById(R.id.swarmView)
        providerSpinner = findViewById(R.id.providerSpinner)
        modelSpinner = findViewById(R.id.modelSpinner)
        healthBtn = findViewById(R.id.healthBtn)
        swarmBtn = findViewById(R.id.swarmBtn)
        chatBtn = findViewById(R.id.chatBtn)
        skillsBtn = findViewById(R.id.skillsBtn)
        projectsBtn = findViewById(R.id.projectsBtn)
        settingsBtn = findViewById(R.id.settingsBtn)

        providerSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, providerNames).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        val savedProvider = prefs.getInt("provider_index", 0)
        if (savedProvider < providers.size) providerSpinner.setSelection(savedProvider)

        loadModelsForProvider(providers[providerSpinner.selectedItemPosition])

        providerSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                prefs.edit().putInt("provider_index", pos).apply()
                loadModelsForProvider(providers[pos])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        healthBtn.setOnClickListener { checkHealth() }
        swarmBtn.setOnClickListener { startActivity(Intent(this, SwarmActivity::class.java)) }
        chatBtn.setOnClickListener {
            val provider = providers[providerSpinner.selectedItemPosition]
            val models = providerModels[provider] ?: emptyList()
            val model = if (modelSpinner.selectedItemPosition < models.size)
                models[modelSpinner.selectedItemPosition].first else ""
            val intent = Intent(this, ChatActivity::class.java)
            intent.putExtra("model", model)
            intent.putExtra("provider", provider)
            startActivity(intent)
        }
        skillsBtn.setOnClickListener { startActivity(Intent(this, SkillsActivity::class.java)) }
        projectsBtn.setOnClickListener { startActivity(Intent(this, ProjectsActivity::class.java)) }
        settingsBtn.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }

        checkHealth()
    }

    private fun loadModelsForProvider(provider: String) {
        val models = providerModels[provider] ?: emptyList()
        val display = models.map { "${it.second}\n${it.first}" }
        modelSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, display).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        modelSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                if (pos < models.size) {
                    val m = models[pos]
                    modelView.text = "Model: ${m.first}\n${m.second}"
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun checkHealth() {
        statusView.text = "Checking..."
        Thread {
            try {
                val ping = URL("$baseUrl/ping").openConnection().let {
                    it.connectTimeout = 8000; it.readTimeout = 8000
                    it.inputStream.bufferedReader().readText().trim()
                }
                mainHandler.post {
                    statusView.text = "✓ Connected ($ping)"
                    agentView.text = "Hermes: Online"
                    swarmView.text = "Swarm API: Ready"
                }
            } catch (e: Exception) {
                mainHandler.post {
                    statusView.text = "✗ ${e::class.simpleName}"
                    agentView.text = "Hermes: Offline"
                    swarmView.text = "Swarm: Offline"
                }
            }
        }.start()
    }

}
