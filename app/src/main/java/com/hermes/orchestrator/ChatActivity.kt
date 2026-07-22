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

class ChatActivity : AppCompatActivity() {

    private lateinit var chatLog: TextView
    private lateinit var queryInput: EditText
    private lateinit var sendBtn: Button
    private lateinit var modelLabel: TextView
    private val mainHandler = Handler(Looper.getMainLooper())
    private val baseUrl = "http://2.25.189.57:8000"
    private val chatHistory = StringBuilder()
    private var currentModel = "google/gemma-4-26b-a4b-it:free"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        chatLog = findViewById(R.id.chatLog)
        queryInput = findViewById(R.id.queryInput)
        sendBtn = findViewById(R.id.sendBtn)
        modelLabel = findViewById(R.id.modelLabel)

        currentModel = intent.getStringExtra("model") ?: currentModel
        modelLabel.text = "Model: $currentModel"

        sendBtn.setOnClickListener { sendQuery() }
        appendChat("System", "Ask Hermes anything.\nModel: $currentModel")
    }

    private fun sendQuery() {
        val query = queryInput.text.toString().trim()
        if (query.isEmpty()) return

        queryInput.text.clear()
        sendBtn.isEnabled = false
        appendChat("You", query)
        appendChat("Hermes", "Thinking...")

        Thread {
            try {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val url = URL("$baseUrl/hermes/$encoded")
                val conn = url.openConnection()
                conn.connectTimeout = 30000
                conn.readTimeout = 30000
                val response = conn.inputStream.bufferedReader().readText().trim()

                val parsed = try {
                    val obj = org.json.JSONObject(response)
                    obj.optString("result", response)
                } catch (e: Exception) { response }

                mainHandler.post {
                    removeLastLine()
                    appendChat("Hermes", parsed)
                    sendBtn.isEnabled = true
                }
            } catch (e: Exception) {
                mainHandler.post {
                    removeLastLine()
                    appendChat("Hermes", "Error: ${e.message}")
                    sendBtn.isEnabled = true
                }
            }
        }.start()
    }

    private fun appendChat(sender: String, msg: String) {
        chatHistory.append("\n$sender: $msg\n")
        chatLog.text = chatHistory.toString()
        val sv = findViewById<ScrollView>(R.id.chatScroll)
        sv.post { sv.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun removeLastLine() {
        val lines = chatHistory.lines().toMutableList()
        if (lines.size > 1) {
            lines.removeAt(lines.size - 1)
            lines.removeAt(lines.size - 1)
            chatHistory.clear()
            chatHistory.append(lines.joinToString("\n"))
            chatLog.text = chatHistory.toString()
        }
    }
}
