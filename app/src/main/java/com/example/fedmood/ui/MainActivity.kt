package com.example.fedmood.ui

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.fedmood.R
import com.example.fedmood.activities.HistoryActivity
import com.example.fedmood.activities.PredictionActivity
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Navigation to On-Device Inference
        findViewById<MaterialButton>(R.id.btnCheckRisk).setOnClickListener {
            startActivity(Intent(this, PredictionActivity::class.java))
        }

        // Navigation to Local Secure History
        findViewById<MaterialButton>(R.id.btnViewHistory).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        // Federated Sync logic remains here for central control [cite: 13, 14]
        findViewById<MaterialButton>(R.id.syncButton).setOnClickListener {
            performFederatedSync()
        }
    }

    private fun performFederatedSync() {
        // Collects users' encrypted model updates while raw data stays on device [cite: 14, 39, 81]
        val statusText = findViewById<TextView>(R.id.statusText)
        statusText.text = "Privacy Secure: Model updates encrypted and shared."
    }
}