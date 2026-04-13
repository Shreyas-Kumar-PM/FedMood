package com.example.fedmood.activities

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fedmood.R
import com.example.fedmood.SessionManager
import com.example.fedmood.data.AppDatabase
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class HistoryActivity : AppCompatActivity() {

    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        // 1. Initialize Session and Database
        session = SessionManager(this)
        val db = AppDatabase.getDatabase(this)
        val currentUserId = session.getUserId()

        val historyText = findViewById<TextView>(R.id.historyListText)
        val btnClear = findViewById<MaterialButton>(R.id.btnClearHistory)

        // Security Check: Redirect if session is lost
        if (currentUserId == -1) {
            Toast.makeText(this, "Session expired. Please login.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // 2. Listen for user-specific data updates
        lifecycleScope.launch {
            // Updated to use the userId-filtered flow
            db.biomarkerDao().getAllBiomarkers(currentUserId).collect { biomarkers ->
                if (biomarkers.isEmpty()) {
                    historyText.text = "No history found.\n\nYour privacy is protected. Data logged stays strictly on this device."
                } else {
                    val display = StringBuilder()
                    biomarkers.forEach {
                        display.append("● Mood: ${it.moodScore}/10\n")
                        display.append("  Sleep: ${it.sleepHours}h | Steps: ${it.stepCount}\n")
                        display.append("  --------------------------\n")
                    }
                    historyText.text = display.toString()
                }
            }
        }

        // 3. Scoped Delete Functionality
        btnClear.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Clear Your History?")
                .setMessage("This will permanently delete your local logs. Your personal AI baseline will reset.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ ->
                    lifecycleScope.launch {
                        // Updated to only delete logs belonging to the current user
                        db.biomarkerDao().deleteAllBiomarkers(currentUserId)
                        Toast.makeText(this@HistoryActivity, "Local history purged.", Toast.LENGTH_SHORT).show()
                    }
                }
                .show()
        }
    }
}