package com.hermes.orchestrator

import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.net.URL

class SettingsActivity : AppCompatActivity() {

    private lateinit var providerSpinner: Spinner
    private lateinit var apiKeyInput: EditText
    private lateinit var baseUrlInput: EditText
    private lateinit var saveBtn: Button
    private lateinit var testBtn: Button
    private lateinit var statusText: TextView
    private val mainHandler = Handler(Looper.getMainLooper())
    private val baseUrl = "http://2.25.189.57:8000"
    private lateinit var prefs: SharedPreferences

    private val providers = listOf("openrouter", "google", "deepseek", "anthropic", "openai", "nous", "opencode")
    private val providerNames = listOf("OpenRouter", "Google Gemini", "DeepSeek", "Anthropic", "OpenAI", "Nous Portal", "OpenCode Go")
    private val providerUrls = mapOf(
        "openrouter" to "https://openrouter.ai/api/v1",
        "google" to "https://generativelanguage.googleapis.com/v1beta",
        "deepseek" to "https://api.deepseek.com/v1",
        "anthropic" to "https://api.anthropic.com/v1",
        "openai" to "https://api.openai.com/v1",
        "nous" to "https://api.nousresearch.com/v1",
        "opencode" to "https://opencode.ai/zen/go/v1"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        prefs = getSharedPreferences("hermes", MODE_PRIVATE)

        providerSpinner = findViewById(R.id.providerSpinner)
        apiKeyInput = findViewById(R.id.apiKeyInput)
        baseUrlInput = findViewById(R.id.baseUrlInput)
        saveBtn = findViewById(R.id.saveBtn)
        testBtn = findViewById(R.id.testBtn)
        statusText = findViewById(R.id.statusText)

        providerSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, providerNames).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        providerSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, pos: Int, id: Long) {
                val provider = providers[pos]
                apiKeyInput.setText(prefs.getString("api_key_$provider", ""))
                baseUrlInput.setText(providerUrls[provider] ?: "")
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        saveBtn.setOnClickListener { saveApiKey() }
        testBtn.setOnClickListener { testApiKey() }

        fetchProviderStatus()
    }

    private fun fetchProviderStatus() {
        Thread {
            try {
                val conn = URL("$baseUrl/providers").openConnection()
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                val resp = conn.inputStream.bufferedReader().readText()
                val json = org.json.JSONObject(resp)
                val sb = StringBuilder("Configured providers:")
                for (k in json.keys()) {
                    val p = json.getJSONObject(k)
                    if (p.optBoolean("configured")) {
                        sb.append("\n  ✓ ${p.optString("name")}")
                    }
                }
                mainHandler.post {
                    statusText.text = sb.toString()
                }
            } catch (e: Exception) {
                // silently ignore
            }
        }.start()
    }

    private fun saveApiKey() {
        val provider = providers[providerSpinner.selectedItemPosition]
        val key = apiKeyInput.text.toString().trim()
        val url = baseUrlInput.text.toString().trim()

        prefs.edit().putString("api_key_$provider", key).putString("base_url_$provider", url).apply()

        Thread {
            try {
                val conn = URL("$baseUrl/set-api-key").openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.outputStream.write("""{"provider":"$provider","key":"$key"}""".toByteArray())
                val resp = conn.inputStream.bufferedReader().readText()
                mainHandler.post { statusText.text = "✓ Saved: $provider" }
            } catch (e: Exception) {
                mainHandler.post { statusText.text = "Saved locally: ${e.message}" }
            }
        }.start()
    }

    private fun testApiKey() {
        val provider = providers[providerSpinner.selectedItemPosition]
        val key = apiKeyInput.text.toString().trim()

        if (key.isEmpty()) {
            statusText.text = "Enter an API key first"
            return
        }

        statusText.text = "Testing $provider..."
        testBtn.isEnabled = false

        Thread {
            try {
                val model = when (provider) {
                    "openrouter" -> "google/gemma-4-26b-a4b-it:free"
                    "google" -> "gemini-2.0-flash"
                    "deepseek" -> "deepseek-chat"
                    "anthropic" -> "claude-3-haiku-20240307"
                    "openai" -> "gpt-4o-mini"
                    "nous" -> "hermes-3-llama-3.1-70b"
                    "opencode" -> "glm-5-p2"
                    else -> "test"
                }
                val url = providerUrls[provider] ?: ""
                val conn = URL("$url/chat/completions").openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("Authorization", "Bearer $key")
                conn.connectTimeout = 10000
                conn.readTimeout = 10000

                val body = """{"model":"$model","messages":[{"role":"user","content":"hi"}],"max_tokens":5}"""
                conn.outputStream.write(body.toByteArray())

                val code = conn.responseCode
                val resp = conn.inputStream.bufferedReader().readText()

                mainHandler.post {
                    if (code == 200) {
                        statusText.text = "✓ $provider: API key valid!"
                    } else {
                        statusText.text = "✗ $provider: HTTP $code"
                    }
                    testBtn.isEnabled = true
                }
            } catch (e: Exception) {
                mainHandler.post {
                    statusText.text = "✗ ${e::class.simpleName}: ${e.message}"
                    testBtn.isEnabled = true
                }
            }
        }.start()
    }
}
