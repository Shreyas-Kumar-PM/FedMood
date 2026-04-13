package com.example.fedmood.activities

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.fedmood.R
import com.example.fedmood.SessionManager
import com.example.fedmood.ml.GeminiChatEngine
import kotlinx.coroutines.launch

class ChatActivity : AppCompatActivity() {

    private val messages = mutableListOf<ChatMessage>()
    private lateinit var adapter: ChatAdapter
    private val aiEngine = GeminiChatEngine()
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Initialize Session Manager
        session = SessionManager(this)

        // 2. Security Check: Ensure user is logged in
        if (session.getUserId() == -1) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_chat)

        val recyclerView = findViewById<RecyclerView>(R.id.chatRecyclerView)
        val editMessage = findViewById<EditText>(R.id.editMessage)
        val btnSend = findViewById<ImageButton>(R.id.btnSend)

        // 3. Initialize UI Components
        adapter = ChatAdapter(messages)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Welcome message
        addBotMessage("Hello! I'm the FedMood AI. I'm here to support your mental health journey. How are you feeling right now?")

        btnSend.setOnClickListener {
            val userText = editMessage.text.toString().trim()
            if (userText.isNotEmpty()) {
                addUserMessage(userText)
                editMessage.text.clear()

                // AI Response handling
                lifecycleScope.launch {
                    try {
                        val aiResponse = aiEngine.getResponse(userText)
                        addBotMessage(aiResponse ?: "I'm having a bit of trouble connecting. Let's try that again.")
                    } catch (e: Exception) {
                        addBotMessage("Oops! My neural circuits are a bit tangled. Please try again in a moment.")
                    }
                }
            }
        }
    }

    private fun addUserMessage(text: String) {
        messages.add(ChatMessage(text, true))
        adapter.notifyItemInserted(messages.size - 1)
        scrollToBottom()
    }

    private fun addBotMessage(text: String) {
        messages.add(ChatMessage(text, false))
        adapter.notifyItemInserted(messages.size - 1)
        scrollToBottom()
    }

    private fun scrollToBottom() {
        val recyclerView = findViewById<RecyclerView>(R.id.chatRecyclerView)
        if (messages.isNotEmpty()) {
            recyclerView.post {
                recyclerView.smoothScrollToPosition(messages.size - 1)
            }
        }
    }
}