package com.hermes.orchestrator

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.net.URL
import java.net.URLEncoder

class SessionsActivity : AppCompatActivity() {

    private lateinit var sessionsList: TextView
    private lateinit var refreshBtn: Button
    private lateinit var queryInput: TextView
    private val mainHandler = Handler(Looper.getMainLooper())
    private val baseUrl = "http://2.25.189.57:8000"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sessions)

        sessionsList = findViewById(R.id.sessionsList)
        refreshBtn = findViewById(R.id.refreshBtn)
        queryInput = findViewById(R.id.queryInput)

        refreshBtn.setOnClickListener { loadSessions() }

        loadSessions()
    }

    private fun loadSessions() {
        sessionsList.text = "Loading sessions..."
        refreshBtn.isEnabled = false

        Thread {
            try {
                val url = URL("$baseUrl/hermes/sessions list")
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
                    sessionsList.text = parsed
                    refreshBtn.isEnabled = true
                }
            } catch (e: Exception) {
                mainHandler.post {
                    sessionsList.text = "Error loading sessions: ${e.message}"
                    refreshBtn.isEnabled = true
                }
            }
        }.start()
    }
}
