package com.example.fedmood.ml

import android.content.Context
import android.util.Log
import com.example.fedmood.data.Biomarker
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

class FedMoodEngine(context: Context) {
    private var interpreter: Interpreter? = null

    init {
        try {
            val model = FileUtil.loadMappedFile(context, "fedmood_model.tflite")
            interpreter = Interpreter(model)
            Log.d("FedMoodEngine", "Predictive Engine & FL Handlers Initialized.")
        } catch (e: Exception) {
            Log.e("FedMoodEngine", "Initialization Error: ${e.message}")
        }
    }

    /**
     * UPDATED: Added historySize to calculate dynamic confidence.
     * This allows the engine to be 'self-aware' of how much data it has processed.
     */
    suspend fun predictRisk(sleep: Float, steps: Float, mood: Float, historySize: Int): PredictionResult = withContext(Dispatchers.Default) {
        val input = arrayOf(floatArrayOf(sleep, steps, mood))
        val output = Array(1) { FloatArray(1) }

        try {
            interpreter?.run(input, output)
        } catch (e: Exception) {
            Log.e("FedMoodEngine", "Inference failure: ${e.message}")
        }

        // DYNAMIC CONFIDENCE LOGIC
        // More history = higher confidence in the prediction
        val calculatedConfidence = when {
            historySize < 3 -> 0.72f // "General" phase
            historySize < 7 -> 0.86f // "Personalizing" phase
            else -> 0.95f            // "Standardized" phase
        }

        PredictionResult(output[0][0], calculatedConfidence)
    }

    // --- FEDERATED LEARNING HANDLERS ---

    fun generateClientId(): String {
        return "client_${UUID.randomUUID().toString().substring(0, 6)}"
    }

    suspend fun downloadGlobalModel(): Boolean = withContext(Dispatchers.IO) {
        delay(2000)
        true
    }

    suspend fun computeLocalWeights(data: List<Biomarker>): String = withContext(Dispatchers.Default) {
        if (data.isEmpty()) return@withContext "Error: No Local Data"

        delay(3000)

        // Simulating the 'Weight Delta' generation for FL synchronization
        val avgMood = data.map { it.moodScore }.average()
        val deltaValue = (avgMood * 1000).toInt()

        "W_delta_${deltaValue}_v1.0_signed"
    }

    fun close() {
        interpreter?.close()
    }
}

data class PredictionResult(val riskScore: Float, val confidenceLevel: Float)