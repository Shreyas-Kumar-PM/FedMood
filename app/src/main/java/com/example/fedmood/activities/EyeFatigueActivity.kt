package com.example.fedmood.activities

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.fedmood.R
import com.example.fedmood.SessionManager
import com.example.fedmood.data.AppDatabase
import com.google.android.material.button.MaterialButton
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class EyeFatigueActivity : AppCompatActivity() {

    private lateinit var cameraExecutor: ExecutorService
    private lateinit var session: SessionManager // Added for multi-user support
    private var blinkCount = 0
    private var isEyeClosed = false

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "Camera permission is required for facial scan", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_eye_fatigue)

        session = SessionManager(this) // Initialize Session
        cameraExecutor = Executors.newSingleThreadExecutor()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        findViewById<MaterialButton>(R.id.btnSaveFatigue).setOnClickListener {
            saveAndFinish()
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(findViewById<androidx.camera.view.PreviewView>(R.id.viewFinder).surfaceProvider)
            }

            val options = FaceDetectorOptions.Builder()
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .build()
            val detector = FaceDetection.getClient(options)

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy ->
                        processImageProxy(detector, imageProxy)
                    }
                }

            try {
                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalyzer)
            } catch (e: Exception) {
                Log.e("EyeFatigue", "Binding failed", e)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(detector: com.google.mlkit.vision.face.FaceDetector, imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            detector.process(image)
                .addOnSuccessListener { faces ->
                    for (face in faces) {
                        val leftEyeOpenProb = face.leftEyeOpenProbability ?: 1.0f
                        val rightEyeOpenProb = face.rightEyeOpenProbability ?: 1.0f
                        val avgOpen = (leftEyeOpenProb + rightEyeOpenProb) / 2.0f

                        if (avgOpen < 0.3f && !isEyeClosed) {
                            isEyeClosed = true
                        } else if (avgOpen > 0.7f && isEyeClosed) {
                            blinkCount++
                            isEyeClosed = false
                            runOnUiThread { updateUI() }
                        }
                    }
                }
                .addOnCompleteListener { imageProxy.close() }
        } else {
            imageProxy.close()
        }
    }

    private fun updateUI() {
        findViewById<TextView>(R.id.txtBlinkCount).text = "Blinks: $blinkCount"

        val feedback = when {
            blinkCount < 5 -> "Fresh (High Focus)"
            blinkCount < 12 -> "Normal (Optimal)"
            blinkCount < 20 -> "Moderate Fatigue"
            else -> "High Fatigue Detected"
        }
        findViewById<TextView>(R.id.txtFatigueStatus).text = feedback
    }

    private fun saveAndFinish() {
        // Logic check to verify if a user is logged in
        val currentUserId = session.getUserId()
        if (currentUserId == -1) {
            Toast.makeText(this, "Session expired. Re-login required.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val calculatedFatigue = when {
            blinkCount < 12 -> 0.1f
            blinkCount < 20 -> 0.5f
            else -> 0.9f
        }

        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@EyeFatigueActivity)

            // CRITICAL: Fetch ONLY the current user's latest log
            val latest = db.biomarkerDao().getLatestBiomarker(currentUserId)

            if (latest != null) {
                // Update the fatigue field while keeping user isolation intact
                db.biomarkerDao().insert(latest.copy(fatigueLevel = calculatedFatigue))
                Toast.makeText(this@EyeFatigueActivity, "Biometrics Updated for Session", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this@EyeFatigueActivity, "Log mood/sleep first to attach fatigue data.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}