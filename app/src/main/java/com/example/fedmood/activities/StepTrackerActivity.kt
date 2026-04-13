package com.example.fedmood.activities

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.fedmood.R
import com.example.fedmood.SessionManager
import com.example.fedmood.data.AppDatabase
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class StepTrackerActivity : AppCompatActivity(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var stepSensor: Sensor? = null
    private var totalSteps = 0
    private var initialStepsAtStart = -1f // Used for TYPE_STEP_COUNTER fallback
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_step_tracker)

        session = SessionManager(this)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

        // 1. SENSOR FALLBACK LOGIC
        // Priority 1: Step Detector (Instant trigger)
        // Priority 2: Step Counter (Cumulative trigger)
        stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
                if (isGranted) initTracker()
            }.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            initTracker()
        }

        // 2. DEMO MOCK FEATURE
        // If the sensor is missing, clicking the text will simulate a step (Great for presentations!)
        findViewById<TextView>(R.id.txtStepCount).setOnClickListener {
            totalSteps++
            updateUI()
        }

        findViewById<MaterialButton>(R.id.btnSaveSteps).setOnClickListener {
            saveStepsToDatabase()
        }
    }

    private fun initTracker() {
        if (stepSensor == null) {
            Toast.makeText(this, "Hardware sensor not found. Tap the number to simulate steps for demo.", Toast.LENGTH_LONG).show()
        } else {
            sensorManager?.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return

        if (event.sensor.type == Sensor.TYPE_STEP_DETECTOR) {
            // Detector sends a '1.0' for every single step
            totalSteps++
        } else if (event.sensor.type == Sensor.TYPE_STEP_COUNTER) {
            // Counter sends total steps since device reboot
            if (initialStepsAtStart == -1f) {
                initialStepsAtStart = event.values[0]
            }
            totalSteps = (event.values[0] - initialStepsAtStart).toInt()
        }

        updateUI()
    }

    private fun updateUI() {
        runOnUiThread {
            findViewById<TextView>(R.id.txtStepCount).text = totalSteps.toString()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun saveStepsToDatabase() {
        val uid = session.getUserId()
        if (uid == -1) return

        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@StepTrackerActivity)
            val latest = db.biomarkerDao().getLatestBiomarker(uid)

            if (latest != null) {
                val updatedLog = latest.copy(stepCount = latest.stepCount + totalSteps)
                db.biomarkerDao().insert(updatedLog)
                Toast.makeText(this@StepTrackerActivity, "Steps Synchronized to $uid!", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this@StepTrackerActivity, "Please log mood/sleep first!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager?.unregisterListener(this)
    }
}