package com.example.fedmood.activities

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fedmood.R
import com.example.fedmood.SessionManager
import com.example.fedmood.data.AppDatabase
import com.example.fedmood.data.Biomarker
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class DataEntryActivity : AppCompatActivity() {

    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_data_entry)

        // 1. Initialize Session Manager and Database
        session = SessionManager(this)
        val db = AppDatabase.getDatabase(this)

        // Retrieve the current user ID for the session
        val currentUserId = session.getUserId()

        // 2. Initialize UI Components
        val sliderMood = findViewById<Slider>(R.id.sliderMood)
        val sliderSleep = findViewById<Slider>(R.id.sliderSleep)
        val editSteps = findViewById<TextInputEditText>(R.id.editSteps)
        val txtMood = findViewById<TextView>(R.id.txtMoodValue)
        val txtSleep = findViewById<TextView>(R.id.txtSleepValue)

        // 3. Setup UI Listeners
        sliderMood.addOnChangeListener { _, value, _ -> txtMood.text = "${value.toInt()} / 10" }
        sliderSleep.addOnChangeListener { _, value, _ -> txtSleep.text = "${"%.1f".format(value)} hrs" }

        // 4. Save Logic
        findViewById<MaterialButton>(R.id.btnSave).setOnClickListener {
            val stepsStr = editSteps.text.toString()

            if (stepsStr.isEmpty()) {
                Toast.makeText(this, "Please enter your step count", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Security Check: Ensure we have a valid user ID before saving
            if (currentUserId == -1) {
                Toast.makeText(this, "Session error. Please re-login.", Toast.LENGTH_SHORT).show()
                finish()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                try {
                    // Create the Biomarker object with the linked userId
                    val newBiomarker = Biomarker(
                        userId = currentUserId, // CRITICAL: Links log to the session
                        moodScore = sliderMood.value.toInt(),
                        sleepHours = sliderSleep.value,
                        stepCount = stepsStr.toInt(),
                        screenTimeMin = 120,
                        fatigueLevel = 0.0f // Placeholder for EyeFatigueActivity results
                    )

                    db.biomarkerDao().insert(newBiomarker)

                    Toast.makeText(this@DataEntryActivity, "Biomarkers Logged Successfully!", Toast.LENGTH_SHORT).show()
                    finish() // Return to Dashboard
                } catch (e: Exception) {
                    Toast.makeText(this@DataEntryActivity, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}