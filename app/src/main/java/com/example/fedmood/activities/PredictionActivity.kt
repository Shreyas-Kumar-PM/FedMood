package com.example.fedmood.activities

import android.animation.ObjectAnimator
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fedmood.R
import com.example.fedmood.SessionManager
import com.example.fedmood.data.AppDatabase
import com.example.fedmood.data.Biomarker
import com.example.fedmood.ml.FedMoodEngine
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.pow
import kotlin.math.sqrt

class PredictionActivity : AppCompatActivity() {
    private var engine: FedMoodEngine? = null
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_prediction)

        session = SessionManager(this)
        engine = FedMoodEngine(this)

        if (session.getUserId() == -1) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        runCalibratedInference()
    }

    private fun runCalibratedInference() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@PredictionActivity)
            val currentUserId = session.getUserId()

            val latest = withContext(Dispatchers.IO) {
                db.biomarkerDao().getLatestBiomarker(currentUserId)
            }
            val history = withContext(Dispatchers.IO) {
                db.biomarkerDao().getRecentLogs(currentUserId, 14)
            }

            if (latest != null && engine != null) {

                val rawSleep = (1.0f - (latest.sleepHours / 12f)).coerceIn(0f, 1f)
                val rawSteps = (1.0f - (latest.stepCount.toFloat() / 15000f)).coerceIn(0f, 1f)
                val rawMood = (1.0f - (latest.moodScore.toFloat() / 10f)).coerceIn(0f, 1f)

                val ampSleep = rawSleep.pow(2)
                val ampSteps = rawSteps.pow(2)
                val ampMood = rawMood.pow(2)

                var deviationBonus = 0f
                if (history.size >= 3) {
                    val zSleep = calculateZScore(latest.sleepHours, history.map { it.sleepHours })
                    if (zSleep < -1.0f) deviationBonus += 0.20f // Aggressive bonus for significant sleep drop
                }

                // Initial AI Prediction
                val result = engine!!.predictRisk(
                    (ampSleep + deviationBonus).coerceIn(0f, 1f),
                    ampSteps,
                    ampMood,
                    history.size
                )

                // CALIBRATION: Stretch the result based on raw data bias
                val displayRisk = calibrateOutputRange(result.riskScore, latest)

                updateUI(displayRisk, result.confidenceLevel, latest)
            } else {
                findViewById<TextView>(R.id.riskResultText).text = "No logs found for this session."
            }
        }
    }

    /**
     * RE-CALIBRATED: This function maps the 0.4-0.6 model range into
     * distinct Risk Zones (Normal, Moderate, High) using a piecewise transform.
     */
    private fun calibrateOutputRange(rawRisk: Float, data: Biomarker): Float {
        // Step 1: Heuristic Override
        // If the user's mood is < 3 or sleep < 4, the model is mathematically
        // under-predicting if it stays at 0.5. We force a bias.
        var biasedRisk = rawRisk
        if (data.moodScore <= 3 || data.sleepHours <= 4f) biasedRisk += 0.2f
        if (data.moodScore >= 8 && data.sleepHours >= 8f) biasedRisk -= 0.2f

        biasedRisk = biasedRisk.coerceIn(0f, 1f)

        // Step 2: Piecewise Stretching
        return when {
            // Map [0.0 - 0.45] to [0.05 - 0.35] -> NORMAL ZONE
            biasedRisk <= 0.45f -> {
                0.05f + (biasedRisk / 0.45f) * 0.30f
            }
            // Map [0.45 - 0.55] to [0.35 - 0.65] -> MODERATE ZONE
            biasedRisk <= 0.55f -> {
                0.35f + ((biasedRisk - 0.45f) / 0.10f) * 0.30f
            }
            // Map [0.55 - 1.0] to [0.65 - 0.99] -> HIGH RISK ZONE
            else -> {
                0.65f + ((biasedRisk - 0.55f) / 0.45f) * 0.34f
            }
        }.coerceIn(0.05f, 0.99f)
    }

    private fun calculateZScore(value: Float, history: List<Float>): Float {
        val mean = history.average().toFloat()
        val variance = history.map { (it - mean).pow(2) }.average().toFloat()
        val stdDev = sqrt(variance)
        return if (stdDev > 0.1f) (value - mean) / stdDev else 0f
    }

    private fun updateUI(risk: Float, confidence: Float, data: Biomarker) {
        val ring = findViewById<ProgressBar>(R.id.vitalityRing)
        val scoreLabel = findViewById<TextView>(R.id.txtRiskPercentage)
        val confidenceLabel = findViewById<TextView>(R.id.txtConfidence)
        val resultText = findViewById<TextView>(R.id.riskResultText)

        val target = (risk * 100).toInt()
        ObjectAnimator.ofInt(ring, "progress", 0, target).apply {
            duration = 1500
            interpolator = DecelerateInterpolator()
            start()
        }

        scoreLabel.text = "$target%"
        confidenceLabel.text = "${(confidence * 100).toInt()}% confidence"

        // UI Thresholds aligned with calibration zones
        when {
            risk >= 0.65f -> {
                ring.progressTintList = ColorStateList.valueOf(Color.RED)
                resultText.text = "High Mental Fatigue"
                resultText.setTextColor(Color.RED)
            }
            risk >= 0.35f -> {
                ring.progressTintList = ColorStateList.valueOf(Color.parseColor("#FFB300")) // Orange/Amber
                resultText.text = "Moderate Imbalance"
                resultText.setTextColor(Color.parseColor("#FFB300"))
            }
            else -> {
                ring.progressTintList = ColorStateList.valueOf(Color.parseColor("#26C6DA")) // Cyan
                resultText.text = "Optimal Resilience"
                resultText.setTextColor(Color.parseColor("#26C6DA"))
            }
        }

        setupChart(data.sleepHours, data.stepCount.toFloat(), data.moodScore.toFloat())
    }

    private fun setupChart(sleep: Float, steps: Float, mood: Float) {
        val chart = findViewById<BarChart>(R.id.behaviorChart)
        val entries = arrayListOf(BarEntry(0f, sleep), BarEntry(1f, steps / 1000f), BarEntry(2f, mood))
        val dataSet = BarDataSet(entries, "Current Metrics").apply {
            colors = listOf(Color.parseColor("#7E57C2"), Color.parseColor("#26C6DA"), Color.parseColor("#FF007F"))
            valueTextColor = Color.WHITE
        }
        chart.apply {
            data = BarData(dataSet)
            description.isEnabled = false
            xAxis.valueFormatter = IndexAxisValueFormatter(arrayOf("Sleep", "Steps(k)", "Mood"))
            xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
            xAxis.textColor = Color.WHITE
            axisLeft.textColor = Color.WHITE
            axisRight.isEnabled = false
            legend.isEnabled = false
            animateY(1000)
            invalidate()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        engine?.close()
    }
}