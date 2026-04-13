package com.example.fedmood.activities

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fedmood.R
import com.example.fedmood.SessionManager
import com.example.fedmood.data.AppDatabase
import com.example.fedmood.ml.FedMoodEngine
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FlTrainingActivity : AppCompatActivity() {

    private lateinit var engine: FedMoodEngine
    private lateinit var session: SessionManager // Added for user isolation

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fl_training)

        // Initialize Session and Engine
        session = SessionManager(this)
        engine = FedMoodEngine(this)

        val db = AppDatabase.getDatabase(this)
        val currentUserId = session.getUserId()

        // UI References
        val txtClientId = findViewById<TextView>(R.id.txtClientId)
        val txtStatus = findViewById<TextView>(R.id.txtStatus)
        val txtUpdates = findViewById<TextView>(R.id.txtUpdates)
        val txtLogs = findViewById<TextView>(R.id.txtLogs)

        // 1. Register Client (Device Handshake)
        findViewById<MaterialButton>(R.id.btnRegister).setOnClickListener {
            val id = engine.generateClientId()
            txtClientId.text = id
            txtStatus.text = "Status: ● Registered"
            txtStatus.setTextColor(android.graphics.Color.GREEN)
            updateLog(txtLogs, "Device registered as $id")
        }

        // 2. Download Global Model (Weight Synchronization)
        findViewById<MaterialButton>(R.id.btnDownload).setOnClickListener {
            lifecycleScope.launch {
                updateLog(txtLogs, "Fetching Global Model weights...")
                val success = engine.downloadGlobalModel()
                if (success) updateLog(txtLogs, "Global Model synchronized.")
            }
        }

        // 3. Train & Upload Weights (Personalization Step)
        findViewById<MaterialButton>(R.id.btnTrain).setOnClickListener {
            // Security Check
            if (currentUserId == -1) {
                Toast.makeText(this, "Session error. Please login.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                updateLog(txtLogs, "Scanning local logs for fine-tuning...")

                // CRITICAL: Fetch ONLY the current user's biomarkers for training
                val localData = db.biomarkerDao().getAllBiomarkers(currentUserId).first()

                if (localData.isNotEmpty()) {
                    updateLog(txtLogs, "Training on ${localData.size} user-specific samples...")

                    // Simulate gradient descent / weight adjustment
                    val weightDelta = engine.computeLocalWeights(localData)

                    updateLog(txtLogs, "Success: Weight Delta uploaded ($weightDelta).")
                    txtUpdates.text = "1 / 2"
                } else {
                    updateLog(txtLogs, "Error: No local data found for this user session.")
                }
            }
        }
    }

    private fun updateLog(textView: TextView, message: String) {
        val currentText = textView.text.toString()
        textView.text = "$message\n$currentText"
    }

    override fun onDestroy() {
        super.onDestroy()
        engine.close()
    }
}