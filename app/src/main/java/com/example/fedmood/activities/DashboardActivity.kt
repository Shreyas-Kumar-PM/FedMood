package com.example.fedmood.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.fedmood.R
import com.example.fedmood.SessionManager
import com.google.android.material.card.MaterialCardView

class DashboardActivity : AppCompatActivity() {
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Initialize Session Manager
        session = SessionManager(this)

        // 2. Security Check: If no user is logged in, redirect to Login
        if (session.getUserId() == -1) {
            navigateToLogin()
            return
        }

        // --- 3. SMART PASSIVE MONITORING ---
        // We only update the 'Last Active' time if the gap is small (e.g., < 60 mins).
        // If the gap is large, we preserve it so SleepTrackerActivity can calculate the duration.
        val lastSaved = session.getLastActiveTime()
        val now = System.currentTimeMillis()
        val gapInMinutes = (now - lastSaved) / 60000

        if (gapInMinutes < 60) {
            session.saveLastActiveTime(now)
        }

        setContentView(R.layout.activity_dashboard)

        // --- NAVIGATION HANDLERS ---

        // Smart Insights / Prediction
        findViewById<MaterialCardView>(R.id.cardSmartInsights).setOnClickListener {
            startActivity(Intent(this, PredictionActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardInsights).setOnClickListener {
            startActivity(Intent(this, PredictionActivity::class.java))
        }

        // Manual Data Entry
        findViewById<MaterialCardView>(R.id.cardMoodCheckIn).setOnClickListener {
            startActivity(Intent(this, DataEntryActivity::class.java))
        }

        // Eye Fatigue Scan
        findViewById<MaterialCardView>(R.id.cardEyeFatigue).setOnClickListener {
            startActivity(Intent(this, EyeFatigueActivity::class.java))
        }

        // Gemini AI Chat
        findViewById<MaterialCardView>(R.id.cardAIChat).setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
        }

        // History / Trends
        findViewById<MaterialCardView>(R.id.cardTrends).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        // Federated Learning Lab
        findViewById<MaterialCardView>(R.id.cardFederated).setOnClickListener {
            startActivity(Intent(this, FlTrainingActivity::class.java))
        }

        // Live Step Tracker
        findViewById<MaterialCardView>(R.id.cardStepTracker).setOnClickListener {
            startActivity(Intent(this, StepTrackerActivity::class.java))
        }

        // Sleep Lab (Passive Tracking)
        findViewById<MaterialCardView>(R.id.cardSleepLab).setOnClickListener {
            startActivity(Intent(this, SleepTrackerActivity::class.java))
        }

        // Logout Feature
        findViewById<MaterialCardView>(R.id.cardLogout).setOnClickListener {
            session.logout()
            Toast.makeText(this, "Session Terminated. Securely logged out.", Toast.LENGTH_SHORT).show()
            navigateToLogin()
        }
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}