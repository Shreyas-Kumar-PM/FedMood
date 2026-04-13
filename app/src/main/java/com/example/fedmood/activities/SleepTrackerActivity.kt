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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class SleepTrackerActivity : AppCompatActivity() {

    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sleep_tracker) // Use same layout or slightly modified

        session = SessionManager(this)
        val lastActive = session.getLastActiveTime()
        val currentTime = System.currentTimeMillis()

        // Calculate the Inactivity Gap
        val durationMillis = currentTime - lastActive
        val sleepHours = durationMillis.toFloat() / 3600000f

        // Display the detected gap
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val lastSeenStr = sdf.format(Date(lastActive))

        findViewById<TextView>(R.id.txtSessionStatus).text = "Detected Gap since $lastSeenStr"
        findViewById<TextView>(R.id.txtTimer).text = String.format("%.1f hrs", sleepHours)

        findViewById<MaterialButton>(R.id.btnToggleSleep).apply {
            text = "Confirm & Sync Sleep"
            setOnClickListener {
                if (sleepHours in 1.0..14.0) {
                    saveSleepData(sleepHours)
                } else {
                    Toast.makeText(this@SleepTrackerActivity, "Gap too small for sleep log.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun saveSleepData(hours: Float) {
        val uid = session.getUserId()
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@SleepTrackerActivity)
            val latest = db.biomarkerDao().getLatestBiomarker(uid)
            if (latest != null) {
                db.biomarkerDao().insert(latest.copy(sleepHours = hours))

                // CRITICAL: Reset the last active time to NOW after claiming the sleep gap
                session.saveLastActiveTime(System.currentTimeMillis())

                Toast.makeText(this@SleepTrackerActivity, "Passive Sleep Data Synced!", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }
}